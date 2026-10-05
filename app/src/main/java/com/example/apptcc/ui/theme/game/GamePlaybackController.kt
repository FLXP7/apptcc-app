package com.example.apptcc.ui.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import org.json.JSONObject
import java.util.Locale

/** Único dono do foco de áudio e da narração enquanto um jogo está aberto. */
class GamePlaybackController(context: Context, private val onInterrupted: () -> Unit) : DefaultLifecycleObserver {
    private val main = Handler(Looper.getMainLooper())
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private val listener = AudioManager.OnAudioFocusChangeListener { change ->
        // A própria WebView pede MAY_DUCK ao iniciar uma gravação. Esse aviso
        // não deve pausar o jogo; perda completa/temporária de foco deve.
        if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) main.post { if (ownsFocus) pause() }
    }
    private val request = if (Build.VERSION.SDK_INT >= 26) AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes).setOnAudioFocusChangeListener(listener).build() else null
    var web: WebView? = null
    var paused = false
        private set
    private var disposed = false
    private var ownsFocus = false
    private var ready = false
    private var initialized = false
    private var pending: (() -> Unit)? = null
    private lateinit var tts: TextToSpeech
    init {
        tts = TextToSpeech(context.applicationContext) { status -> main.post {
            initialized = true
            if (!disposed && status == TextToSpeech.SUCCESS) {
                ready = tts.setLanguage(Locale.forLanguageTag("pt-BR")) >= TextToSpeech.LANG_AVAILABLE
                tts.setAudioAttributes(attributes)
            }
            pending?.invoke(); pending = null
        } }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit
            override fun onDone(id: String?) { complete(id, false) }
            @Deprecated("Android callback") override fun onError(id: String?) { complete(id, true) }
        })
    }
    private fun complete(id: String?, failed: Boolean) { main.post {
        if (!disposed) web?.evaluateJavascript("window.LudikoSpeech?.complete(${JSONObject.quote(id ?: "")},$failed)", null)
    } }
    @Suppress("DEPRECATION")
    fun resume(): Boolean {
        if (disposed) return false
        val focus = if (Build.VERSION.SDK_INT >= 26) audio.requestAudioFocus(request!!)
            else audio.requestAudioFocus(listener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        if (focus != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) { pause(); return false }
        ownsFocus = true
        paused = false
        web?.onResume()
        // Devolve também o foco de interação, antes ocupado pelo botão de pausa.
        web?.requestFocus()
        web?.evaluateJavascript("window.LudikoRuntime?.resume()", null)
        return true
    }
    fun pause() {
        if (disposed) return
        paused = true; pending = null; tts.stop()
        web?.evaluateJavascript("window.LudikoRuntime?.pause()", null)
        web?.onPause()
        onInterrupted()
    }
    override fun onPause(owner: LifecycleOwner) { pause() }
    fun pageReady() { if (paused) web?.evaluateJavascript("window.LudikoRuntime?.pause()", null) }
    @JavascriptInterface fun hasNativeHome() = true
    @JavascriptInterface fun speak(text: String, rate: Double, pitch: Double, id: String) { main.post {
        val play = {
            if (disposed || paused || !ready) complete(id, true)
            else {
                tts.setSpeechRate(rate.toFloat().coerceIn(.5f, 1.5f))
                tts.setPitch(pitch.toFloat().coerceIn(.5f, 1.5f))
                if (tts.speak(text.take(2000), TextToSpeech.QUEUE_FLUSH, null, id) == TextToSpeech.ERROR) complete(id, true)
            }
        }
        if (initialized || disposed || paused) play() else pending = play
    } }
    @JavascriptInterface fun stopSpeech() { main.post { pending = null; tts.stop() } }
    @JavascriptInterface fun interrupted() { main.post { pause() } }
    @JavascriptInterface fun releaseAudioFocus() { main.post { abandonFocus() } }
    @Suppress("DEPRECATION")
    private fun abandonFocus() {
        ownsFocus = false
        if (Build.VERSION.SDK_INT >= 26) audio.abandonAudioFocusRequest(request!!) else audio.abandonAudioFocus(listener)
    }
    @Suppress("DEPRECATION")
    fun close() {
        if (disposed) return
        web?.evaluateJavascript("window.LudikoRuntime?.stop()", null)
        disposed = true; pending = null; tts.stop(); tts.shutdown()
        abandonFocus()
    }
}
