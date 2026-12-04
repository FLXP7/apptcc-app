package com.example.apptcc

import androidx.test.platform.app.InstrumentationRegistry
import com.example.apptcc.ui.game.GameApi
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

class OnlineApiSmokeTest {
    private fun get(path: String): JSONObject {
        val connection = URL(BuildConfig.LUDIKO_API_URL + path).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15000
            connection.readTimeout = 90000
            assertEquals("API status for $path", 200, connection.responseCode)
            return JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally { connection.disconnect() }
    }

    @Test fun samsungConnectsToPublishedApiAndFiveSchoolYears() {
        assertEquals("https://apptcc-api.onrender.com", BuildConfig.LUDIKO_API_URL)
        val health = get("/health")
        assertEquals("ready", health.getString("status"))
        assertTrue(health.getString("revision").matches(Regex("[a-f0-9]{12}")))
        val years = get("/api/jogos/series").getJSONArray("data")
        assertEquals(5, years.length())
        for (i in 0 until years.length()) {
            val year = "${i + 1}ano"
            assertEquals(year, years.getJSONObject(i).getString("id"))
            assertTrue(years.getJSONObject(i).getInt("total_jogos") >= 10)
        }
        for (year in listOf("3ano", "4ano", "5ano")) {
            val games = get("/api/jogos?ano=$year").getJSONArray("data")
            val playable = (0 until games.length())
                .map { games.getJSONObject(it) }
                .filter { it.optString("rota_web").startsWith("$year/") }
            assertEquals(10, playable.size)
            playable.forEach { assertEquals(year, it.getString("ano_escolar")) }
        }
    }

    @Test fun bundledManifestReconcilesAllTenGamesPerYearAndRespectsBlocked() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bundled = JSONObject(
            context.assets.open("jogos/games-manifest.json").bufferedReader().use { it.readText() }
        ).getJSONArray("jogos")
        for (year in listOf("3ano", "4ano", "5ano")) {
            val payload = JSONObject()
                .put("categorias", JSONArray())
                .put("secoes", JSONArray())
                .put("jogos_bloqueados", JSONArray())
            val available = GameApi.reconcileCatalogWithBundledManifest(payload, bundled, year)
            assertEquals(10, available.size)
            val sections = payload.getJSONArray("secoes")
            val totalCards = (0 until sections.length()).sumOf {
                sections.getJSONObject(it).getJSONArray("atividades").length()
            }
            assertEquals(10, totalCards)
        }
        val blockedPayload = JSONObject()
            .put("categorias", JSONArray())
            .put("secoes", JSONArray())
            .put("jogos_bloqueados", JSONArray().put("4ano-gm1"))
        val filtered = GameApi.reconcileCatalogWithBundledManifest(blockedPayload, bundled, "4ano")
        assertEquals(9, filtered.size)
        assertFalse(filtered.containsKey("4ano-gm1"))
    }
}
