package com.example.apptcc

import android.graphics.Bitmap
import android.webkit.*
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.test.platform.app.InstrumentationRegistry
import com.example.apptcc.ui.parents.ParentAreaScreen
import com.example.apptcc.ui.parents.ParentAreaState
import com.example.apptcc.ui.theme.AppTccTheme
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class ParentAndGamesTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun shot(name: String) {
        if (InstrumentationRegistry.getArguments().getString("skipScreenshots") == "true") return
        File(context.getExternalFilesDir(null), name).outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
    @Test fun parentSettingsUseSelectedProfileAndDiscardUnsavedChanges() {
        val state = ParentAreaState().apply {
            unlocked = true
            data = JSONObject("""{"nome":"Responsável de teste","email":"teste@example.invalid","configuracoes":{"limite_tempo_minutos":120,"jogos_bloqueados":[]},"criancas":[{"_id":"000000000000000000000001","nome":"Perfil de teste","ano_escolar":"1ano"}],"jogos":[{"slug":"g1","titulo":"Jogo de teste","ano_escolar":"1ano"}]}""")
            selected = "000000000000000000000001"
            minutes = "120"
            dashboard = JSONObject("""{"partidas":7,"acertos":20,"erros":4,"pontos":120,"dias":[{"data":"2026-09-05","segundos":0},{"data":"2026-09-06","segundos":600},{"data":"2026-09-07","segundos":1500},{"data":"2026-09-08","segundos":300},{"data":"2026-09-09","segundos":1200},{"data":"2026-09-10","segundos":900},{"data":"2026-09-11","segundos":120}],"progresso":[{"titulo_categoria":"Português","acertos":8,"erros":2},{"titulo_categoria":"Matemática","acertos":12,"erros":2}],"favorito":{"nome":"Jogo de teste","acessos":3}} """)
        }
        compose.activityRule.scenario.onActivity { it.setContent { AppTccTheme { AppSafeFrame { ParentAreaScreen({}, {}, {}, state) } } } }
        compose.onNodeWithText("Perfil de teste · 1º ano").assertExists()
        shot("responsavel-painel.png")
        compose.onNodeWithText("Configurações da conta").performScrollTo().performClick()
        shot("responsavel-configuracoes.png")
        compose.onNodeWithText("Limite diário de jogos").performScrollTo().performClick()
        compose.onNodeWithText("Minutos por dia").performTextReplacement("9999")
        compose.onNodeWithText("Salvar limite").performScrollTo().performClick()
        compose.onNodeWithText("Informe de 0 a 1440 minutos.").assertExists()
        compose.onNodeWithContentDescription("Voltar").performScrollTo().performClick()
        compose.onNodeWithText("Limite diário de jogos").performScrollTo().performClick()
        compose.onNodeWithText("120").assertExists()
        shot("responsavel-limite.png")
    }
    @Test fun allBundledGamesFitPhoneViewport() {
        val arguments = InstrumentationRegistry.getArguments()
        val zoom = arguments.getString("textZoom")?.toIntOrNull() ?: 100
        val narrow = arguments.getString("narrow") == "true"
        val games = JSONObject(context.assets.open("jogos/games-manifest.json").bufferedReader().readText()).getJSONArray("jogos")
        lateinit var web: WebView
        var loaded = CountDownLatch(1)
        val failures = mutableListOf<String>()
        val report = JSONArray()
        compose.activityRule.scenario.onActivity { activity ->
            activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity.setContent { AppTccTheme { AppSafeFrame {
                Column(Modifier.fillMaxSize()) {
                    Text("Prévia de teste · jogos", Modifier.height(56.dp))
                    AndroidView(modifier = (if (narrow) Modifier.width(320.dp) else Modifier.fillMaxWidth()).weight(1f), factory = {
                        WebView(it).apply {
                            settings.javaScriptEnabled = true; settings.domStorageEnabled = true
                            settings.allowFileAccess = true; settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true; settings.blockNetworkLoads = true
                            settings.textZoom = zoom
                            webViewClient = object : WebViewClient() { override fun onPageFinished(view: WebView?, url: String?) { loaded.countDown() } }
                            web = this
                        }
                    })
                }
            } } }
        }
        compose.waitForIdle()
        for (index in 0 until games.length()) {
            val game = games.getJSONObject(index)
            val slug = game.getString("slug")
            loaded = CountDownLatch(1)
            compose.runOnUiThread { web.loadUrl("file:///android_asset/jogos/${game.getString("rota_web")}") }
            assertTrue("Carregamento: $slug", loaded.await(15, TimeUnit.SECONDS))
            android.os.SystemClock.sleep(1000)
            val evaluated = CountDownLatch(1)
            var result = ""
            compose.runOnUiThread {
                web.evaluateJavascript("""JSON.stringify((()=>{
                  const visible=e=>{for(let p=e;p;p=p.parentElement){let s=getComputedStyle(p);if(s.display==='none'||s.visibility==='hidden'||s.opacity==='0')return false;}return e.getBoundingClientRect().width>0;};
                  const outside=[...document.querySelectorAll('button,.habitat-card,.lixeira-card,.animal-card,.balao-item,.chegada,.area-moderno .opcao span')].filter(visible).filter(e=>{const r=e.getBoundingClientRect();return r.left < -3 || r.right > innerWidth+3;}).map(e=>e.id||e.className);
                  const broken=[...document.images].filter(visible).filter(e=>e.getAttribute('src') && e.complete && e.naturalWidth===0).map(e=>e.getAttribute('src'));
                  const h=document.querySelector('.topo-controles,.topo'),t=document.querySelector('.orientacao-titulo');
                  const intersects=(a,b)=>{const x=a.getBoundingClientRect(),y=b.getBoundingClientRect();return Math.min(x.right,y.right)>Math.max(x.left,y.left)+2 && Math.min(x.bottom,y.bottom)>Math.max(x.top,y.top)+2;};
                  const lifeIcons=[...document.querySelectorAll('.vidas img,.vidas-container img,.coracao')].filter(visible);
                  const controls=[...document.querySelectorAll('.topo button,.topo-controles button,.jogo > .botaoImagem')].filter(visible);
                  const controlsOverLives=controls.filter(button=>lifeIcons.some(life=>intersects(button,life))).map(e=>e.id||e.className);
                  let overlap=false;if(h&&t){const a=h.getBoundingClientRect(),b=t.getBoundingClientRect();overlap=Math.min(a.bottom,b.bottom)>Math.max(a.top,b.top)+2;}
                  return {width:innerWidth,height:innerHeight,outside,broken,overlap,controlsOverLives};
                })())""") { result = it; evaluated.countDown() }
            }
            assertTrue(evaluated.await(5,TimeUnit.SECONDS))
            val data = JSONObject(JSONTokener(result).nextValue() as String)
            data.put("slug",slug).put("textZoom",zoom); report.put(data)
            if (data.getInt("width")<=0 || data.getInt("height")<=0 || data.getJSONArray("controlsOverLives").length()>0 || data.getJSONArray("outside").length()>0 || data.getBoolean("overlap") || data.getJSONArray("broken").length()>0) failures.add(data.toString())
            shot("jogo-$slug.png")
        }
        File(context.getExternalFilesDir(null), "jogos-layout-$zoom-${if (narrow) "320" else "phone"}.json").writeText(report.toString(2))
        File(context.getExternalFilesDir(null), "jogos-layout.json").writeText(report.toString(2))
        compose.runOnUiThread { web.destroy() }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }
}
