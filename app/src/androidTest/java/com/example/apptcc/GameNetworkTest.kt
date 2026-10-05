package com.example.apptcc

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.apptcc.ui.game.GameApi
import com.example.apptcc.ui.game.GameWebViewScreen
import com.example.apptcc.ui.theme.AppTccTheme
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL
import java.io.File

class GameNetworkTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private fun control(body: JSONObject = JSONObject()): JSONObject {
        val connection=URL("http://127.0.0.1:3000/qa").openConnection() as HttpURLConnection
        try {
            connection.requestMethod="POST";connection.connectTimeout=3000;connection.readTimeout=3000
            connection.doOutput=true;connection.setRequestProperty("Content-Type","application/json")
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
            return JSONObject(connection.inputStream.bufferedReader().use { it.readText() }).getJSONObject("data")
        } finally { connection.disconnect() }
    }
    private fun findWeb(view: View): WebView? {
        if(view is WebView)return view
        if(view is ViewGroup)for(i in 0 until view.childCount)findWeb(view.getChildAt(i))?.let{return it}
        return null
    }
    @Test fun actualHttpLossAndRetryFromResultScreen() {
        val childId="eeeeeeeeeeeeeeeeeeeeeeee"
        val prefs=context.getSharedPreferences("pending_games",Context.MODE_PRIVATE)
        fun testKeys()=prefs.all.filterValues { value -> runCatching { JSONObject(value as String).optString("crianca_id")==childId }.getOrDefault(false) }.keys
        assertTrue("Não sobrescrever dados de outro teste",testKeys().isEmpty())
        var finishedScore=-1
        try {
            control(JSONObject().put("reset",true))
            val game=runBlocking {
                val selected=GameApi.login("rede@example.invalid","somente-teste").single()
                GameApi.child=selected; GameApi.catalog(context,selected)
                GameApi.availableGames.values.single()
            }
            compose.activityRule.scenario.onActivity { activity -> activity.setContent { AppTccTheme { AppSafeFrame {
                GameWebViewScreen(game.slug, {}, { _,score->finishedScore=score })
            } } } }
            var web: WebView?=null
            compose.waitUntil(15000) { compose.runOnUiThread { web=findWeb(compose.activity.window.decorView) }; web!=null }
            Thread.sleep(1400);compose.waitForIdle()
            control(JSONObject().put("mode","offline"))
            compose.runOnUiThread { web!!.evaluateJavascript("LudikoGame.correct();LudikoGame.finish(true,3)",null) }
            compose.waitUntil(15000) { compose.onAllNodesWithText("Tentar novamente").fetchSemanticsNodes().isNotEmpty() }
            val key=testKeys().single();val stored=prefs.getString(key,null)
            assertEquals(0,control().getInt("score"))
            control(JSONObject().put("mode","lost-response"))
            compose.onNodeWithText("Tentar novamente").performClick()
            compose.waitUntil(15000) { compose.onAllNodesWithText("Não conseguimos acessar o servidor. Confira sua conexão e tente novamente.").fetchSemanticsNodes().isNotEmpty() }
            assertEquals(stored,prefs.getString(key,null))
            assertEquals(10,control().getInt("score"))
            control(JSONObject().put("mode","ok"))
            compose.onNodeWithText("Tentar novamente").performClick()
            compose.waitUntil(15000) { compose.onAllNodesWithText("10 pontos acumulados").fetchSemanticsNodes().isNotEmpty() }
            assertTrue(testKeys().isEmpty())
            val report=control();assertEquals(1,report.getJSONArray("accepted").length());assertEquals(key,report.getJSONArray("accepted").getString(0))
            compose.onNodeWithContentDescription("Voltar aos jogos").performClick();assertEquals(10,finishedScore)
            File(context.getExternalFilesDir(null),"rede-reenvio.json").writeText(report.toString(2))
        } finally {
            testKeys().forEach { prefs.edit().remove(it).commit() }
            GameApi.logout()
        }
    }
}
