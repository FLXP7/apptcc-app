package com.example.apptcc.ui.voice

import android.content.Context
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice

/** One voice policy for home and games. Never downloads or selects a network voice. */
internal class ChildNarrator(context: Context, private val attributes: AudioAttributes,
    private val onReady: (Boolean) -> Unit = {}, private val onComplete: (String, Boolean) -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private lateinit var tts: TextToSpeech
    private var closed = false
    private var initialized = false
    private var generation = 0L
    private var active: Request? = null
    private var engineId: String? = null
    private var sentence = 0
    var ready = false; private set
    var selectedVoice: String? = null; private set
    private data class Request(val id: String, val chunks: List<String>, val rate: Float)

    init {
        tts = TextToSpeech(context.applicationContext) { status -> main.post {
            if (!closed) {
                initialized = true
                if (status == TextToSpeech.SUCCESS) ready = configureVoice()
                onReady(ready)
                if (active != null) { if (ready) speakSentence() else finish(true) }
            }
        } }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) { main.post {
                if (closed || utteranceId != engineId || active == null) return@post
                engineId = null
                sentence++
                if (sentence >= active!!.chunks.size) finish(false)
                else {
                    val token = generation
                    main.postDelayed({ if (!closed && token == generation && active != null) speakSentence() }, ChildVoicePolicy.SENTENCE_PAUSE_MS)
                }
            } }
            @Deprecated("Android callback") override fun onError(utteranceId: String?) = failed(utteranceId)
            override fun onError(utteranceId: String?, errorCode: Int) = failed(utteranceId)
        })
    }

    private fun failed(id: String?) { main.post { if (!closed && id != null && id == engineId) finish(true) } }

    private fun configureVoice(): Boolean = runCatching {
        val voices = (tts.voices.orEmpty() + listOfNotNull(tts.voice)).distinctBy { it.name }
        val ordered = voices.map { voice -> voice to ChildVoicePolicy.Candidate(voice.name,
            voice.locale.language, voice.locale.country, voice.quality, voice.latency,
            voice.isNetworkConnectionRequired, !voice.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) }
        var remaining = ordered
        while (remaining.isNotEmpty()) {
            val preferred = ChildVoicePolicy.choose(remaining.map { it.second }) ?: break
            val voice: Voice = remaining.first { it.second.name == preferred.name }.first
            if (tts.setVoice(voice) == TextToSpeech.SUCCESS) {
                selectedVoice = voice.name
                tts.setAudioAttributes(attributes)
                tts.setSpeechRate(ChildVoicePolicy.RATE)
                tts.setPitch(ChildVoicePolicy.PITCH)
                return@runCatching true
            }
            remaining = remaining.filterNot { it.second.name == preferred.name }
        }
        false
    }.getOrDefault(false)

    // All callers run on the main thread; engine callbacks are marshalled here too.
    fun speak(text: String, id: String, requestedRate: Double = ChildVoicePolicy.RATE.toDouble()) {
        stop()
        if (closed) return
        val chunks = ChildVoicePolicy.chunks(text)
        if (chunks.isEmpty()) { onComplete(id, false); return }
        active = Request(id, chunks, ChildVoicePolicy.rate(requestedRate))
        sentence = 0
        if (initialized) { if (ready) speakSentence() else finish(true) }
    }

    private fun speakSentence() {
        val request = active ?: return
        val id = "ludiko-$generation-$sentence"
        engineId = id
        tts.setSpeechRate(request.rate)
        tts.setPitch(ChildVoicePolicy.PITCH)
        if (tts.speak(request.chunks[sentence], TextToSpeech.QUEUE_FLUSH, null, id) == TextToSpeech.ERROR) finish(true)
    }

    private fun finish(failed: Boolean) {
        val id = active?.id ?: return
        active = null; engineId = null
        onComplete(id, failed)
    }

    fun stop() {
        generation++; active = null; engineId = null
        if (!closed) tts.stop()
    }

    fun close() { if (!closed) { stop(); closed = true; ready = false; tts.shutdown() } }
}
