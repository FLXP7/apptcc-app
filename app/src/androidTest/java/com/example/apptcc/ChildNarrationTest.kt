package com.example.apptcc

import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.apptcc.ui.theme.AppTccTheme
import com.example.apptcc.ui.voice.ChildNarrator
import com.example.apptcc.ui.voice.ChildVoicePolicy
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class ChildNarrationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun speaksOfflineCancelsAndExportsVoicePreview() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val initialized = CountDownLatch(1)
        val completed = CountDownLatch(1)
        val completions = java.util.concurrent.CopyOnWriteArrayList<String>()
        lateinit var narrator: ChildNarrator
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent { AppTccTheme { AppSafeFrame {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Voz do LUDIKO", style = MaterialTheme.typography.headlineMedium)
                    Text("Teste de narração em português. Vamos descobrir juntos!")
                }
            } } }
            narrator = ChildNarrator(context, attributes, onReady = { initialized.countDown() }, onComplete = { id, failed ->
                completions.add("$id:$failed"); completed.countDown()
            })
        }
        try {
            assertTrue("Inicialização do narrador", initialized.await(20, TimeUnit.SECONDS))
            assertTrue("É necessária uma voz local em português", narrator.ready)
            compose.runOnUiThread {
                narrator.speak("Esta fala foi cancelada. ".repeat(12), "cancelled")
                narrator.stop()
                narrator.speak("Olá! Vamos descobrir juntos? Escolha uma brincadeira.", "new")
            }
            assertTrue("Narração completa com pausas", completed.await(25, TimeUnit.SECONDS))
            assertEquals(listOf("new:false"), completions.toList())

            val ready = CountDownLatch(1)
            val synthesized = CountDownLatch(1)
            var result = "pending"
            lateinit var tts: TextToSpeech
            compose.runOnUiThread {
                tts = TextToSpeech(context.applicationContext) { ready.countDown() }
            }
            try {
                assertTrue(ready.await(20, TimeUnit.SECONDS))
                val file = File(context.getExternalFilesDir(null), "ludiko-voz-infantil.wav")
                val voice = tts.voices.first { it.name == narrator.selectedVoice }
                assertEquals("pt", voice.locale.language)
                assertFalse(voice.isNetworkConnectionRequired)
                compose.runOnUiThread {
                    assertEquals(TextToSpeech.SUCCESS, tts.setVoice(voice))
                    tts.setSpeechRate(ChildVoicePolicy.RATE); tts.setPitch(ChildVoicePolicy.PITCH)
                    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(id: String?) = Unit
                        override fun onDone(id: String?) { result = "done"; synthesized.countDown() }
                        @Deprecated("Android callback") override fun onError(id: String?) { result = "error"; synthesized.countDown() }
                    })
                    assertEquals(TextToSpeech.SUCCESS, tts.synthesizeToFile(
                        "Olá! Que bom ter você aqui. Vamos descobrir juntos? Escolha uma brincadeira. Eu vou ajudar você, no seu ritmo.",
                        null, file, "preview"))
                }
                assertTrue(synthesized.await(25, TimeUnit.SECONDS))
                assertEquals("done", result)
                assertTrue(file.length() > 44)
                File(context.getExternalFilesDir(null), "voz-validacao.json").writeText(JSONObject()
                    .put("voice", voice.name).put("locale", voice.locale.toLanguageTag())
                    .put("networkRequired", voice.isNetworkConnectionRequired).put("quality", voice.quality)
                    .put("rate", ChildVoicePolicy.RATE).put("pitch", ChildVoicePolicy.PITCH)
                    .put("pauseMs", ChildVoicePolicy.SENTENCE_PAUSE_MS).put("completions", completions.toString())
                    .put("sampleBytes", file.length()).toString(2))
            } finally { compose.runOnUiThread { tts.shutdown() } }
        } finally { compose.runOnUiThread { narrator.close() } }
    }
}
