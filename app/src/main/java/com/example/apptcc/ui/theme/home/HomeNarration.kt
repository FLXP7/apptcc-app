package com.example.apptcc.ui.home

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Locale

@Composable
internal fun rememberHomeNarration(): HomeNarration {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val narration = remember(context) { HomeNarration(context) }
    DisposableEffect(narration, owner) {
        owner.lifecycle.addObserver(narration)
        onDispose { owner.lifecycle.removeObserver(narration); narration.close() }
    }
    return narration
}

/** Narração curta do início; libera som e foco ao sair da aba ou do aplicativo. */
internal class HomeNarration(context: Context) : DefaultLifecycleObserver {
    var ready by mutableStateOf(false); private set
    var speaking by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    private val main = Handler(Looper.getMainLooper())
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var closed = false
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change < 0) main.post { stop() }
    }
    private val focusRequest = if (Build.VERSION.SDK_INT >= 26) AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(attributes).setOnAudioFocusChangeListener(focusListener).build() else null
    private lateinit var tts: TextToSpeech
    init {
        tts = TextToSpeech(context.applicationContext) { status -> main.post {
            if (!closed) {
                ready = status == TextToSpeech.SUCCESS && tts.setLanguage(Locale.forLanguageTag("pt-BR")) >= TextToSpeech.LANG_AVAILABLE
                if (ready) { tts.setAudioAttributes(attributes); tts.setSpeechRate(.9f) }
                else error = "A narração não está disponível neste aparelho."
            }
        } }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit
            override fun onDone(id: String?) { main.post { if (!closed) stop() } }
            @Deprecated("Android callback") override fun onError(id: String?) { main.post {
                if (!closed) { error = "Não foi possível reproduzir. Tente novamente."; stop() }
            } }
        })
    }
    @Suppress("DEPRECATION")
    fun toggle(text: String) {
        if (closed || !ready) return
        if (speaking) { stop(); return }
        val focus = if (Build.VERSION.SDK_INT >= 26) audio.requestAudioFocus(focusRequest!!)
            else audio.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        if (focus != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) { error = "O áudio está ocupado. Tente novamente."; return }
        error = null; speaking = true
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "home-welcome") == TextToSpeech.ERROR) {
            error = "Não foi possível reproduzir. Tente novamente."; stop()
        }
    }
    @Suppress("DEPRECATION")
    private fun stop() {
        if (closed) return
        tts.stop(); speaking = false
        if (Build.VERSION.SDK_INT >= 26) audio.abandonAudioFocusRequest(focusRequest!!) else audio.abandonAudioFocus(focusListener)
    }
    override fun onPause(owner: LifecycleOwner) { stop() }
    fun close() { if (!closed) { stop(); closed = true; ready = false; tts.shutdown() } }
}
