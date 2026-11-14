package com.example.apptcc.ui.game

import android.content.Context
import com.example.apptcc.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class GameChild(val id: String, val name: String, val score: Int, val schoolYear: String, val avatar: ChildAvatar = ChildAvatar())

data class AvailableGame(val slug: String, val path: String, val year: String, val title: String = "Sua aventura")

class ParentAccessExpired(message: String) : IllegalStateException(message)

object GameApi {
    private val syncLock = Mutex()
    private val refreshLock = Mutex()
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

    suspend fun profiles(): List<GameChild> {
        val data = request("jogos/perfis").getJSONArray("data")
        return (0 until data.length()).map { index ->
            val item = data.getJSONObject(index)
            GameChild(item.getString("_id"), item.getString("nome"), item.optJSONObject("pontuacao")?.optInt("total_pontos") ?: 0, item.getString("ano_escolar"), ChildAvatar.fromJson(item.optJSONObject("avatar")))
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

    suspend fun catalog(context: Context, selected: GameChild): JSONObject {
        init(context)
        availableGames.clear()
        val data = request("catalogo/home/${selected.id}").getJSONObject("data")
        val profile = data.getJSONObject("crianca")
        val year = profile.getString("ano_escolar")
        require(SchoolYears.supports(year)) { "Atualize a série desta criança na área do responsável. " + SchoolYears.guidance }
        child = selected.copy(name = profile.getString("nome"), schoolYear = year, score = profile.getInt("pontos"), avatar = ChildAvatar.fromJson(profile.optJSONObject("avatar")))
        val bundled = JSONObject(context.assets.open("jogos/games-manifest.json").bufferedReader().use { it.readText() }).getJSONArray("jogos")
        val paths = (0 until bundled.length()).map { bundled.getJSONObject(it) }
            .filter { it.getString("ano_escolar") == year }.associate { it.getString("slug") to it.getString("rota_web") }
        val sections = data.getJSONArray("secoes")
        for (i in 0 until sections.length()) {
            val activities = sections.getJSONObject(i).getJSONArray("atividades")
            for (j in 0 until activities.length()) {
                val game = activities.getJSONObject(j)
                val slug = game.getString("slug")
                if (game.getString("ano_escolar") == year && paths[slug] == game.getString("rota_web"))
                    availableGames[slug] = AvailableGame(slug, paths.getValue(slug), year, game.getString("titulo"))
            }
        }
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
