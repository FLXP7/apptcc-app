package com.example.apptcc.ui.game

import android.content.Context
import com.example.apptcc.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.io.IOException

data class GameChild(val id: String, val name: String, val score: Int, val schoolYear: String, val avatar: ChildAvatar = ChildAvatar())

// Credenciais de sessão ficam somente em memória, nunca nos HTMLs ou URLs.
data class AvailableGame(val slug: String, val path: String, val year: String, val title: String = "Sua aventura")

object GameApi {
    private val syncLock = Mutex()
    val availableGames = mutableMapOf<String, AvailableGame>()
    var token: String? = null
        private set
    var child: GameChild? = null

    private suspend fun request(path: String, body: JSONObject? = null, method: String? = null): JSONObject = withContext(Dispatchers.IO) {
        val connection = URL(BuildConfig.LUDIKO_API_URL.trimEnd('/') + "/api/" + path).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10000
            // O serviço gratuito pode precisar iniciar após um período sem uso.
            connection.readTimeout = 90000
            connection.instanceFollowRedirects = false
            connection.requestMethod = method ?: if (body == null) "GET" else "POST"
            token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            if (status >= 500) throw IOException("Servidor temporariamente indisponível.")
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val json = JSONObject(stream?.bufferedReader()?.use { it.readText() } ?: "{}")
            if (status !in 200..299 || !json.optBoolean("success")) {
                if (status == 401) { token = null; child = null }
                error(json.optString("message", "Não foi possível acessar o servidor."))
            }
            json
        } catch (e: IOException) {
            throw IOException("Não conseguimos acessar o servidor. Confira sua conexão e tente novamente.", e)
        } catch (e: org.json.JSONException) {
            throw IOException("O servidor está iniciando ou indisponível. Tente novamente em instantes.", e)
        } finally { connection.disconnect() }
    }

    suspend fun register(name: String, email: String, cpf: String, password: String) {
        val result = request("auth/cadastro-responsavel", JSONObject().put("nome", name)
            .put("email", email.trim().lowercase()).put("cpf", cpf).put("senha", password))
        token = result.getJSONObject("data").getString("token")
        child = null
        availableGames.clear()
    }

    fun logout() { token = null; child = null; availableGames.clear() }

    suspend fun parentData() = request("responsavel").getJSONObject("data")
    suspend fun verifyParent(password: String) { request("responsavel/verificar", JSONObject().put("senha_atual", password)) }
    suspend fun parentDashboard(id: String) = request("responsavel/painel/$id").getJSONObject("data")
    suspend fun saveSettings(password: String, minutes: Int, blocked: Set<String>) {
        request("responsavel/configuracoes", JSONObject().put("senha_atual", password).put("limite_tempo_minutos", minutes)
            .put("jogos_bloqueados", org.json.JSONArray(blocked.toList())), "PUT")
    }
    suspend fun updateChild(password: String, id: String, name: String, year: String) {
        request("responsavel/criancas/$id", JSONObject().put("senha_atual", password).put("nome", name).put("ano_escolar", year), "PUT")
        availableGames.clear()
        child?.takeIf { it.id == id }?.let { child = it.copy(name = name, schoolYear = year) }
    }
    suspend fun changePassword(old: String, new: String) {
        request("auth/alterar-senha", JSONObject().put("senha_antiga", old).put("senha_nova", new), "PUT")
    }
    suspend fun gameAccess(id: String, slug: String): Int? {
        val data = request("responsavel/acesso/$id/$slug").getJSONObject("data")
        return if (data.isNull("segundos_restantes")) null else data.getInt("segundos_restantes")
    }

    suspend fun login(email: String, password: String): List<GameChild> {
        token = null; child = null
        token = request("auth/login", JSONObject().put("email", email.trim().lowercase()).put("senha", password))
            .getJSONObject("data").getString("token")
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
        val item = request("criancas", JSONObject().put("nome", name.trim())
            .put("data_nascimento", birth).put("ano_escolar", year)).getJSONObject("data")
        return GameChild(item.getString("_id"), item.getString("nome"), 0, item.getString("ano_escolar"))
    }

    suspend fun catalog(context: Context, selected: GameChild): JSONObject {
        availableGames.clear()
        val data = request("catalogo/home/${selected.id}").getJSONObject("data")
        val profile = data.getJSONObject("crianca")
        val year = profile.getString("ano_escolar")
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
        val prefs = context.getSharedPreferences("pending_games", Context.MODE_PRIVATE)
        val initialScore = child?.takeIf { it.id == activeChild.id }?.score ?: activeChild.score
        val score = PendingGameResults.sync(prefs, activeChild.id, initialScore) {
            request("jogos/registrar-partida", it).getJSONObject("data")
        }
        child?.takeIf { it.id == activeChild.id }?.let { child = it.copy(score = score) }
        score
    }
}
