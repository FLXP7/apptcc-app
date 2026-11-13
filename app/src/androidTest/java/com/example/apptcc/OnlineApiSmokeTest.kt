package com.example.apptcc

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

/** Runs against the public API from the actual device, without account mutations. */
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
            assertEquals("${i + 1}ano", years.getJSONObject(i).getString("id"))
            assertTrue(years.getJSONObject(i).getInt("total_jogos") > 0)
        }
        val games = get("/api/jogos?ano=4ano").getJSONArray("data")
        assertEquals(9, games.length())
        for (i in 0 until games.length()) assertEquals("4ano", games.getJSONObject(i).getString("ano_escolar"))
    }
}
