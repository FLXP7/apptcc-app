package com.example.apptcc.ui.game

import android.content.Context
import com.example.apptcc.BuildConfig
import com.example.apptcc.avatar.AvatarCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

data class GameChild(
    val id: String,
    val name: String,
    val score: Int,
    val schoolYear: String,
    val avatar: ChildAvatar = ChildAvatar(),
    val equippedAvatarItems: Map<AvatarCategory, String> = emptyMap()
)

data class AvailableGame(val slug: String, val path: String, val year: String, val title: String = "Sua aventura")

class ParentAccessExpired(message: String) : IllegalStateException(message)

object GameApi {
    private val syncLock = Mutex()
    private val refreshLock = Mutex()
    private val warmupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val warmupInFlight = AtomicBoolean(false)
    private val _logoutEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val logoutEvents: SharedFlow<Unit> = _logoutEvents.asSharedFlow()
    var baseUrl: String = BuildConfig.LUDIKO_API_URL.trimEnd('/')
    val availableGames = mutableMapOf<String, AvailableGame>()
    var token: String? = null
        private set
    var child: GameChild? = null

    fun init(context: Context) {
        SecureSessionStore.init(context)
    }

    fun warmupHealth() {
        if (!warmupInFlight.compareAndSet(false, true)) return
        warmupScope.launch {
            try {
                pingHealth(8_000)
            } finally {
                warmupInFlight.set(false)
            }
        }
    }

    internal suspend fun pingHealth(timeoutMs: Int = 8_000): Boolean = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(baseUrl.trimEnd('/') + "/health").openConnection() as HttpURLConnection).apply {
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = false
                requestMethod = "GET"
            }
            connection.responseCode in 200..299
        } catch (_: Exception) {
            false
        } finally {
            connection?.disconnect()
        }
    }

    internal fun saveRefreshToken(value: String?) = SecureSessionStore.saveRefreshToken(value)
    internal fun readRefreshToken(): String? = SecureSessionStore.readRefreshToken()
    fun hasRefreshToken(): Boolean = SecureSessionStore.hasRefreshToken()

    private fun executeHttp(
        path: String,
        body: JSONObject?,
        method: String?,
        bearerToken: String?,
        parentAccess: String?
    ): Pair<Int, JSONObject> {
        val connection = URL(baseUrl.trimEnd('/') + "/api/" + path).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10000
            connection.readTimeout = 90000
            connection.instanceFollowRedirects = false
            connection.requestMethod = method ?: if (body == null) "GET" else "POST"
            bearerToken?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            parentAccess?.let { connection.setRequestProperty("X-Parent-Access", it) }
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            if (status >= 500) throw IOException("Servidor temporariamente indisponível.")
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val json = JSONObject(stream?.bufferedReader()?.use { it.readText() } ?: "{}")
            return status to json
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun refreshSessionLocked(failedToken: String?): Boolean = refreshLock.withLock {
        val currentToken = token
        if (!currentToken.isNullOrBlank() && currentToken != failedToken) return@withLock true
        val storedRefresh = readRefreshToken()
        if (storedRefresh.isNullOrBlank()) {
            logout()
            _logoutEvents.tryEmit(Unit)
            return@withLock false
        }
        val (status, json) = executeHttp("auth/refresh", JSONObject().put("refresh_token", storedRefresh), "POST", null, null)
        if (status in 200..299 && json.optBoolean("success")) {
            val data = json.getJSONObject("data")
            token = data.getString("token")
            val nextRefresh = data.optString("refresh_token")
            if (nextRefresh.isNotBlank()) saveRefreshToken(nextRefresh)
            true
        } else {
            if (status == 401 || status == 403) {
                logout()
                _logoutEvents.tryEmit(Unit)
            }
            false
        }
    }

    suspend fun restoreSession(): Boolean = withContext(Dispatchers.IO) {
        if (!token.isNullOrBlank()) return@withContext true
        if (!hasRefreshToken()) return@withContext false
        try {
            refreshSessionLocked(null)
        } catch (_: Exception) {
            false
        }
    }

    internal suspend fun refreshAccessToken(failedToken: String?): String? = withContext(Dispatchers.IO) {
        val normalized = failedToken?.removePrefix("Bearer ")?.trim()?.takeIf { it.isNotEmpty() }
        val current = token?.takeIf { it.isNotBlank() }
        if (current != null && normalized != null && current != normalized) {
            return@withContext current
        }
        if (!hasRefreshToken()) return@withContext null
        try {
            if (refreshSessionLocked(normalized)) token else null
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun request(
        path: String,
        body: JSONObject? = null,
        method: String? = null,
        parentAccess: String? = null,
        authenticate: Boolean = true
    ): JSONObject = withContext(Dispatchers.IO) {
        try {
            val initialToken = if (authenticate) token else null
            var (status, json) = executeHttp(path, body, method, initialToken, parentAccess)
            if (status == 401 && authenticate && (!initialToken.isNullOrBlank() || hasRefreshToken())) {
                if (refreshSessionLocked(initialToken)) {
                    val retryResult = executeHttp(path, body, method, token, parentAccess)
                    status = retryResult.first
                    json = retryResult.second
                }
            }
            if (status !in 200..299 || !json.optBoolean("success")) {
                if (json.optString("code") == "PARENT_LOCKED") throw ParentAccessExpired(json.optString("message"))
                if (status == 401 && authenticate) {
                    logout()
                    _logoutEvents.tryEmit(Unit)
                }
                error(json.optString("message", "Não foi possível acessar o servidor."))
            }
            json
        } catch (e: IOException) {
            throw IOException("Não conseguimos acessar o servidor. Confira sua conexão e tente novamente.", e)
        } catch (e: org.json.JSONException) {
            throw IOException("O servidor está iniciando ou indisponível. Tente novamente em instantes.", e)
        }
    }

    suspend fun register(name: String, email: String, cpf: String, password: String) {
        val data = request("auth/cadastro-responsavel", JSONObject().put("nome", name)
            .put("email", email.trim().lowercase()).put("cpf", cpf).put("senha", password), authenticate = false)
            .getJSONObject("data")
        token = data.getString("token")
        saveRefreshToken(data.optString("refresh_token"))
        child = null
        availableGames.clear()
    }

    fun logout() {
        token = null
        child = null
        availableGames.clear()
        saveRefreshToken(null)
    }

    suspend fun parentPinConfigured() = request("responsavel/pin/status").getJSONObject("data").getBoolean("configurado")
    suspend fun verifyParent(pin: String): String = request("responsavel/verificar", JSONObject().put("pin", pin))
        .getJSONObject("data").getString("acesso")
    suspend fun configureParentPin(pin: String, confirmation: String, password: String? = null, currentPin: String? = null): String =
        request("responsavel/pin", JSONObject().put("pin", pin).put("confirmacao", confirmation)
            .apply { password?.let { put("senha_atual", it) }; currentPin?.let { put("pin_atual", it) } }, "PUT")
            .getJSONObject("data").getString("acesso")
    suspend fun parentData(access: String) = request("responsavel", parentAccess = access).getJSONObject("data")
    suspend fun supportRequests(access: String) = request("contato", parentAccess = access)
    suspend fun contactSupport(access: String, id: String, subject: String, message: String) =
        request("contato", JSONObject().put("solicitacao_id", id).put("assunto", subject).put("mensagem", message), parentAccess = access)
            .getJSONObject("data")
    suspend fun deleteAccount(context: Context, access: String, password: String, confirmation: String) {
        val deleted = request("responsavel/conta", JSONObject().put("senha_atual", password).put("confirmacao", confirmation), "DELETE", access)
            .getJSONObject("data").getJSONArray("criancas_excluidas")
        val ids = (0 until deleted.length()).map { deleted.getString(it) }.toSet()
        val preferences = context.getSharedPreferences("pending_games", Context.MODE_PRIVATE)
        val editor = preferences.edit()
        preferences.all.forEach { (key, value) ->
            val id = runCatching { JSONObject(value as String).optString("crianca_id") }.getOrNull()
            if (id in ids) editor.remove(key)
        }
        editor.apply()
        logout()
    }
    suspend fun parentDashboard(id: String, access: String, weeksAgo: Int = 0) =
        request("responsavel/historico/$id?semanas_atras=$weeksAgo", parentAccess = access).getJSONObject("data")
    suspend fun saveSettings(access: String, minutes: Int, blocked: Set<String>) {
        request("responsavel/configuracoes", JSONObject().put("limite_tempo_minutos", minutes)
            .put("jogos_bloqueados", org.json.JSONArray(blocked.toList())), "PUT", access)
    }
    suspend fun updateChild(access: String, id: String, name: String, year: String) {
        SchoolYears.requireSupported(year)
        request("responsavel/criancas/$id", JSONObject().put("nome", name).put("ano_escolar", year), "PUT", access)
        availableGames.clear()
        child?.takeIf { it.id == id }?.let { child = it.copy(name = name, schoolYear = year) }
    }
    suspend fun changePassword(old: String, new: String) {
        request("auth/alterar-senha", JSONObject().put("senha_antiga", old).put("senha_nova", new), "PUT")
    }
    suspend fun requestPasswordReset(email: String): String =
        request("auth/recuperar-senha", JSONObject().put("email", email.trim().lowercase()), authenticate = false)
            .optString("message", "Se o e-mail estiver cadastrado, enviamos um código de 6 números.")
    suspend fun confirmPasswordReset(email: String, code: String, newPassword: String): String =
        request("auth/redefinir-senha", JSONObject()
            .put("email", email.trim().lowercase())
            .put("codigo", code.filter(Char::isDigit))
            .put("senha_nova", newPassword), authenticate = false)
            .optString("message", "Senha redefinida com sucesso!")
    suspend fun gameAccess(id: String, slug: String): Int? {
        val data = request("responsavel/acesso/$id/$slug").getJSONObject("data")
        return if (data.isNull("segundos_restantes")) null else data.getInt("segundos_restantes")
    }

    suspend fun login(email: String, password: String): List<GameChild> {
        token = null; child = null
        val data = request("auth/login", JSONObject().put("email", email.trim().lowercase()).put("senha", password), authenticate = false)
            .getJSONObject("data")
        token = data.getString("token")
        saveRefreshToken(data.optString("refresh_token"))
        return profiles()
    }

    private fun parseEquippedAvatarItems(raw: JSONObject?): Map<AvatarCategory, String> {
        if (raw == null) return emptyMap()
        val result = linkedMapOf<AvatarCategory, String>()
        val keys = raw.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val category = AvatarCategory.fromRaw(key) ?: continue
            val value = raw.optString(key).trim()
            if (value.isNotEmpty() && !raw.isNull(key)) {
                result[category] = value
            }
        }
        return result
    }

    fun updateChildEquippedAvatar(childId: String, equipped: Map<AvatarCategory, String>) {
        if (equipped.isEmpty()) return
        child?.takeIf { it.id == childId }?.let {
            child = it.copy(equippedAvatarItems = equipped.toMap())
        }
    }

    suspend fun profiles(): List<GameChild> {
        val data = request("jogos/perfis").getJSONArray("data")
        return (0 until data.length()).map { index ->
            val item = data.getJSONObject(index)
            GameChild(
                id = item.getString("_id"),
                name = item.getString("nome"),
                score = item.optJSONObject("pontuacao")?.optInt("total_pontos") ?: 0,
                schoolYear = item.getString("ano_escolar"),
                avatar = ChildAvatar.fromJson(item.optJSONObject("avatar")),
                equippedAvatarItems = parseEquippedAvatarItems(item.optJSONObject("equippedItemsByCategory"))
            )
        }
    }

    suspend fun saveAvatar(childId: String, avatar: ChildAvatar): ChildAvatar {
        val data = request("criancas/$childId", JSONObject().put("avatar", JSONObject()
            .put("personagem", avatar.character).put("cor_tema", avatar.color)), "PUT").getJSONObject("data")
        val saved = ChildAvatar.fromJson(data.optJSONObject("avatar"))
        child?.takeIf { it.id == childId }?.let { child = it.copy(avatar = saved) }
        return saved
    }

    suspend fun createChild(name: String, birth: String, year: String): GameChild {
        SchoolYears.requireSupported(year)
        val item = request("criancas", JSONObject().put("nome", name.trim())
            .put("data_nascimento", birth).put("ano_escolar", year)).getJSONObject("data")
        return GameChild(item.getString("_id"), item.getString("nome"), 0, item.getString("ano_escolar"))
    }

    internal fun reconcileCatalogWithBundledManifest(
        data: JSONObject,
        bundled: JSONArray,
        year: String
    ): Map<String, AvailableGame> {
        val resolved = linkedMapOf<String, AvailableGame>()
        val bundledForYear = (0 until bundled.length())
            .map { bundled.getJSONObject(it) }
            .filter { it.optString("ano_escolar") == year }
        val bundledBySlug = bundledForYear.associateBy { it.getString("slug") }
        val blocked = mutableSetOf<String>()
        data.optJSONArray("jogos_bloqueados")?.let { arr ->
            for (i in 0 until arr.length()) {
                val slug = arr.optString(i).trim()
                if (slug.isNotEmpty()) blocked.add(slug)
            }
        }
        val categories = data.optJSONArray("categorias") ?: JSONArray().also { data.put("categorias", it) }
        val sections = data.optJSONArray("secoes") ?: JSONArray().also { data.put("secoes", it) }
        val presentSlugs = mutableSetOf<String>()

        for (i in 0 until sections.length()) {
            val activities = sections.getJSONObject(i).optJSONArray("atividades") ?: continue
            for (j in 0 until activities.length()) {
                val game = activities.getJSONObject(j)
                val slug = game.optString("slug")
                val bundledItem = bundledBySlug[slug] ?: continue
                val bundledPath = bundledItem.optString("rota_web")
                if (game.optString("ano_escolar") == year && bundledPath == game.optString("rota_web") && slug !in blocked) {
                    val bundledTitle = bundledItem.optString("titulo").trim()
                    val title = bundledTitle.ifEmpty { game.optString("titulo", "Sua aventura") }
                    game.put("titulo", title)
                    val bundledEmoji = bundledItem.optString("emoji").trim()
                    if (bundledEmoji.isNotEmpty()) game.put("emoji", bundledEmoji)
                    if (bundledItem.has("ordem")) game.put("ordem", bundledItem.optInt("ordem"))
                    resolved[slug] = AvailableGame(slug, bundledPath, year, title)
                    presentSlugs.add(slug)
                }
            }
        }

        val categoryDefaults = mapOf(
            "portugues" to Triple("Língua Portuguesa", "MenuBook", "#BEE3F8"),
            "matematica" to Triple("Matemática", "Calculate", "#FBCFE8"),
            "gerais" to Triple("Conhecimentos Gerais", "Public", "#CBE6B4"),
            "contos" to Triple("Contos Interativos", "AutoStories", "#D8B4E2")
        )

        fun inferCategorySlug(cat: JSONObject): String {
            val rawSlug = cat.optString("slug").trim().lowercase()
            if (rawSlug.isNotEmpty()) return rawSlug
            val title = cat.optString("titulo").lowercase()
            return when {
                title.contains("portug") -> "portugues"
                title.contains("matem") -> "matematica"
                title.contains("conto") || title.contains("hist") -> "contos"
                else -> "gerais"
            }
        }

        val categoryIdBySlug = linkedMapOf<String, String>()
        for (i in 0 until categories.length()) {
            val cat = categories.getJSONObject(i)
            val slug = inferCategorySlug(cat)
            if (slug !in categoryIdBySlug) categoryIdBySlug[slug] = cat.getString("_id")
        }

        val sectionByCategoryId = linkedMapOf<String, JSONObject>()
        for (i in 0 until sections.length()) {
            val sec = sections.getJSONObject(i)
            val catId = sec.optString("categoria_id")
            if (catId.isNotEmpty() && catId !in sectionByCategoryId) {
                sectionByCategoryId[catId] = sec
            }
        }

        val categoryOrder = mapOf(
            "portugues" to 0,
            "matematica" to 1,
            "gerais" to 2,
            "contos" to 3
        )
        val missingBundled = bundledForYear
            .filter { item ->
                val slug = item.getString("slug")
                slug !in presentSlugs && slug !in blocked
            }
            .sortedWith(
                compareBy<JSONObject> {
                    categoryOrder[it.optString("categoria_slug").trim().lowercase()] ?: 4
                }.thenBy { it.optInt("ordem", 100) }
            )

        for (item in missingBundled) {
            val slug = item.getString("slug")
            val path = item.getString("rota_web")
            val title = item.optString("titulo", slug)
            val catSlug = item.optString("categoria_slug", "gerais").trim().lowercase().ifEmpty { "gerais" }
            val (defaultTitle, defaultIcon, defaultColor) = categoryDefaults[catSlug]
                ?: Triple("Conhecimentos Gerais", "Public", "#CBE6B4")

            val catId = categoryIdBySlug.getOrPut(catSlug) {
                val syntheticId = "bundled-cat-$year-$catSlug"
                categories.put(
                    JSONObject()
                        .put("_id", syntheticId)
                        .put("slug", catSlug)
                        .put("titulo", defaultTitle)
                        .put("icone", defaultIcon)
                        .put("cor_fundo", defaultColor)
                )
                syntheticId
            }

            val section = sectionByCategoryId.getOrPut(catId) {
                JSONObject()
                    .put("_id", "bundled-sec-$year-$catSlug")
                    .put("categoria_id", catId)
                    .put("titulo", defaultTitle)
                    .put("cor_onda", defaultColor)
                    .put("atividades", JSONArray())
                    .also { sections.put(it) }
            }

            val activities = section.optJSONArray("atividades")
                ?: JSONArray().also { section.put("atividades", it) }

            val entry = JSONObject()
                .put("slug", slug)
                .put("titulo", title)
                .put("ano_escolar", year)
                .put("rota_web", path)
                .put("categoria_slug", catSlug)
                .put("ordem", item.optInt("ordem", 1))
            val emoji = item.optString("emoji").trim()
            if (emoji.isNotEmpty()) entry.put("emoji", emoji)
            activities.put(entry)
            resolved[slug] = AvailableGame(slug, path, year, title)
            presentSlugs.add(slug)
        }

        for (i in 0 until sections.length()) {
            val section = sections.getJSONObject(i)
            val activities = section.optJSONArray("atividades") ?: continue
            val sorted = (0 until activities.length())
                .map { activities.getJSONObject(it) }
                .sortedBy { it.optInt("ordem", 100) }
            val rebuilt = JSONArray()
            sorted.forEach { rebuilt.put(it) }
            section.put("atividades", rebuilt)
        }

        return resolved
    }

    suspend fun catalog(context: Context, selected: GameChild): JSONObject {
        init(context)
        availableGames.clear()
        val data = request("catalogo/home/${selected.id}").getJSONObject("data")
        val profile = data.getJSONObject("crianca")
        val year = profile.getString("ano_escolar")
        require(SchoolYears.supports(year)) { "Atualize a série desta criança na área do responsável. " + SchoolYears.guidance }
        val serverEquipped = parseEquippedAvatarItems(profile.optJSONObject("equippedItemsByCategory"))
        val resolvedEquipped = serverEquipped.ifEmpty { selected.equippedAvatarItems }
        child = selected.copy(
            name = profile.getString("nome"),
            schoolYear = year,
            score = profile.getInt("pontos"),
            avatar = ChildAvatar.fromJson(profile.optJSONObject("avatar")),
            equippedAvatarItems = resolvedEquipped
        )
        val bundled = JSONObject(context.assets.open("jogos/games-manifest.json").bufferedReader().use { it.readText() }).getJSONArray("jogos")
        availableGames.putAll(reconcileCatalogWithBundledManifest(data, bundled, year))
        return data
    }

    fun queue(context: Context, result: JSONObject) {
        PendingGameResults.queue(context.getSharedPreferences("pending_games", Context.MODE_PRIVATE), result)
    }

    suspend fun sync(context: Context, activeChild: GameChild): Int = syncLock.withLock {
        init(context)
        val prefs = context.getSharedPreferences("pending_games", Context.MODE_PRIVATE)
        val initialScore = child?.takeIf { it.id == activeChild.id }?.score ?: activeChild.score
        val score = PendingGameResults.sync(prefs, activeChild.id, initialScore) {
            request("jogos/registrar-partida", it).getJSONObject("data")
        }
        child?.takeIf { it.id == activeChild.id }?.let { child = it.copy(score = score) }
        score
    }
}
