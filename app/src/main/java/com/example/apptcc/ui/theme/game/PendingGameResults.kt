package com.example.apptcc.ui.game

import android.content.SharedPreferences
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

internal object PendingGameResults {
    private val sending = Mutex()

    fun queue(preferences: SharedPreferences, result: JSONObject) {
        check(preferences.edit().putString(result.getString("partida_id"), result.toString()).commit()) {
            "Não foi possível guardar a partida no dispositivo."
        }
    }

    suspend fun sync(preferences: SharedPreferences, childId: String, initialScore: Int,
                     send: suspend (JSONObject) -> JSONObject): Int = sending.withLock {
        var score = initialScore
        for ((key, value) in preferences.all) {
            val result = JSONObject(value as String)
            if (result.getString("crianca_id") != childId) continue
            // A mesma identidade é usada mesmo quando a resposta da primeira tentativa se perde.
            val response = send(result)
            score = response.getJSONObject("crianca").getInt("total_pontos")
            check(preferences.edit().remove(key).commit()) {
                "O resultado foi enviado, mas a confirmação local falhou. Tente sincronizar novamente."
            }
        }
        score
    }
}
