package com.example.apptcc

import android.graphics.Bitmap
import android.os.SystemClock
import android.view.MotionEvent
import android.webkit.*
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.test.platform.app.InstrumentationRegistry
import com.example.apptcc.ui.game.GamePlaybackController
import com.example.apptcc.ui.game.GameHomeButton
import com.example.apptcc.ui.theme.*
import com.example.apptcc.ui.home.*
import org.json.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class AudioInteractionTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private lateinit var web: WebView
    private lateinit var playback: GamePlaybackController
    private var paused by mutableStateOf(false)
    private var homes = 0
    private val results = java.util.concurrent.ConcurrentLinkedQueue<String>()
    class Bridge(private val playback: GamePlaybackController, private val results: java.util.Queue<String>) {
        @JavascriptInterface fun hasNativeHome() = true
        @JavascriptInterface fun speak(text: String, rate: Double, pitch: Double, id: String) = playback.speak(text, rate, pitch, id)
        @JavascriptInterface fun stopSpeech() = playback.stopSpeech()
        @JavascriptInterface fun releaseAudioFocus() = playback.releaseAudioFocus()
        @JavascriptInterface fun interrupted() = playback.interrupted()
        @JavascriptInterface fun finish(json: String) { results.add(json) } // sem partidas de teste no Atlas
        @JavascriptInterface fun goHome() = Unit
    }
    private fun mount() {
        compose.activityRule.scenario.onActivity { activity ->
            activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            playback = GamePlaybackController(activity) { paused = true }
            activity.lifecycle.addObserver(playback)
            activity.setContent { AppTccTheme { AppSafeFrame { Column {
                GameHomeButton({ homes++ })
                Box(Modifier.weight(1f)) {
                    AndroidView(modifier = Modifier.fillMaxSize(), factory = {
                        WebView(it).apply {
                            settings.javaScriptEnabled = true; settings.allowFileAccess = true
                            settings.domStorageEnabled = true; settings.blockNetworkLoads = true
                            settings.useWideViewPort = true; settings.loadWithOverviewMode = true
                            settings.mediaPlaybackRequiresUserGesture = true
                            web = this; playback.web = this
                            addJavascriptInterface(Bridge(playback, results), "AndroidBridge")
                        }
                    })
                    if (paused) Surface(Modifier.fillMaxSize()) {
                        Button(onClick = { if (playback.resume()) paused = false }) { Text("Continuar jogando") }
                    }
                }
            } } } }
        }
        compose.waitForIdle()
        compose.runOnUiThread { assertTrue(playback.resume()) }
    }
    private fun js(source: String): Any {
        val done = CountDownLatch(1); var answer = "null"
        compose.runOnUiThread { web.evaluateJavascript(source) { answer = it; done.countDown() } }
        assertTrue(done.await(5, TimeUnit.SECONDS))
        return JSONTokener(answer).nextValue()
    }
    private fun load(path: String, animals: Boolean = false, plan: JSONObject? = null) {
        val latch = CountDownLatch(1)
        val base = "jogos/" + path.substringBeforeLast('/') + "/"
        var html = context.assets.open("jogos/$path").bufferedReader().readText()
        results.clear()
        if (plan != null) {
            val name = plan.getString("script")
            val source = context.assets.open(if (plan.optBoolean("mission")) "jogos/$name" else base + name).bufferedReader().readText()
            val point = when {
                plan.optBoolean("mission") -> source.lastIndexOf("})();")
                plan.optBoolean("closure") -> source.lastIndexOf("});")
                else -> source.length
            }
            val instrumented = source.substring(0,point) + plan.getString("hook") + source.substring(point)
            html = html.replace(Regex("<script src=\"[^\"]*${Regex.escape(name)}\"></script>")) { "<script>$instrumented</script>" }
        }
        if (animals) {
            val source = context.assets.open(base + "g3.js").bufferedReader().readText()
            val point = source.lastIndexOf("});")
            val hook = "window.qaAnimal={audio:animalAudio,ids:listaAnimais.map(a=>a.id),choose(id){pararAnimal();animalCorreto=listaAnimais.find(a=>a.id===id);respostaEmTransicao=false;}};"
            html = html.replace("<script src=\"g3.js\"></script>", "<script>" + source.substring(0, point) + hook + source.substring(point) + "</script>")
        }
        html = html.replace("<head>", "<head><script>window.qaErrors=[];window.qaTouches=0;window.addEventListener('error',e=>qaErrors.push(e.message));window.addEventListener('unhandledrejection',e=>qaErrors.push(String(e.reason)));document.addEventListener('click',e=>{qaTouches++;window.qaHit=window.qaExpected?.contains(e.target)||false;window.qaLastTarget=e.target.outerHTML.slice(0,250)},true);</script>")
        compose.runOnUiThread {
            paused = false; playback.resume()
            web.webViewClient = object : WebViewClient() { override fun onPageFinished(view: WebView?, url: String?) { latch.countDown() } }
            web.loadDataWithBaseURL("file:///android_asset/$base",html,"text/html","UTF-8",null)
        }
        assertTrue(path, latch.await(15,TimeUnit.SECONDS)); SystemClock.sleep(1200)
        compose.waitForIdle()
    }
    private fun tap(selector: String) {
        tapElement("document.querySelector(${JSONObject.quote(selector)})")
    }
    private fun tapElement(expression: String) {
        js("window.qaExpected=($expression);window.qaHit=null;qaExpected.scrollIntoView({block:'center'})")
        SystemClock.sleep(180)
        val point = JSONArray(js("JSON.stringify((()=>{const r=($expression).getBoundingClientRect();return [r.left+r.width/2,r.top+r.height/2,innerWidth]})())") as String)
        val location=IntArray(2); var scale=1f
        compose.runOnUiThread { web.getLocationOnScreen(location); scale=web.width.toFloat()/point.getDouble(2).toFloat() }
        val x=location[0]+point.getDouble(0).toFloat()*scale; val y=location[1]+point.getDouble(1).toFloat()*scale
        val now=SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP)) {
            val event=MotionEvent.obtain(now,SystemClock.uptimeMillis(),action,x,y,0)
            instrumentation.sendPointerSync(event); event.recycle()
        }
        SystemClock.sleep(220)
        assertEquals(js("JSON.stringify({target:qaLastTarget,expected:qaExpected.outerHTML.slice(0,250),rect:qaExpected.getBoundingClientRect().toJSON(),viewport:[innerWidth,innerHeight,scrollY],modal:document.querySelector('.modal')?.getBoundingClientRect().toJSON(),pointer:getComputedStyle(qaExpected).pointerEvents})").toString(),true,js("qaHit"))
    }
    private fun save(name: String, value: String) { File(context.getExternalFilesDir(null),name).writeText(value) }
    private fun close() { compose.runOnUiThread { compose.activity.lifecycle.removeObserver(playback); playback.close(); web.destroy() } }

    @Test fun realRecordingsAndActivityInterruptions() {
        mount()
        try {
            load("1ano/g3/index.html",true)
            val report=JSONArray(); val ids=JSONArray(js("JSON.stringify(qaAnimal.ids)") as String)
            for (index in 0 until ids.length()) {
                val id=ids.getString(index)
                js("qaAnimal.choose(${JSONObject.quote(id)})")
                tap("#ouvir-animal")
                val result=JSONObject(js("JSON.stringify({duration:qaAnimal.audio.duration,time:qaAnimal.audio.currentTime,paused:qaAnimal.audio.paused,error:qaAnimal.audio.error?.code||0,source:qaAnimal.audio.src})") as String)
                result.put("animal",id); report.put(result)
                assertEquals(result.toString(),0,result.getInt("error"))
                assertTrue(result.toString(),result.getDouble("duration")>0 && result.getDouble("time")>0)
                js("qaAnimal.audio.pause()")
            }
            js("qaAnimal.choose('leao');window.qaTicks=0;setInterval(()=>qaTicks++,100)")
            tap("#ouvir-animal")
            compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
            SystemClock.sleep(500)
            val frozen=js("qaTicks")
            assertEquals(true,js("qaAnimal.audio.paused && LudikoRuntime.paused"))
            SystemClock.sleep(1000); assertEquals(frozen,js("qaTicks"))
            compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
            instrumentation.uiAutomation.executeShellCommand("am start -W -f 0x20000 -n com.example.app/com.example.apptcc.MainActivity").use { android.os.ParcelFileDescriptor.AutoCloseInputStream(it).readBytes() }
            compose.waitUntil(5000) { compose.activity.hasWindowFocus() }
            val resumePoint=compose.onNodeWithText("Continuar jogando").assertExists().fetchSemanticsNode().boundsInWindow.center
            val resumeTime=SystemClock.uptimeMillis()
            for(action in listOf(MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP)) {
                val event=MotionEvent.obtain(resumeTime,SystemClock.uptimeMillis(),action,resumePoint.x,resumePoint.y,0)
                instrumentation.sendPointerSync(event); event.recycle(); SystemClock.sleep(50)
            }
            compose.waitForIdle()
            compose.onNodeWithText("Continuar jogando").assertDoesNotExist()
            SystemClock.sleep(400); assertTrue((js("qaTicks") as Number).toInt()>(frozen as Number).toInt())
            tap("#ouvir-animal"); File(context.getExternalFilesDir(null),"retomada.png").outputStream().use { instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG,100,it) }; assertEquals(js("JSON.stringify({paused:LudikoRuntime.paused,status:document.querySelector('#status-audio').textContent,touches:qaTouches,time:qaAnimal.audio.currentTime,hidden:document.hidden})").toString(),false,js("qaAnimal.audio.paused"))
            js("qaAnimal.audio.pause();window.qaSpeech='pending';const u=new SpeechSynthesisUtterance('Vamos brincar.');u.onend=()=>qaSpeech='done';u.onerror=()=>qaSpeech='error';speechSynthesis.speak(u)")
            val deadline=SystemClock.uptimeMillis()+15000
            while(js("qaSpeech")=="pending" && SystemClock.uptimeMillis()<deadline) SystemClock.sleep(300)
            assertEquals("Narração nativa em português", "done",js("qaSpeech"))
            assertEquals("[]",js("JSON.stringify(qaErrors)"))
            save("audios-reais.json",report.toString(2))
            compose.onNodeWithContentDescription("Voltar aos jogos").performClick(); assertEquals(1,homes)
        } finally { close() }
    }

    @Test fun humanAnimalListening() {
        mount()
        try {
            load("1ano/g3/index.html", true)
            val names = linkedMapOf("cachorro" to "Cachorro", "gato" to "Gato", "leao" to "Leão",
                "elefante" to "Elefante", "macaco" to "Macaco", "cobra" to "Cascavel")
            val report = JSONArray()
            for ((id, name) in names) {
                js("qaAnimal.choose(${JSONObject.quote(id)})")
                tap("#ouvir-animal")
                js("document.querySelector('#status-audio').textContent=${JSONObject.quote("Teste de áudio: $name")}")
                SystemClock.sleep(1000)
                report.put(JSONObject().put("animal", name).put("error", js("qaAnimal.audio.error?.code||0")))
                SystemClock.sleep(6000)
                js("qaAnimal.audio.pause()")
                SystemClock.sleep(1000)
            }
            val manager = context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
            val outputs = manager.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS).map { it.type }
            save("escuta-animais.json", JSONObject().put("gravacoes", report).put("tiposSaidaDisponiveis", JSONArray(outputs)).toString(2))
        } finally { close() }
    }

    @Test fun allRoundsByTouch() {
        mount()
        val report = JSONArray()
        try {
            val plans = JSONArray(instrumentation.context.assets.open("game-qa.json").bufferedReader().readText())
            val only = InstrumentationRegistry.getArguments().getString("gamePath")
            for (index in 0 until plans.length()) {
                val plan = plans.getJSONObject(index); val path = plan.getString("path")
                if (only != null && !path.startsWith(only)) continue
                val row = JSONObject().put("path",path)
                try {
                    load(path, plan = plan)
                    assertEquals(path, "object", js("typeof qa"))
                    val total = (js("qa.total") as Number).toInt()
                    val transition = if (plan.optBoolean("mission")) 300L else if (path.startsWith("2ano/2ano/")) 1500L else 1200L
                    fun answer(right: Boolean) {
                        val count = (js("window.qaTargets=qa.targets($right);qaTargets.length") as Number).toInt()
                        for (target in 0 until count) tapElement("qaTargets[$target]")
                        SystemClock.sleep(transition)
                        if (results.isEmpty() && js("Boolean(qa.next())") == true) {
                            js("window.qaNext=qa.next()")
                            tapElement("qaNext"); SystemClock.sleep(transition)
                        }
                        assertEquals(path, "[]",js("JSON.stringify(qaErrors)"))
                    }
                    repeat(total) { row.put("step",it).put("mode","win"); answer(true) }
                    assertEquals(path,1,results.size)
                    val win = JSONObject(results.peek()!!)
                    assertTrue(path,win.getBoolean("concluido"))
                    assertEquals(path,total,win.getInt("acertos"))
                    assertEquals(path,0,win.getInt("erros"))
                    row.put("answers",total).put("win",win)
                    load(path, plan = plan)
                    repeat(3) { row.put("step",it).put("mode","loss"); answer(false) }
                    assertEquals(path,1,results.size)
                    val lost=JSONObject(results.peek()!!)
                    assertFalse(path,lost.getBoolean("concluido")); assertEquals(path,3,lost.getInt("erros"))
                    row.put("loss",lost).put("ok",true)
                } catch (e: Throwable) {
                    row.put("ok",false).put("error",e.toString())
                    runCatching { row.put("state",js("JSON.stringify({paused:LudikoRuntime.paused,lives:qa.lives(),text:document.body.innerText.slice(-900),errors:qaErrors,touches:qaTouches})")) }
                    compose.waitForIdle()
                    File(context.getExternalFilesDir(null),"falha-fase-$index.png").outputStream().use {
                        instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG,100,it)
                    }
                }
                report.put(row); save("fases-toques.json",report.toString(2))
                android.util.Log.i("LudikoQA",row.toString())
            }
            val failed=(0 until report.length()).map { report.getJSONObject(it) }.filter { !it.getBoolean("ok") }
            assertTrue(failed.joinToString("\n"),failed.isEmpty())
        } finally { close() }
    }

    @Test fun externalAudioFocusPausesGame() {
        mount()
        val granted=CountDownLatch(1);var focusResult=-1
        val service=android.content.Intent().setClassName(instrumentation.context.packageName,"com.example.apptcc.ExternalAudioService")
        val receiver=object:android.content.BroadcastReceiver(){override fun onReceive(c:android.content.Context?,i:android.content.Intent?) {
            focusResult=i?.getIntExtra("result",-1)?:-1;granted.countDown()
        }}
        androidx.core.content.ContextCompat.registerReceiver(context,receiver,android.content.IntentFilter("com.example.apptcc.QA_FOCUS"),androidx.core.content.ContextCompat.RECEIVER_EXPORTED)
        try {
            load("1ano/g3/index.html",true)
            js("qaAnimal.choose('leao');window.qaTicks=0;setInterval(()=>qaTicks++,100)")
            tap("#ouvir-animal")
            compose.runOnUiThread { context.startForegroundService(service) }
            assertTrue(granted.await(5,TimeUnit.SECONDS));assertEquals(android.media.AudioManager.AUDIOFOCUS_REQUEST_GRANTED,focusResult)
            SystemClock.sleep(1000); compose.waitForIdle()
            assertEquals(js("JSON.stringify({paused:LudikoRuntime.paused,audio:qaAnimal.audio.paused,time:qaAnimal.audio.currentTime})").toString(),true,js("LudikoRuntime.paused && qaAnimal.audio.paused"))
            val frozen=js("qaTicks"); SystemClock.sleep(1000); assertEquals(frozen,js("qaTicks"))
            context.stopService(service)
            compose.onNodeWithText("Continuar jogando").performClick(); compose.waitForIdle()
            tap("#ouvir-animal")
            assertEquals(false,js("qaAnimal.audio.paused"))
            save("interrupcao-foco.json", """{"focoExterno":true,"audioPausado":true,"tempoCongelado":true,"retomada":true}""")
        } finally { context.stopService(service); context.unregisterReceiver(receiver); close() }
    }

    @Test fun firstTouchAndPauseInEveryGame() {
        mount()
        try {
            val games=JSONObject(context.assets.open("jogos/games-manifest.json").bufferedReader().readText()).getJSONArray("jogos")
            val report=JSONArray()
            for(index in 0 until games.length()) {
                val game=games.getJSONObject(index); load(game.getString("rota_web"))
                val selector=js("(()=>{const list=['#ouvir-animal','#lupaBtn','.habitat-card','.lixeira-card','.animal-card','.item','.objeto','.celula','.btn-opcao','.opcao','.choice','.letra','.silaba','.peixe-opcao','.item-fruta','.balao-item'];return list.find(s=>document.querySelector(s))||'#somBtn'})()") as String
                tap(selector)
                assertTrue(game.toString(),(js("qaTouches") as Number).toInt()>0)
                js("window.qaTicks=0;setInterval(()=>qaTicks++,100);LudikoRuntime.pause()")
                val frozen=js("qaTicks"); SystemClock.sleep(200); assertEquals(frozen,js("qaTicks"))
                js("LudikoRuntime.resume()")
                assertEquals("[]",js("JSON.stringify(qaErrors)"))
                val hidden=js("[...document.querySelectorAll('#btn-home,#homeBtn,.jogo>.home,[data-game-home]')].every(e=>getComputedStyle(e).display==='none')")
                assertEquals(game.getString("slug"),true,hidden)
                report.put(JSONObject().put("game",game.getString("slug")).put("touch",selector).put("paused",true).put("nativeHomeOnly",true))
                js("LudikoRuntime.stop()")
            }
            save("interacao-27-jogos.json",report.toString(2))
        } finally { close() }
    }

    @Test fun welcomeButtonsAndSettingsEntry() {
        var login=0; var signup=0; var settings=0
        compose.activityRule.scenario.onActivity { it.setContent { AppTccTheme { AppSafeFrame { KidsScreen({login++},{signup++}) } } } }
        val enter=compose.onNodeWithText("Entrar"); val create=compose.onNodeWithText("Criar conta")
        enter.performScrollTo(); val enterBounds=enter.fetchSemanticsNode().boundsInRoot
        create.performScrollTo(); assertTrue(create.fetchSemanticsNode().boundsInRoot.top>=enterBounds.bottom)
        create.performClick(); enter.performClick(); assertEquals(1,login); assertEquals(1,signup)
        File(context.getExternalFilesDir(null),"inicio-atualizado.png").outputStream().use { compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG,100,it) }
        compose.activityRule.scenario.onActivity { it.setContent { AppTccTheme { AppSafeFrame { HomeScreen(HomeUiState("Teste",0,emptyList(),emptyList()),{settings++}) } } } }
        compose.onNodeWithText("Configurações").assertDoesNotExist(); compose.onNodeWithText("Trocar criança").assertDoesNotExist()
        compose.onNodeWithContentDescription("Painel de Configurações").performClick(); assertEquals(1,settings)
    }
}








