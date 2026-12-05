package com.example.apptcc.ui.game

import com.example.apptcc.ui.theme.RoundedActionButton

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.apptcc.ai.CindyFeedbackHost
import com.example.apptcc.avatar.GameRewardManager
import com.example.apptcc.avatar.PostMatchAchievementOverlay
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.GameColors
import com.example.apptcc.ui.theme.LudikoSurface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import java.util.UUID

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameWebViewScreen(
    gameSlug: String,
    onBack: () -> Unit,
    onGameFinished: (name: String, total: Int) -> Unit,
    onNavigateToAvatarWithHighlight: (achievementId: String?, previewItemId: String?) -> Unit = { _, _ -> },
    rewardManager: GameRewardManager = GameRewardManager.shared
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        rewardManager.initializeSeedFromContext(context)
    }
    val rewardState by rewardManager.rewardState.collectAsStateWithLifecycle()
    var rewardEvaluatedForMatch by remember { mutableStateOf(false) }
    var navigatingToAvatar by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var child by remember { mutableStateOf(GameApi.child) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }
    var synchronized by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var submitted by remember { mutableStateOf<JSONObject?>(null) }
    var saving by remember { mutableStateOf(false) }
    var savedScore by remember { mutableStateOf<Int?>(null) }
    var remainingSeconds by remember { mutableStateOf<Int?>(null) }
    var pageFailed by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    val playback = remember { GamePlaybackController(context) { paused = true } }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val view = LocalView.current
    val partidaId = remember { UUID.randomUUID().toString().replace("-", "").take(24) }
    val latestBack by rememberUpdatedState(onBack)
    val latestFinish by rememberUpdatedState(onGameFinished)
    val latestPaused by rememberUpdatedState(paused)
    val game = GameApi.availableGames[gameSlug]

    fun syncPending() {
        val active = child ?: return
        scope.launch {
            saving = true; error = null
            try {
                check(submitted == null || submitted!!.getString("crianca_id") == active.id) {
                    "Selecione a criança que jogou esta partida."
                }
                submitted?.let { GameApi.queue(context, it) }
                val score = GameApi.sync(context, active)
                child = active.copy(score = score)
                if (submitted == null) remainingSeconds = GameApi.gameAccess(active.id, gameSlug)
                synchronized = true
                if (submitted != null) savedScore = score
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.message ?: "Sem conexão. Sua partida ficará guardada para reenviar." }
            finally { saving = false }
        }
    }

    fun leave() {
        if (leaving) return
        if (submitted != null) {
            savedScore?.let { latestFinish(child!!.name, it) } ?: latestBack()
        } else if (webView != null && !loading && error == null) {
            leaving = true
            webView?.evaluateJavascript("(function(){if(!window.LudikoGame)return false;var l=typeof vidas==='number'?vidas:(window.__ludikoGame&&typeof window.__ludikoGame.lives==='number'?window.__ludikoGame.lives:document.querySelectorAll('.coracao:not(.perdida),.heart-icon:not(.lost),.heart:not(.lost)').length);window.LudikoGame.finish(false,l);return true;})()") { result ->
                if (result != "true") latestBack()
            }
        } else latestBack()
    }
    BackHandler { leave() }
    LaunchedEffect(synchronized, loading, submitted) {
        if (synchronized && !loading && submitted == null && remainingSeconds != null) {
            while ((remainingSeconds ?: 0) > 0) {
                delay(1000)
                if (!latestPaused) remainingSeconds = (remainingSeconds ?: 0) - 1
            }
            leave()
        }
    }
    LaunchedEffect(child?.id) { if (child != null) syncPending() }
    DisposableEffect(lifecycle, view) {
        lifecycle.addObserver(playback)
        val focus = android.view.ViewTreeObserver.OnWindowFocusChangeListener { focused -> if (!focused) playback.pause() }
        view.viewTreeObserver.addOnWindowFocusChangeListener(focus)
        onDispose { lifecycle.removeObserver(playback); view.viewTreeObserver.removeOnWindowFocusChangeListener(focus) }
    }
    DisposableEffect(Unit) {
        onDispose {
            playback.close()
            webView?.apply {
                removeJavascriptInterface("AndroidBridge")
                stopLoading(); onPause(); destroy()
            }
        }
    }

    if (game == null || (child != null && game.year != child!!.schoolYear)) {
        Column(Modifier.padding(24.dp)) {
            Text("Esse jogo ainda não está disponível.")
            GameHomeButton(onClick = onBack)
        }
        return
    }
    if (child == null) {
        GameAccountScreen(onReady = { child = it; GameApi.child = it }, onBack = onBack,
            requiredChildId = submitted?.optString("crianca_id"))
        return
    }
    Scaffold(containerColor = GameColors.LilacSurface, topBar = {
        TopAppBar(title = {
            Column {
                Text(game.title, fontFamily = Baloo2FontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                Text("Jogando com ${child!!.name}", fontFamily = Baloo2FontFamily, fontSize = 13.sp, color = GameColors.Muted)
            }
        }, colors = TopAppBarDefaults.topAppBarColors(containerColor = LudikoSurface, titleContentColor = GameColors.Ink), navigationIcon = {
            GameHomeButton(onClick = { leave() }, enabled = !leaving)
        }, actions = {
            if (synchronized && !loading && submitted == null && !paused) IconButton(onClick = { playback.pause(); paused = true },
                modifier = Modifier.size(48.dp)) { Icon(Icons.Rounded.Pause, "Pausar atividade", tint = GameColors.Ink) }
        })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (saving) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (error != null) {
                Column(Modifier.padding(20.dp)) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    Button(onClick = {
                        if (pageFailed && webView != null) { error = null; pageFailed = false; loading = true; webView?.reload() }
                        else syncPending()
                    }, enabled = !saving) { Text("Tentar novamente") }
                    if (GameApi.token == null) RoundedActionButton(onClick = { child = null }) { Text("Entrar novamente") }
                }
            }
            if (submitted != null) {
                val result = submitted!!
                val completed = result.getBoolean("concluido")
                val correct = result.getInt("acertos")
                val errors = result.getInt("erros")
                val durationSecs = result.optInt("tempo_segundos", 0)
                val activeAlunoId = result.optString("crianca_id").trim().ifEmpty { child?.id.orEmpty() }

                LaunchedEffect(partidaId, completed) {
                    if (completed && !rewardEvaluatedForMatch) {
                        rewardEvaluatedForMatch = true
                        rewardManager.bindSession(activeAlunoId, GameApi.token)
                        GameRewardManager.buildReportFromWebGame(
                            gameSlug = game.slug,
                            completed = true,
                            correctAnswers = correct,
                            mistakes = errors,
                            durationSeconds = durationSecs
                        )?.let(rewardManager::submitMatchAndEvaluate)
                    }
                }

                Box(Modifier.fillMaxSize()) {
                    GameResultPanel(completed, correct, errors, savedScore, onBack = { leave() })
                    PostMatchAchievementOverlay(
                        rewardState = rewardState,
                        onContinuePlayingClick = rewardManager::dismissRewardOverlay,
                        onNavigateToAvatarWithHighlight = { achievementId, previewItemId ->
                            navigatingToAvatar = true
                            rewardManager.dismissRewardOverlay()
                            onNavigateToAvatarWithHighlight(achievementId, previewItemId)
                        }
                    )
                }

                CindyFeedbackHost(
                    requestKey = partidaId,
                    token = GameApi.token,
                    childId = activeAlunoId,
                    activityType = game.title,
                    score = correct,
                    maxScore = maxOf(1, correct + errors),
                    errorsCount = errors,
                    timeSpentSeconds = durationSecs,
                    showDialog = !rewardState.isVisible &&
                        (!completed || rewardEvaluatedForMatch) &&
                        !navigatingToAvatar
                )
            } else if (synchronized) {
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                Box(Modifier.fillMaxWidth().weight(1f)) {
                AndroidView(modifier = Modifier.fillMaxSize(), factory = { viewContext ->
                    WebView(viewContext).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.allowFileAccess = true
                        settings.allowContentAccess = false
                        settings.mediaPlaybackRequiresUserGesture = true
                        settings.textZoom = (resources.configuration.fontScale * 100).toInt()
                        val main = Handler(Looper.getMainLooper())
                        addJavascriptInterface(object {
                            @JavascriptInterface fun hasNativeHome() = true
                            @JavascriptInterface fun speak(text: String, rate: Double, pitch: Double, id: String) = playback.speak(text, rate, pitch, id)
                            @JavascriptInterface fun stopSpeech() = playback.stopSpeech()
                            @JavascriptInterface fun releaseAudioFocus() = playback.releaseAudioFocus()
                            @JavascriptInterface fun interrupted() = playback.interrupted()
                            @JavascriptInterface fun finish(json: String) {
                                main.post {
                                    if (submitted == null && json.length < 2048) {
                                        try {
                                            val result = JSONObject(json)
                                            result.put("partida_id", partidaId).put("crianca_id", child!!.id).put("slug_jogo", game.slug)
                                            GameApi.queue(context, result)
                                            submitted = result
                                            playback.close()
                                            if (leaving) latestBack() else syncPending()
                                        } catch (_: Exception) { leaving = false; error = "Não foi possível guardar o resultado do jogo." }
                                    }
                                }
                            }
                            @JavascriptInterface fun goHome() { main.post { leave() } }
                        }, "AndroidBridge")
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
                            override fun onPageFinished(view: WebView?, url: String?) { loading = false; playback.pageReady() }
                            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, failure: WebResourceError?) {
                                if (request?.isForMainFrame == true) { loading = false; pageFailed = true; error = "Não foi possível abrir o jogo." }
                            }
                        }
                        webChromeClient = WebChromeClient()
                        playback.web = this
                        if (!playback.resume()) paused = true
                        loadUrl("file:///android_asset/jogos/${game.path}")
                        webView = this
                    }
                })
                if (paused) GamePausePanel(onResume = { if (playback.resume()) paused = false }, onBack = { leave() })
                }
            }
        }
    }
}

@Composable
fun GameHomeButton(onClick: () -> Unit, enabled: Boolean = true) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(48.dp)) {
        Icon(Icons.Outlined.Home, contentDescription = "Voltar aos jogos", modifier = Modifier.size(30.dp))
    }
}
