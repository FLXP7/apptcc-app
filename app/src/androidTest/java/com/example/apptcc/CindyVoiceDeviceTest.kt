package com.example.apptcc

import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import android.util.Base64
import com.example.apptcc.ai.CindyActivity
import com.example.apptcc.ai.CindyAgentState
import com.example.apptcc.ai.CindyAudioPlayer
import com.example.apptcc.ai.CindyEmotion
import com.example.apptcc.ai.CindyFeedbackDialog
import com.example.apptcc.ai.CindySpeechFetcher
import com.example.apptcc.ai.CindyTipRequest
import com.example.apptcc.ai.CindyVoicePlayer
import com.example.apptcc.ai.CindyVoiceState
import com.example.apptcc.ai.EducationalFeedbackContentDto
import com.example.apptcc.ai.EducationalFeedbackDataDto
import com.example.apptcc.ai.EducationalFeedbackRepository
import com.example.apptcc.ai.EducationalFeedbackRequest
import com.example.apptcc.ai.EducationalFeedbackViewModel
import com.example.apptcc.ai.OkHttpCindySpeechFetcher
import com.example.apptcc.ui.home.HomeScreen
import com.example.apptcc.ui.home.HomeUiState
import com.example.apptcc.ui.theme.AppTccTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class CindyVoiceDeviceTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun clearCindyTempFiles() {
        context.cacheDir.listFiles { file ->
            file.name.startsWith("cindy_voice_") && file.name.endsWith(".mp3")
        }?.forEach { it.delete() }
    }

    @Test
    fun mediaPlayerPlaysOnDeviceAndCleansTempFile() {
        val testScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        try {
            val wavBytes = buildSilentWavBytes(durationMs = 450)
            val player = CindyVoicePlayer(
                scope = testScope,
                fetcher = CindySpeechFetcher { _, _, destination, _ ->
                    destination.writeBytes(wavBytes)
                }
            )

            compose.runOnUiThread {
                player.falar(context, "Parabéns pela sua conquista!", "tok-device")
            }

            compose.waitUntil(8_000) {
                player.state.value is CindyVoiceState.Playing
            }
            compose.waitUntil(8_000) {
                player.state.value is CindyVoiceState.Idle
            }

            assertNoCindyCacheFiles()
        } finally {
            compose.runOnUiThread { testScope.cancel() }
        }
    }

    @Test
    fun composeDialogControlsPlayStopAndMuteWithRealMediaPlayer() {
        val uiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val wavBytes = buildSilentWavBytes(durationMs = 1500)
        val player = CindyVoicePlayer(
            scope = uiScope,
            fetcher = CindySpeechFetcher { _, _, destination, _ ->
                destination.writeBytes(wavBytes)
            }
        )
        val fakeRepo = object : EducationalFeedbackRepository {
            override suspend fun requestFeedback(
                bearerToken: String,
                request: EducationalFeedbackRequest
            ) = Result.success(sampleData("int-device-1"))

            override suspend fun requestTip(
                bearerToken: String,
                request: CindyTipRequest
            ) = Result.success(sampleData("int-device-2"))
        }
        val viewModel = EducationalFeedbackViewModel(
            repository = fakeRepo,
            scopeOverride = uiScope,
            customVoicePlayer = player
        )

        try {
            compose.activityRule.scenario.onActivity { activity ->
                activity.setContent {
                    AppTccTheme {
                        AppSafeFrame {
                            val uiState by viewModel.uiState.collectAsState()
                            val voiceState by viewModel.voiceState.collectAsState()
                            val voiceEnabled by viewModel.voiceEnabled.collectAsState()
                            CindyFeedbackDialog(
                                uiState = uiState,
                                onRetry = viewModel::retry,
                                onDismiss = viewModel::dismiss,
                                voiceState = voiceState,
                                voiceEnabled = voiceEnabled,
                                onAutoPlayVoice = { id, text ->
                                    viewModel.ensureAutoVoicePlayed(activity, id, text)
                                },
                                onToggleVoiceEnabled = { text ->
                                    viewModel.toggleVoiceEnabled(activity, text)
                                },
                                onPlayOrStopVoice = { text ->
                                    viewModel.togglePlayOrStopVoice(activity, text)
                                },
                                onStopVoice = viewModel::stopVoice
                            )
                        }
                    }
                }
            }

            compose.runOnUiThread {
                viewModel.requestFeedback(
                    token = "tok-device",
                    childId = "child-1",
                    activityType = "Jardim dos Números",
                    score = 10,
                    maxScore = 10
                )
            }

            compose.waitUntil(5_000) {
                compose.onAllNodesWithText("Você arrasou no teste real!").fetchSemanticsNodes().isNotEmpty()
            }

            compose.waitUntil(5_000) {
                compose.onAllNodesWithText("Parar").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Parar").assertIsDisplayed().performClick()

            compose.waitUntil(5_000) {
                compose.onAllNodesWithText("Ouvir").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Ouvir").assertIsDisplayed()

            compose.onNodeWithContentDescription("Desativar voz automática").performClick()
            compose.onNodeWithContentDescription("Ativar voz automática").assertIsDisplayed()

            compose.onNodeWithText("Continuar aventura!").performClick()
            compose.waitUntil(5_000) {
                player.state.value is CindyVoiceState.Idle
            }

            assertNoCindyCacheFiles()
        } finally {
            compose.runOnUiThread {
                player.parar()
                uiScope.cancel()
            }
        }
    }

    @Test
    fun homeWelcomeControlsPlayAndStopWithRealMediaPlayer() {
        val uiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val wavBytes = buildSilentWavBytes(durationMs = 1500)
        var capturedWelcomeText = ""
        val player = CindyVoicePlayer(
            scope = uiScope,
            fetcher = CindySpeechFetcher { text, _, destination, _ ->
                capturedWelcomeText = text
                destination.writeBytes(wavBytes)
            }
        )
        val emptyRepo = object : EducationalFeedbackRepository {
            override suspend fun requestFeedback(
                bearerToken: String,
                request: EducationalFeedbackRequest
            ) = Result.success(sampleData("unused-1"))

            override suspend fun requestTip(
                bearerToken: String,
                request: CindyTipRequest
            ) = Result.success(sampleData("unused-2"))
        }
        val viewModel = EducationalFeedbackViewModel(
            repository = emptyRepo,
            scopeOverride = uiScope,
            customVoicePlayer = player
        )
        val homeState = HomeUiState(
            childName = "Bia",
            score = 120,
            categories = emptyList(),
            sections = emptyList(),
            childId = "child-welcome-test"
        )

        try {
            compose.activityRule.scenario.onActivity { activity ->
                activity.setContent {
                    AppTccTheme {
                        AppSafeFrame {
                            val welcomeVoiceState by viewModel.voiceState.collectAsState()
                            HomeScreen(
                                uiState = homeState,
                                onConfigClick = {},
                                welcomeVoiceState = welcomeVoiceState,
                                onToggleWelcomeVoice = { text ->
                                    viewModel.toggleWelcomeVoice(activity, text, token = "tok-device")
                                },
                                onStopWelcomeVoice = viewModel::stopVoice
                            )
                        }
                    }
                }
            }

            compose.onNodeWithText("Mais uma\ndescoberta!").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Ouvir").performScrollTo().performClick()

            compose.waitUntil(5_000) {
                compose.onAllNodesWithText("Parar").fetchSemanticsNodes().isNotEmpty()
            }
            assertEquals(
                "Olá, Bia! Vamos aprender? Escolha uma brincadeira e descubra algo novo no seu ritmo.",
                capturedWelcomeText
            )

            compose.onNodeWithText("Parar").performScrollTo().performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText("Ouvir").fetchSemanticsNodes().isNotEmpty()
            }

            compose.onNodeWithText("Ouvir").performScrollTo().performClick()
            compose.waitUntil(5_000) {
                player.state.value is CindyVoiceState.Playing
            }

            compose.onNodeWithText("Jogos", useUnmergedTree = true).performClick()
            compose.waitUntil(5_000) {
                player.state.value is CindyVoiceState.Idle
            }
            assertNoCindyCacheFiles()
        } finally {
            compose.runOnUiThread {
                player.parar()
                uiScope.cancel()
            }
        }
    }

    @Test
    fun base64AudioPlaysSynchronizedSpeakingStateAndReplaysWithoutBackendCall() {
        val uiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val encodedWav = Base64.encodeToString(
            buildSilentWavBytes(durationMs = 600),
            Base64.NO_WRAP
        )
        val audioPlayer = CindyAudioPlayer(scope = uiScope)
        var backendCalls = 0
        val fakeRepo = object : EducationalFeedbackRepository {
            override suspend fun requestFeedback(
                bearerToken: String,
                request: EducationalFeedbackRequest
            ): Result<EducationalFeedbackDataDto> {
                backendCalls++
                val base = sampleData("int-base64-$backendCalls")
                return Result.success(
                    base.copy(
                        audioBase64 = encodedWav,
                        feedback = base.feedback.copy(audioBase64 = encodedWav)
                    )
                )
            }

            override suspend fun requestTip(
                bearerToken: String,
                request: CindyTipRequest
            ) = Result.success(sampleData("unused-tip"))
        }
        val viewModel = EducationalFeedbackViewModel(
            repository = fakeRepo,
            scopeOverride = uiScope,
            customVoicePlayer = null,
            customAudioPlayer = audioPlayer
        )

        try {
            compose.activityRule.scenario.onActivity { activity ->
                activity.setContent {
                    AppTccTheme {
                        AppSafeFrame {
                            val uiState by viewModel.uiState.collectAsState()
                            val animationState by viewModel.animationState.collectAsState()
                            val agentState by viewModel.agentState.collectAsState()
                            val voiceState by viewModel.voiceState.collectAsState()
                            val isPlaying by viewModel.isAudioPlaying.collectAsState()
                            val voiceEnabled by viewModel.voiceEnabled.collectAsState()
                            CindyFeedbackDialog(
                                uiState = uiState,
                                onRetry = viewModel::retry,
                                onDismiss = viewModel::dismiss,
                                animationState = animationState,
                                agentState = agentState,
                                voiceState = voiceState,
                                isBase64Playing = isPlaying,
                                voiceEnabled = voiceEnabled,
                                onAutoPlayVoice = { id, text ->
                                    viewModel.ensureAutoVoicePlayed(activity, id, text)
                                },
                                onReplayVoice = {
                                    viewModel.replayAudio(activity)
                                },
                                onToggleVoiceEnabled = { text ->
                                    viewModel.toggleVoiceEnabled(activity, text)
                                },
                                onPlayOrStopVoice = { text ->
                                    viewModel.togglePlayOrStopVoice(activity, text)
                                },
                                onStopVoice = viewModel::stopVoice
                            )
                        }
                    }
                }
            }

            compose.runOnUiThread {
                viewModel.requestFeedback(
                    token = "tok-device",
                    childId = "64f1a2b3c4d5e6f7a8b9c0d1",
                    activityType = "Jardim dos Números",
                    score = 10,
                    maxScore = 10
                )
            }

            compose.waitUntil(6_000) {
                viewModel.agentState.value == CindyAgentState.Speaking &&
                    viewModel.animationState.value.activity == CindyActivity.SPEAKING &&
                    viewModel.animationState.value.emotion == CindyEmotion.PROUD &&
                    compose.onAllNodesWithText("Cindy Falando...").fetchSemanticsNodes().isNotEmpty()
            }
            compose.waitUntil(6_000) {
                viewModel.agentState.value == CindyAgentState.Idle &&
                    viewModel.animationState.value.activity == CindyActivity.IDLE &&
                    compose.onAllNodesWithText("Cindy Falando...").fetchSemanticsNodes().isEmpty() &&
                    compose.onAllNodesWithText("Ouvir novamente").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Ouvir novamente").assertIsDisplayed().performClick()

            compose.waitUntil(6_000) {
                viewModel.agentState.value == CindyAgentState.Speaking
            }
            compose.waitUntil(6_000) {
                viewModel.agentState.value == CindyAgentState.Idle
            }
            assertEquals(1, backendCalls)

            compose.onNodeWithText("Continuar aventura!").performClick()
            assertNoCindyCacheFiles()
        } finally {
            compose.runOnUiThread {
                audioPlayer.release()
                uiScope.cancel()
            }
        }
    }

    @Test
    fun localDiskHashCacheReusesMp3FileOnSamsungWithoutRedecoding() {
        val uiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val audioPlayer = CindyAudioPlayer(scope = uiScope)
        val testHash = "11223344556677889900aabbccddeeff"
        val cachedFile = File(context.cacheDir, "cindy_${testHash}.mp3")
        cachedFile.delete()
        val encodedWav = Base64.encodeToString(
            buildSilentWavBytes(durationMs = 450),
            Base64.NO_WRAP
        )

        try {
            compose.runOnUiThread {
                audioPlayer.playBase64(
                    context = context,
                    audioBase64 = encodedWav,
                    audioHash = testHash,
                    fromAudioCache = false
                )
            }
            compose.waitUntil(6_000) { audioPlayer.isPlaying.value }
            compose.waitUntil(6_000) { !audioPlayer.isPlaying.value }
            assertTrue(cachedFile.exists())
            assertTrue(cachedFile.length() > 0L)
            assertTrue(audioPlayer.getLocalCachedHashes(context.cacheDir).contains(testHash))

            compose.runOnUiThread {
                audioPlayer.playCindyAudio(
                    context = context,
                    audioHash = testHash,
                    audioBase64 = null,
                    fromAudioCache = true
                )
            }
            compose.waitUntil(6_000) { audioPlayer.isPlaying.value }
            compose.waitUntil(6_000) { !audioPlayer.isPlaying.value }
            assertTrue(cachedFile.exists())
        } finally {
            compose.runOnUiThread {
                audioPlayer.release()
                uiScope.cancel()
            }
            cachedFile.delete()
        }
    }

    private fun assertNoCindyCacheFiles() {
        val remaining = context.cacheDir.listFiles { file ->
            file.name.startsWith("cindy_voice_") && file.name.endsWith(".mp3")
        }.orEmpty()
        assertTrue(remaining.isEmpty())
    }

    @Test
    fun renderTtsEndpointRespondsOverHttpsFromSamsung() {
        val tempFile = File.createTempFile("render_tts_probe_", ".mp3", context.cacheDir)
        try {
            val fetcher = OkHttpCindySpeechFetcher(
                tokenRefresher = { null }
            )
            var thrown: Throwable? = null
            runBlocking {
                try {
                    fetcher.fetchToFile(
                        text = "Olá",
                        bearerToken = "invalid-token",
                        destination = tempFile,
                        onCallCreated = {}
                    )
                } catch (error: Throwable) {
                    thrown = error
                }
            }
            assertTrue(thrown is IllegalStateException)
            assertEquals("Sua sessão expirou. Entre novamente para ouvir a Cindy.", thrown?.message)
        } finally {
            tempFile.delete()
        }

        val liveToken = InstrumentationRegistry.getArguments().getString("liveTtsToken")
        if (!liveToken.isNullOrBlank()) {
            val liveScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
            val player = CindyVoicePlayer(scope = liveScope)
            try {
                compose.runOnUiThread {
                    player.falar(context, "Oi! Teste real no Samsung!", liveToken)
                }
                compose.waitUntil(25_000) {
                    player.state.value is CindyVoiceState.Playing ||
                        player.state.value is CindyVoiceState.Error
                }
                assertTrue(player.state.value is CindyVoiceState.Playing)
                compose.waitUntil(20_000) {
                    player.state.value is CindyVoiceState.Idle
                }
                assertNoCindyCacheFiles()
            } finally {
                compose.runOnUiThread {
                    player.parar()
                    liveScope.cancel()
                }
            }
        }
    }

    private fun sampleData(id: String) = EducationalFeedbackDataDto(
        interactionId = id,
        childId = "child-1",
        feedback = EducationalFeedbackContentDto(
            cindyMessage = "Você arrasou no teste real!",
            encouragementBadge = "Estrela do Samsung",
            nextStepTip = "Continue explorando os números!",
            emotionState = "PROUD",
            starsEarned = 3
        ),
        generatedAt = "2026-11-14T22:30:00.000Z"
    )

    private fun buildSilentWavBytes(
        sampleRate: Int = 22050,
        durationMs: Int = 450
    ): ByteArray {
        val numSamples = (sampleRate * durationMs) / 1000
        val dataSize = numSamples * 2
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16)
        buffer.putShort(1)
        buffer.putShort(1)
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * 2)
        buffer.putShort(2)
        buffer.putShort(16)
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(dataSize)
        return buffer.array()
    }
}
