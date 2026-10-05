package com.example.apptcc

import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.JavascriptInterface
import androidx.activity.compose.setContent
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class GamePhasesTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    class ReportBridge {
        var done = CountDownLatch(1)
        var result = ""
        @JavascriptInterface fun report(value: String) { result = value; done.countDown() }
    }
    @Test fun legacyRoundsAndRestarts() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        lateinit var web: WebView
        var loaded = CountDownLatch(1)
        val bridge = ReportBridge()
        compose.activityRule.scenario.onActivity { activity -> activity.setContent {
            AppSafeFrame { AndroidView(modifier = Modifier.fillMaxSize(), factory = {
                WebView(it).apply {
                    settings.javaScriptEnabled = true; settings.allowFileAccess = true
                    settings.domStorageEnabled = true; settings.blockNetworkLoads = true
                    addJavascriptInterface(bridge, "QAReport")
                    webViewClient = object : WebViewClient() { override fun onPageFinished(view: WebView?, url: String?) { loaded.countDown() } }
                    web = this
                }
            }) }
        } }
        compose.waitForIdle()
        val configs = listOf(
            Triple("g1", "bancoAnimais.length", "[...habitatsCards].find(e => (e.dataset.habitat === animalAtual.habitat) === right)"),
            Triple("g2", "bancoObjetos.length", "[...lixeirasCards].find(e => (e.dataset.tipo === objetoAtual.tipo) === right)"),
            Triple("g3", "listaAnimais.length", "[...document.querySelectorAll('.animal-card')].find(e => (e.dataset.id === animalCorreto.id) === right)"),
            Triple("2ano/2ano/g2", "totalItens", "(()=>{const item=[...itens].find(e=>!e.classList.contains('usado'));const biome=[...biomas].find(e=>(e.dataset.bioma===item?.dataset.bioma)===right);return {click(){item?.click();biome?.click()}}})()"),
            Triple("mat3", "1", "[...document.querySelectorAll('.balao-item:not(.estourado)')].find(e => (Number(e.textContent) === numeroObjetivo) === right)")
        )
        val report = JSONArray()
        for ((game,total,option) in configs) {
            loaded = CountDownLatch(1); bridge.done = CountDownLatch(1)
            val base = if (game.contains("/")) "jogos/$game/" else "jogos/1ano/$game/"
            val scriptName = game.substringAfterLast('/')
            val source = context.assets.open(base + "$scriptName.js").bufferedReader().readText()
            val hook = if (game.contains("/")) "window.__qa={total:$total,option(right){return $option},lives(){return vidas},home(){homeBtn.click()},touchOnly:true};" else "window.__qa={total:$total,option(right){return $option},lives(){return vidas},restart(){btnReiniciar.click()},home(){btnHome.click()}};"
            val insertion = if (game.contains("/")) source.length else source.lastIndexOf("});")
            val instrumented = source.substring(0,insertion) + hook + source.substring(insertion)
            val setup = """<script>
              window.results=[];window.errors=[];window.homes=0;
              window.AndroidBridge={finish(value){results.push(JSON.parse(value))},goHome(){homes++}};
              window.addEventListener('error',e=>errors.push(e.message));
              window.addEventListener('unhandledrejection',e=>errors.push(String(e.reason)));
            </script>"""
            val html = context.assets.open(base + "index.html").bufferedReader().readText()
                .replace("<head>", "<head>" + setup)
                .replace("<script src=\"$scriptName.js\"></script>", "<script>" + instrumented + "</script>")
            compose.runOnUiThread { web.loadDataWithBaseURL("file:///android_asset/$base",html,"text/html","UTF-8",null) }
            assertTrue("load $game", loaded.await(20,TimeUnit.SECONDS))
            compose.runOnUiThread { web.evaluateJavascript("""
                (async()=>{
                  const checks=[];
                  const check=(ok,name)=>checks.push({name,ok:!!ok});
                  const pause=()=>new Promise(r=>setTimeout(r,1200));
                  const assets=()=>{const bad=[...document.images].filter(e=>e.src && e.complete && !e.naturalWidth);check(!bad.length,'imagens '+bad.map(e=>e.src).join(','));};
                  try {
                    await pause();check(!!window.__qa,'inicialização');
                    for(let i=0;i<__qa.total;i++){assets();const e=__qa.option(true);check(!!e,'opção correta '+i);e.click();e.click();await pause();}
                    check(results.length===1 && results[0].concluido && results[0].acertos===__qa.total && results[0].erros===0,'vitória e clique duplo');
                    if(__qa.touchOnly){__qa.home();check(homes===1,'saída');check(errors.length===0,'erros JavaScript');QAReport.report(JSON.stringify({game:'$game',checks,results,errors}));return;}
                    const before=__qa.lives();__qa.option(false)?.click();check(__qa.lives()===before,'bloqueio após vitória');
                    __qa.restart();await pause();check(__qa.lives()===3,'reinício após vitória');
                    for(let i=0;i<3;i++){const e=__qa.option(false);e.click();e.click();check(__qa.lives()===2-i,'um erro por toque '+i);await pause();}
                    check(results.length===2 && !results[1].concluido && results[1].erros===3 && results[1].acertos===0,'derrota sem herdar pontos');
                    __qa.restart();await pause();
                    for(let i=0;i<__qa.total;i++){__qa.option(true).click();await pause();}
                    check(results.length===3 && results[2].concluido && results[2].erros===0,'vitória após derrota');
                    __qa.home();check(homes===1,'saída');check(errors.length===0,'erros JavaScript '+errors.join(';'));
                  }catch(e){check(false,String(e));}
                  QAReport.report(JSON.stringify({game:'$game',checks,results,errors}));
                })();
            """,null) }
            assertTrue("execução $game", bridge.done.await(60,TimeUnit.SECONDS))
            report.put(JSONObject(bridge.result))
        }
        File(context.getExternalFilesDir(null),"fases-jogos.json").writeText(report.toString(2))
        compose.runOnUiThread { web.destroy() }
        val failures = (0 until report.length()).flatMap { i ->
            val row=report.getJSONObject(i); val checks=row.getJSONArray("checks")
            (0 until checks.length()).map { checks.getJSONObject(it) }.filter { !it.getBoolean("ok") }.map { row.getString("game")+": "+it.getString("name") }
        }
        assertTrue(failures.joinToString("\n"),failures.isEmpty())
    }
}
