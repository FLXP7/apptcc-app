package com.example.apptcc

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import com.example.apptcc.ui.game.PendingGameResults
import kotlinx.coroutines.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class PendingResultsTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun prefs(name: String) = context.getSharedPreferences("qa_results_$name", Context.MODE_PRIVATE)
    private fun result(id: String, child: String = "child-a") = JSONObject().put("partida_id",id)
        .put("crianca_id",child).put("slug_jogo","teste").put("acertos",1).put("erros",0)
        .put("vidas_restantes",3).put("tempo_segundos",15).put("concluido",true)
    private fun response(score: Int) = JSONObject().put("crianca",JSONObject().put("total_pontos",score))

    @Test fun networkLossAndConcurrentRetry() = runBlocking {
        val store = prefs("network"); store.edit().clear().commit()
        try {
            PendingGameResults.queue(store,result("one"))
            PendingGameResults.queue(store,result("two","child-b"))
            try { PendingGameResults.sync(store,"child-a",0) { throw IOException("sem rede") }; fail("Deve informar falha") }
            catch (_: IOException) { }
            assertEquals(setOf("one","two"),store.all.keys)
            val accepted = mutableSetOf<String>(); var score = 0; var sends = 0
            suspend fun server(value: JSONObject, loseResponse: Boolean): JSONObject {
                sends++; if (accepted.add(value.getString("partida_id"))) score += 10
                delay(50)
                if (loseResponse) throw IOException("conexão caiu depois da gravação")
                return response(score)
            }
            try { PendingGameResults.sync(store,"child-a",0) { server(it,true) }; fail("Resposta perdida") }
            catch (_: IOException) { }
            assertTrue(store.contains("one"))
            coroutineScope { List(2) { async { PendingGameResults.sync(store,"child-a",score) { server(it,false) } } }.awaitAll() }
            assertEquals(10,score); assertEquals(2,sends)
            assertEquals(setOf("two"),store.all.keys)
            assertEquals("child-b",JSONObject(store.getString("two",null)!!).getString("crianca_id"))
        } finally { store.edit().clear().commit() }
    }

    // Executados em processos separados pelo roteiro ADB, sem limpar dados reais do aplicativo.
    @Test fun prepareProcessDeath() {
        val store=prefs("process"); store.edit().clear().commit()
        PendingGameResults.queue(store,result("durable"))
        assertTrue(store.contains("durable"))
    }
    @Test fun recoverAfterProcessDeath() = runBlocking {
        val store=prefs("process")
        assertTrue("Partida deve sobreviver ao force-stop",store.contains("durable"))
        val score=PendingGameResults.sync(store,"child-a",0) {
            assertEquals("durable",it.getString("partida_id")); assertEquals(15,it.getInt("tempo_segundos")); response(10)
        }
        assertEquals(10,score); assertTrue(store.all.isEmpty())
    }
}
