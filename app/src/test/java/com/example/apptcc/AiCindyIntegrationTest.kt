package com.example.apptcc

import com.example.apptcc.ai.ActivityDataDto
import com.example.apptcc.ai.AiFeedbackApiService
import com.example.apptcc.ai.AiFeedbackNetworkModule
import com.example.apptcc.ai.CachedAudioRecoveryResponse
import com.example.apptcc.ai.CategoryProgressSnapshotDto
import com.example.apptcc.ai.CindyActivity
import com.example.apptcc.ai.CindyAgentState
import com.example.apptcc.ai.CindyAnimationState
import com.example.apptcc.ai.CindyAudioPlayer
import com.example.apptcc.ai.CindyAudioRecoveryFetcher
import com.example.apptcc.ai.CindyEmotion
import com.example.apptcc.ai.CindySpeechFetcher
import com.example.apptcc.ai.CindyTipRequest
import com.example.apptcc.ai.CindyUiState
import com.example.apptcc.ai.CindyVoicePlayer
import com.example.apptcc.ai.CindyVoiceState
import com.example.apptcc.ai.DailyProgressSnapshotDto
import com.example.apptcc.ai.DefaultEducationalFeedbackRepository
import com.example.apptcc.ai.DefaultParentInsightsRepository
import com.example.apptcc.ai.EducationalFeedbackContentDto
import com.example.apptcc.ai.EducationalFeedbackDataDto
import com.example.apptcc.ai.EducationalFeedbackRepository
import com.example.apptcc.ai.EducationalFeedbackRequest
import com.example.apptcc.ai.EducationalFeedbackResponse
import com.example.apptcc.ai.EducationalFeedbackViewModel
import com.example.apptcc.ai.EducationalViewModel
import com.example.apptcc.ai.OkHttpCindySpeechFetcher
import com.example.apptcc.ai.ParentInsightsDataDto
import com.example.apptcc.ai.ParentInsightsDto
import com.example.apptcc.ai.ParentInsightsRepository
import com.example.apptcc.ai.ParentInsightsRequest
import com.example.apptcc.ai.ParentInsightsResponse
import com.example.apptcc.ai.ParentInsightsUiState
import com.example.apptcc.ai.ParentInsightsViewModel
import com.example.apptcc.ai.RecommendedActivityDto
import com.example.apptcc.ai.SkillBreakdownDto
import com.example.apptcc.ai.VoiceMediaHandle
import com.example.apptcc.ai.VoiceMediaHandleFactory
import com.example.apptcc.ai.WeeklyPanelSnapshot
import com.example.apptcc.ai.buildParentInsightsRequest
import com.example.apptcc.ui.game.GameApi
import com.example.apptcc.ui.game.GameChild
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.File
import java.io.IOException
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.nio.file.Files

class AiCindyIntegrationTest {

    private class FakeAiApiService(
        private val feedbackResponder: suspend (String, EducationalFeedbackRequest) -> Response<EducationalFeedbackResponse> = { _, _ ->
            error("unexpected feedback call")
        },
        private val tipResponder: suspend (String, CindyTipRequest) -> Response<EducationalFeedbackResponse> = { _, _ ->
            error("unexpected tip call")
        },
        private val insightsResponder: suspend (String, ParentInsightsRequest) -> Response<ParentInsightsResponse> = { _, _ ->
            error("unexpected insights call")
        }
    ) : AiFeedbackApiService {
        override suspend fun fetchEducationalFeedback(
            authorization: String,
            request: EducationalFeedbackRequest
        ): Response<EducationalFeedbackResponse> = feedbackResponder(authorization, request)

        override suspend fun fetchCindyTip(
            authorization: String,
            request: CindyTipRequest
        ): Response<EducationalFeedbackResponse> = tipResponder(authorization, request)

        override suspend fun fetchParentInsights(
            authorization: String,
            request: ParentInsightsRequest
        ): Response<ParentInsightsResponse> = insightsResponder(authorization, request)

        override suspend fun fetchCachedAudioByHash(
            authorization: String,
            audioHash: String
        ): Response<CachedAudioRecoveryResponse> = error("unexpected audio recovery call")
    }

    private fun sampleFeedbackData(emotion: String = "PROUD") = EducationalFeedbackDataDto(
        interactionId = "int-1",
        childId = "child-1",
        feedback = EducationalFeedbackContentDto(
            cindyMessage = "Parabéns! Você mandou super bem.",
            encouragementBadge = "Explorador da Leitura",
            nextStepTip = "Tente mais uma rodada!",
            emotionState = emotion,
            starsEarned = 3
        ),
        generatedAt = "2026-11-14T18:00:00.000Z"
    )

    private fun sampleInsightsData(childId: String = "child-1") = ParentInsightsDataDto(
        interactionId = "parent-int-1",
        childId = childId,
        insights = ParentInsightsDto(
            overallSummary = "Ótimo ritmo semanal com foco em leitura e atenção.",
            engagementScore = 88,
            strengths = listOf("Constância nas atividades de Português"),
            areasForImprovement = listOf("Reforçar desafios de subtração"),
            recommendedActivities = listOf(
                RecommendedActivityDto(
                    title = "Caça-Números",
                    targetSkill = "Matemática",
                    description = "Sessões curtas de 10 minutos."
                )
            ),
            skillBreakdown = listOf(
                SkillBreakdownDto(
                    skillName = "Leitura",
                    masteryLevel = 92,
                    trend = "improving"
                )
            )
        ),
        generatedAt = "2026-11-14T18:10:00.000Z"
    )

    private fun sampleSnapshot() = WeeklyPanelSnapshot(
        periodStart = "2026-11-08",
        periodEnd = "2026-11-14",
        currentWeek = true,
        totalMatches = 5,
        completedActivities = 4,
        activeDays = 3,
        totalPlaySeconds = 900L,
        correctAnswers = 27,
        errorsCount = 3,
        accuracyPercent = 90,
        weeklyPoints = 150,
        favoriteActivity = "Soletrando",
        previousWeekMatches = 2,
        previousWeekAccuracyPercent = 82,
        categories = listOf(
            CategoryProgressSnapshotDto("Português", 17, 1, 94)
        ),
        days = listOf(
            DailyProgressSnapshotDto("2026-11-14", 300L, 12)
        )
    )

    private fun errorJsonResponse(statusCode: Int, jsonBody: String): ResponseBodyContainer {
        return ResponseBodyContainer(statusCode, jsonBody.toResponseBody("application/json".toMediaType()))
    }

    private data class ResponseBodyContainer(
        val code: Int,
        val body: okhttp3.ResponseBody
    )

    @Test
    fun viewModelsProvidePublicZeroArgConstructors() {
        val feedbackVm = EducationalFeedbackViewModel::class.java.getConstructor().newInstance()
        val insightsVm = ParentInsightsViewModel::class.java.getConstructor().newInstance()
        assertNotNull(feedbackVm)
        assertNotNull(insightsVm)
    }

    @Test
    fun buildParentInsightsRequestCreatesNonEmptySerializablePayload() {
        val request = buildParentInsightsRequest(
            childId = "507f1f77bcf86cd799439011",
            childName = "Bia",
            schoolYear = "2_ano",
            weeksAgo = -3,
            snapshot = sampleSnapshot()
        )
        assertEquals("507f1f77bcf86cd799439011", request.childId)
        assertEquals(1, request.progressHistory.size)
        val entry = request.progressHistory.first()
        assertEquals(0, entry.weeksAgo)
        assertEquals("Bia", entry.childName)
        assertEquals(90, entry.accuracyPercent)
        assertEquals("Soletrando", entry.favoriteActivity)
        assertEquals(1, entry.categoryBreakdown.size)
        assertEquals(1, entry.dailyActivity.size)

        val encoded = AiFeedbackNetworkModule.json.encodeToString(request)
        assertTrue(encoded.contains("\"childId\":\"507f1f77bcf86cd799439011\""))
        assertTrue(encoded.contains("\"progressHistory\":["))
    }

    @Test
    fun parentRepositoryNormalizesBearerRefreshes401AndParsesErrorBody() = runBlocking {
        var authHeaders = mutableListOf<String>()
        var attempts = 0
        val api = FakeAiApiService(
            insightsResponder = { header, request ->
                authHeaders.add(header)
                attempts++
                if (attempts == 1) {
                    val err = errorJsonResponse(401, """{"success":false,"error":{"code":"UNAUTHORIZED","message":"Token expirado"}}""")
                    Response.error(err.code, err.body)
                } else {
                    Response.success(201, ParentInsightsResponse(true, sampleInsightsData(request.childId)))
                }
            }
        )
        val repository = DefaultParentInsightsRepository(
            apiService = api,
            ioDispatcher = Dispatchers.Unconfined,
            tokenRefresher = { failed ->
                assertEquals("token-antigo", failed)
                "token-novo"
            }
        )
        val request = buildParentInsightsRequest("child-1", "Lucas", "1_ano", 0, sampleSnapshot())

        val result = repository.requestInsights("Bearer token-antigo", request)
        assertTrue(result.isSuccess)
        assertEquals(listOf("Bearer token-antigo", "Bearer token-novo"), authHeaders)
        assertEquals(88, result.getOrThrow().insights.engagementScore)

        val failingApi = FakeAiApiService(
            insightsResponder = { _, _ ->
                val err = errorJsonResponse(400, """{"success":false,"error":{"code":"VALIDATION","message":"Histórico inválido para análise"}}""")
                Response.error(err.code, err.body)
            }
        )
        val errorResult = DefaultParentInsightsRepository(
            apiService = failingApi,
            ioDispatcher = Dispatchers.Unconfined,
            tokenRefresher = { null }
        ).requestInsights("token-ok", request)
        assertTrue(errorResult.isFailure)
        assertEquals("Histórico inválido para análise", errorResult.exceptionOrNull()?.message)
    }

    @Test
    fun feedbackRepositoryHandlesTimeoutNetworkAndServerMessages() = runBlocking {
        val request = EducationalFeedbackRequest(
            childId = "child-1",
            activityData = ActivityDataDto("Português", 5, 5, 0, 30)
        )

        val timeoutRepo = DefaultEducationalFeedbackRepository(
            apiService = FakeAiApiService(
                feedbackResponder = { _, _ -> throw SocketTimeoutException("timeout") }
            ),
            ioDispatcher = Dispatchers.Unconfined,
            tokenRefresher = { null }
        )
        val timeoutResult = timeoutRepo.requestFeedback("tok", request)
        assertTrue(timeoutResult.isFailure)
        assertTrue(timeoutResult.exceptionOrNull() is IOException)
        assertTrue(timeoutResult.exceptionOrNull()?.message.orEmpty().contains("Cindy estava acordando"))

        val serverErrorRepo = DefaultEducationalFeedbackRepository(
            apiService = FakeAiApiService(
                tipResponder = { _, _ ->
                    val err = errorJsonResponse(503, """{"success":false,"error":{"code":"AI_BUSY","message":"Modelo ocupado agora"}}""")
                    Response.error(err.code, err.body)
                }
            ),
            ioDispatcher = Dispatchers.Unconfined,
            tokenRefresher = { null }
        )
        val tipResult = serverErrorRepo.requestTip(
            "tok",
            CindyTipRequest("child-1", "Ana", "2_ano", 20)
        )
        assertTrue(tipResult.isFailure)
        assertEquals("Modelo ocupado agora", tipResult.exceptionOrNull()?.message)
    }

    @Test
    fun parentInsightsViewModelTransitionsAndPreventsStaleChildLeak() = runBlocking {
        val testScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        try {
            val deferred = CompletableDeferred<Result<ParentInsightsDataDto>>()
            var callCount = 0
            val repo = object : ParentInsightsRepository {
                override suspend fun requestInsights(
                    bearerToken: String,
                    request: ParentInsightsRequest
                ): Result<ParentInsightsDataDto> {
                    callCount++
                    return if (callCount == 1) {
                        Result.failure(IllegalStateException("Falha temporária"))
                    } else if (callCount == 2) {
                        Result.success(sampleInsightsData(request.childId))
                    } else {
                        deferred.await()
                    }
                }
            }
            val vm = ParentInsightsViewModel(repo, testScope)
            val request = buildParentInsightsRequest("child-1", "Bia", "3_ano", 0, sampleSnapshot())

            vm.syncContext(unlocked = true, childId = "child-1", weeksAgo = 0)
            assertEquals(ParentInsightsUiState.Idle, vm.uiState.value)

            vm.requestInsights("   ", request, 0)
            val blankTokenState = vm.uiState.value as ParentInsightsUiState.Error
            assertFalse(blankTokenState.isRetryable)

            vm.requestInsights("valid-token", request, 0)
            val errState = vm.uiState.value as ParentInsightsUiState.Error
            assertEquals("Falha temporária", errState.message)
            assertTrue(errState.isRetryable)

            vm.retry()
            val successState = vm.uiState.value as ParentInsightsUiState.Success
            assertEquals("child-1", successState.childId)
            assertEquals(88, successState.data.insights.engagementScore)

            vm.syncContext(unlocked = true, childId = "child-1", weeksAgo = 1)
            assertEquals(ParentInsightsUiState.Idle, vm.uiState.value)

            val weekOneReq = buildParentInsightsRequest("child-1", "Bia", "3_ano", 1, sampleSnapshot())
            vm.requestInsights("valid-token", weekOneReq, 1)
            assertEquals(ParentInsightsUiState.Loading, vm.uiState.value)

            vm.syncContext(unlocked = true, childId = "child-2", weeksAgo = 0)
            assertEquals(ParentInsightsUiState.Idle, vm.uiState.value)

            deferred.complete(Result.success(sampleInsightsData("child-1")))
            assertEquals(ParentInsightsUiState.Idle, vm.uiState.value)

            vm.syncContext(unlocked = false, childId = null, weeksAgo = 0)
            assertEquals(ParentInsightsUiState.Idle, vm.uiState.value)
        } finally {
            testScope.cancel()
        }
    }

    @Test
    fun educationalFeedbackViewModelTransitionsAndRetry() = runBlocking {
        val testScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        try {
            var calls = 0
            val repo = object : EducationalFeedbackRepository {
                override suspend fun requestFeedback(
                    bearerToken: String,
                    request: EducationalFeedbackRequest
                ): Result<EducationalFeedbackDataDto> {
                    calls++
                    return if (calls == 1) {
                        Result.failure(IOException("Sem conexão"))
                    } else {
                        Result.success(sampleFeedbackData("CELEBRATING"))
                    }
                }

                override suspend fun requestTip(
                    bearerToken: String,
                    request: CindyTipRequest
                ): Result<EducationalFeedbackDataDto> =
                    Result.success(sampleFeedbackData("HAPPY"))
            }
            val vm = EducationalFeedbackViewModel(repo, testScope)
            assertEquals(CindyUiState.Idle, vm.uiState.value)

            vm.requestFeedback("tok", "child-1", "Contos", 4, 5, 1, 45)
            val err = vm.uiState.value as CindyUiState.Error
            assertEquals("Sem conexão", err.message)

            vm.retry()
            val speaking = vm.uiState.value as CindyUiState.Speaking
            assertEquals(CindyEmotion.CELEBRATING, speaking.emotion)

            vm.requestTip("tok", "child-1", "Bia", "2_ano", 40)
            val tipSpeaking = vm.uiState.value as CindyUiState.Speaking
            assertEquals(CindyEmotion.HAPPY, tipSpeaking.emotion)

            vm.dismiss()
            assertEquals(CindyUiState.Idle, vm.uiState.value)
        } finally {
            testScope.cancel()
        }
    }

    @Test
    fun cindyVoicePlayerStreamsTempFilePlaysReleasesAndCleansUp() = runBlocking {
        val tempDir = Files.createTempDirectory("cindy_voice_test").toFile()
        val testScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        try {
            var completedCallback: (() -> Unit)? = null
            var releasedCount = 0
            var playedFile: File? = null

            val handleFactory = VoiceMediaHandleFactory {
                object : VoiceMediaHandle {
                    override fun prepareAndPlay(
                        file: File,
                        onReady: () -> Unit,
                        onCompleted: () -> Unit,
                        onError: () -> Unit
                    ) {
                        playedFile = file
                        completedCallback = onCompleted
                        onReady()
                    }

                    override fun stopAndRelease() {
                        releasedCount++
                    }
                }
            }

            val fetcher = CindySpeechFetcher { text, bearerToken, destination, _ ->
                assertEquals("Olá, Bia!", text)
                assertEquals("tok-123", bearerToken)
                destination.writeBytes(byteArrayOf(0x49, 0x44, 0x33, 0x01))
            }

            val player = CindyVoicePlayer(
                scope = testScope,
                fetcher = fetcher,
                mediaHandleFactory = handleFactory,
                ioDispatcher = Dispatchers.Unconfined,
                mainDispatcher = Dispatchers.Unconfined
            )

            player.falarEmDiretorio(tempDir, "Olá, Bia!", "tok-123")
            assertEquals(CindyVoiceState.Playing, player.state.value)
            val firstFile = requireNotNull(playedFile)
            assertTrue(firstFile.exists())
            assertTrue(firstFile.name.endsWith(".mp3"))

            requireNotNull(completedCallback).invoke()
            assertEquals(CindyVoiceState.Idle, player.state.value)
            assertFalse(firstFile.exists())

            player.falarEmDiretorio(tempDir, "Olá, Bia!", "tok-123")
            val activeFile = requireNotNull(playedFile)
            assertEquals(CindyVoiceState.Playing, player.state.value)
            player.parar()
            assertEquals(CindyVoiceState.Idle, player.state.value)
            assertEquals(1, releasedCount)
            assertFalse(activeFile.exists())

            val failingPlayer = CindyVoicePlayer(
                scope = testScope,
                fetcher = CindySpeechFetcher { _, _, _, _ -> throw SocketTimeoutException("timeout") },
                mediaHandleFactory = handleFactory,
                ioDispatcher = Dispatchers.Unconfined,
                mainDispatcher = Dispatchers.Unconfined
            )
            failingPlayer.falarEmDiretorio(tempDir, "Teste erro", "tok-123")
            assertTrue(failingPlayer.state.value is CindyVoiceState.Error)
            assertEquals(0, tempDir.listFiles()?.size ?: 0)
        } finally {
            testScope.cancel()
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun okHttpCindySpeechFetcherStreamsMp3AndRefreshesExpiredToken() = runBlocking {
        val tempDir = Files.createTempDirectory("cindy_http_test").toFile()
        val capturedAuthHeaders = mutableListOf<String?>()
        var capturedPath = ""
        var capturedBody = ""
        val mp3Bytes = byteArrayOf(0x49, 0x44, 0x33, 0x04, 0x10, 0x20)

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/tts/cindy") { exchange ->
            capturedPath = exchange.requestURI.path
            capturedAuthHeaders.add(exchange.requestHeaders.getFirst("Authorization"))
            capturedBody = exchange.requestBody.bufferedReader().use { it.readText() }
            if (capturedAuthHeaders.size == 1) {
                val err = """{"success":false,"message":"Expirado"}""".toByteArray()
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(401, err.size.toLong())
                exchange.responseBody.use { it.write(err) }
            } else {
                exchange.responseHeaders.add("Content-Type", "audio/mpeg")
                exchange.sendResponseHeaders(200, mp3Bytes.size.toLong())
                exchange.responseBody.use { it.write(mp3Bytes) }
            }
        }
        server.start()
        try {
            val fetcher = OkHttpCindySpeechFetcher(
                client = OkHttpClient(),
                baseUrl = "http://127.0.0.1:${server.address.port}/",
                tokenRefresher = { failed ->
                    assertEquals("expired-tok", failed)
                    "fresh-tok"
                }
            )
            val destination = File(tempDir, "voice.mp3")
            fetcher.fetchToFile("Oi Cindy!", "Bearer expired-tok", destination) {}

            assertEquals("/api/tts/cindy", capturedPath)
            assertEquals(listOf("Bearer expired-tok", "Bearer fresh-tok"), capturedAuthHeaders)
            assertTrue(capturedBody.contains("\"text\":\"Oi Cindy!\""))
            assertTrue(destination.exists())
            assertTrue(destination.readBytes().contentEquals(mp3Bytes))
        } finally {
            server.stop(0)
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun educationalFeedbackViewModelStopsCindyVoiceOnDismissAndNewRequest() = runBlocking {
        val tempDir = Files.createTempDirectory("cindy_vm_voice_test").toFile()
        val testScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        try {
            var stopCount = 0
            val voicePlayer = CindyVoicePlayer(
                scope = testScope,
                fetcher = CindySpeechFetcher { _, _, destination, _ ->
                    destination.writeBytes(byteArrayOf(0x49, 0x44, 0x33))
                },
                mediaHandleFactory = VoiceMediaHandleFactory {
                    object : VoiceMediaHandle {
                        override fun prepareAndPlay(
                            file: File,
                            onReady: () -> Unit,
                            onCompleted: () -> Unit,
                            onError: () -> Unit
                        ) {
                            onReady()
                        }

                        override fun stopAndRelease() {
                            stopCount++
                        }
                    }
                },
                ioDispatcher = Dispatchers.Unconfined,
                mainDispatcher = Dispatchers.Unconfined
            )
            val repo = object : EducationalFeedbackRepository {
                override suspend fun requestFeedback(
                    bearerToken: String,
                    request: EducationalFeedbackRequest
                ): Result<EducationalFeedbackDataDto> = Result.success(sampleFeedbackData())

                override suspend fun requestTip(
                    bearerToken: String,
                    request: CindyTipRequest
                ): Result<EducationalFeedbackDataDto> = Result.success(sampleFeedbackData())
            }
            val vm = EducationalFeedbackViewModel(repo, testScope, voicePlayer)

            vm.requestTip("tok", "child-1", "Bia", "2_ano", 10)
            val state = vm.uiState.value as CindyUiState.Speaking
            vm.ensureAutoVoicePlayedInDir(tempDir, state.interactionId, state.feedback.cindyMessage)
            assertEquals(CindyVoiceState.Playing, vm.voiceState.value)

            vm.ensureAutoVoicePlayedInDir(tempDir, state.interactionId, state.feedback.cindyMessage)
            assertEquals(0, stopCount)

            vm.dismiss()
            assertEquals(CindyVoiceState.Idle, vm.voiceState.value)
            assertEquals(1, stopCount)

            vm.requestTip("tok", "child-1", "Bia", "2_ano", 10)
            val second = vm.uiState.value as CindyUiState.Speaking
            vm.ensureAutoVoicePlayedInDir(tempDir, second.interactionId, second.feedback.cindyMessage)
            assertEquals(CindyVoiceState.Playing, vm.voiceState.value)

            vm.requestFeedback("tok", "child-1", "Contos", 3, 5)
            assertEquals(CindyVoiceState.Idle, vm.voiceState.value)
            assertEquals(2, stopCount)

            vm.toggleWelcomeVoiceInDir(tempDir, "Olá, Bia!", "tok")
            assertEquals(CindyVoiceState.Playing, vm.voiceState.value)

            vm.toggleWelcomeVoiceInDir(tempDir, "Olá, Bia!", "tok")
            assertEquals(CindyVoiceState.Idle, vm.voiceState.value)
            assertEquals(3, stopCount)
        } finally {
            testScope.cancel()
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun educationalFeedbackViewModelEnsuresActiveChildIdInPayload() = runBlocking {
        val testScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        val previousChild = GameApi.child
        try {
            var capturedFeedbackRequest: EducationalFeedbackRequest? = null
            var capturedTipRequest: CindyTipRequest? = null
            val repo = object : EducationalFeedbackRepository {
                override suspend fun requestFeedback(
                    bearerToken: String,
                    request: EducationalFeedbackRequest
                ): Result<EducationalFeedbackDataDto> {
                    capturedFeedbackRequest = request
                    return Result.success(sampleFeedbackData())
                }

                override suspend fun requestTip(
                    bearerToken: String,
                    request: CindyTipRequest
                ): Result<EducationalFeedbackDataDto> {
                    capturedTipRequest = request
                    return Result.success(sampleFeedbackData())
                }
            }

            val vm = EducationalFeedbackViewModel(repo, testScope, null)
            GameApi.child = null
            vm.requestFeedback("tok", "   ", "Trem das Sílabas", 5, 5)
            assertTrue(vm.uiState.value is CindyUiState.Error)
            assertEquals(null, capturedFeedbackRequest)

            GameApi.child = GameChild(
                id = "64f1a2b3c4d5e6f7a8b9c0d1",
                name = "Bia",
                score = 120,
                schoolYear = "1ano"
            )
            vm.requestFeedback("tok", "   ", "Trem das Sílabas", 5, 5)
            assertEquals("64f1a2b3c4d5e6f7a8b9c0d1", capturedFeedbackRequest?.childId)

            vm.requestTip("tok", "", "Bia", "1ano", 120)
            assertEquals("64f1a2b3c4d5e6f7a8b9c0d1", capturedTipRequest?.childId)
        } finally {
            GameApi.child = previousChild
            testScope.cancel()
        }
    }

    @Test
    fun cindyAudioPlayerAndViewModelSyncSpeakingStateReplayAndNullFallback() = runBlocking {
        val tempDir = Files.createTempDirectory("cindy_base64_audio_test").toFile()
        val testScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        try {
            var completedCallback: (() -> Unit)? = null
            var playedFile: File? = null
            var releaseCalls = 0
            val audioPlayer = CindyAudioPlayer(
                scope = testScope,
                mediaHandleFactory = VoiceMediaHandleFactory {
                    object : VoiceMediaHandle {
                        override fun prepareAndPlay(
                            file: File,
                            onReady: () -> Unit,
                            onCompleted: () -> Unit,
                            onError: () -> Unit
                        ) {
                            playedFile = file
                            completedCallback = onCompleted
                            onReady()
                        }

                        override fun stopAndRelease() {
                            releaseCalls++
                        }
                    }
                },
                ioDispatcher = Dispatchers.Unconfined,
                mainDispatcher = Dispatchers.Unconfined
            )

            val fakeMp3Base64 = java.util.Base64.getEncoder()
                .encodeToString(byteArrayOf(0x49, 0x44, 0x33, 0x04, 0x00, 0x11))
            var repoCalls = 0
            var returnNullAudio = false

            val repo = object : EducationalFeedbackRepository {
                override suspend fun requestFeedback(
                    bearerToken: String,
                    request: EducationalFeedbackRequest
                ): Result<EducationalFeedbackDataDto> {
                    repoCalls++
                    val audio = if (returnNullAudio) null else fakeMp3Base64
                    val base = sampleFeedbackData()
                    return Result.success(
                        base.copy(
                            interactionId = "int-$repoCalls",
                            audioBase64 = audio,
                            feedback = base.feedback.copy(audioBase64 = audio)
                        )
                    )
                }

                override suspend fun requestTip(
                    bearerToken: String,
                    request: CindyTipRequest
                ): Result<EducationalFeedbackDataDto> = Result.success(sampleFeedbackData())
            }

            val vm = EducationalFeedbackViewModel(repo, testScope, null, audioPlayer)
            vm.requestFeedback("tok", "64f1a2b3c4d5e6f7a8b9c0d1", "Jardim dos Números", 10, 10)

            val speakingState = vm.uiState.value as CindyUiState.Speaking
            assertEquals(fakeMp3Base64, speakingState.audioBase64)
            assertEquals(CindyAgentState.Idle, vm.agentState.value)

            vm.ensureAutoVoicePlayedInDir(
                tempDir,
                speakingState.interactionId,
                speakingState.feedback.cindyMessage
            )
            assertEquals(CindyAgentState.Speaking, vm.agentState.value)
            assertTrue(vm.isAudioPlaying.value)
            val firstTemp = requireNotNull(playedFile)
            assertTrue(firstTemp.exists())
            assertTrue(firstTemp.name.startsWith("cindy_voice_"))

            requireNotNull(completedCallback).invoke()
            assertEquals(CindyAgentState.Idle, vm.agentState.value)
            assertFalse(vm.isAudioPlaying.value)
            assertFalse(firstTemp.exists())
            assertTrue(vm.uiState.value is CindyUiState.Speaking)

            vm.replayAudioInDir(tempDir)
            assertEquals(1, repoCalls)
            assertEquals(CindyAgentState.Speaking, vm.agentState.value)
            val replayTemp = requireNotNull(playedFile)
            assertTrue(replayTemp.exists())

            requireNotNull(completedCallback).invoke()
            assertEquals(CindyAgentState.Idle, vm.agentState.value)
            assertFalse(replayTemp.exists())

            returnNullAudio = true
            vm.requestFeedback("tok", "64f1a2b3c4d5e6f7a8b9c0d1", "Jardim dos Números", 8, 10)
            val fallbackState = vm.uiState.value as CindyUiState.Speaking
            assertEquals(null, fallbackState.audioBase64)
            vm.ensureAutoVoicePlayedInDir(
                tempDir,
                fallbackState.interactionId,
                fallbackState.feedback.cindyMessage
            )
            assertEquals(CindyAgentState.Idle, vm.agentState.value)
            assertFalse(vm.isAudioPlaying.value)

            vm.dismiss()
            assertTrue(releaseCalls >= 0)
        } finally {
            testScope.cancel()
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun cindyAudioPlayerCachesByHashAndPlaysDirectlyFromDiskWhenFileExists() = runBlocking {
        val tempDir = Files.createTempDirectory("cindy_hash_cache_test").toFile()
        val testScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        try {
            var completedCallback: (() -> Unit)? = null
            var playedFile: File? = null
            val audioPlayer = CindyAudioPlayer(
                scope = testScope,
                mediaHandleFactory = VoiceMediaHandleFactory {
                    object : VoiceMediaHandle {
                        override fun prepareAndPlay(
                            file: File,
                            onReady: () -> Unit,
                            onCompleted: () -> Unit,
                            onError: () -> Unit
                        ) {
                            playedFile = file
                            completedCallback = onCompleted
                            onReady()
                        }

                        override fun stopAndRelease() = Unit
                    }
                },
                ioDispatcher = Dispatchers.Unconfined,
                mainDispatcher = Dispatchers.Unconfined
            )

            val hash = "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08"
            val mp3Bytes = byteArrayOf(0x49, 0x44, 0x33, 0x04, 0x55, 0x66)
            val base64 = java.util.Base64.getEncoder().encodeToString(mp3Bytes)

            audioPlayer.playBase64InDir(
                cacheDir = tempDir,
                audioBase64 = base64,
                audioHash = hash,
                fromAudioCache = false
            )
            assertTrue(audioPlayer.isPlaying.value)
            val cachedFile = File(tempDir, "cindy_${hash}.mp3")
            assertTrue(cachedFile.exists())
            assertEquals(cachedFile.absolutePath, playedFile?.absolutePath)

            requireNotNull(completedCallback).invoke()
            assertFalse(audioPlayer.isPlaying.value)
            assertTrue(cachedFile.exists())

            playedFile = null
            audioPlayer.playBase64InDir(
                cacheDir = tempDir,
                audioBase64 = null,
                audioHash = hash,
                fromAudioCache = true
            )
            assertTrue(audioPlayer.isPlaying.value)
            assertEquals(cachedFile.absolutePath, playedFile?.absolutePath)

            requireNotNull(completedCallback).invoke()
            assertFalse(audioPlayer.isPlaying.value)
            assertTrue(cachedFile.exists())
        } finally {
            testScope.cancel()
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun getLocalCachedHashesClientCacheHitAndSelfHealingRecoveryWork() = runBlocking {
        val tempDir = Files.createTempDirectory("cindy_client_negotiation_test").toFile()
        val testScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        try {
            val validHash = "abcdef0123456789abcdef0123456789"
            val missingHash = "1234567890abcdef1234567890abcdef"
            val sampleMp3 = byteArrayOf(0x49, 0x44, 0x33, 0x04, 0x77, 0x22)
            val sampleBase64 = java.util.Base64.getEncoder().encodeToString(sampleMp3)

            File(tempDir, "cindy_${validHash}.mp3").writeBytes(sampleMp3)
            File(tempDir, "cindy_empty00000000.mp3").writeBytes(ByteArray(0))
            File(tempDir, "outro_arquivo.mp3").writeBytes(sampleMp3)

            var recoveryCalls = 0
            var completedCallback: (() -> Unit)? = null
            val audioPlayer = CindyAudioPlayer(
                scope = testScope,
                mediaHandleFactory = VoiceMediaHandleFactory {
                    object : VoiceMediaHandle {
                        override fun prepareAndPlay(
                            file: File,
                            onReady: () -> Unit,
                            onCompleted: () -> Unit,
                            onError: () -> Unit
                        ) {
                            completedCallback = onCompleted
                            onReady()
                        }

                        override fun stopAndRelease() = Unit
                    }
                },
                ioDispatcher = Dispatchers.Unconfined,
                mainDispatcher = Dispatchers.Unconfined,
                defaultCacheDir = tempDir,
                recoveryFetcher = CindyAudioRecoveryFetcher { hash, _ ->
                    recoveryCalls++
                    if (hash == missingHash) sampleBase64 else null
                }
            )

            assertEquals(listOf(validHash), audioPlayer.getLocalCachedHashes())

            var sentHashes: List<String> = emptyList()
            val repo = object : EducationalFeedbackRepository {
                override suspend fun requestFeedback(
                    bearerToken: String,
                    request: EducationalFeedbackRequest
                ): Result<EducationalFeedbackDataDto> {
                    sentHashes = request.cachedAudioHashes
                    val base = sampleFeedbackData()
                    return Result.success(
                        base.copy(
                            interactionId = "int-client-hit",
                            audioHash = validHash,
                            fromAudioCache = true,
                            clientCacheHit = true,
                            audioBase64 = null,
                            feedback = base.feedback.copy(
                                audioHash = validHash,
                                fromAudioCache = true,
                                clientCacheHit = true,
                                audioBase64 = null
                            )
                        )
                    )
                }

                override suspend fun requestTip(
                    bearerToken: String,
                    request: CindyTipRequest
                ): Result<EducationalFeedbackDataDto> = Result.success(sampleFeedbackData())
            }

            val vm = EducationalFeedbackViewModel(repo, testScope, null, audioPlayer)
            vm.requestFeedback("tok", "64f1a2b3c4d5e6f7a8b9c0d1", "Trem das Sílabas", 10, 10)
            assertEquals(listOf(validHash), sentHashes)

            val hitState = vm.uiState.value as CindyUiState.Speaking
            assertEquals(true, hitState.clientCacheHit)
            assertEquals(null, hitState.audioBase64)

            vm.ensureAutoVoicePlayedInDir(tempDir, hitState.interactionId, hitState.feedback.cindyMessage)
            assertEquals(CindyAgentState.Speaking, vm.agentState.value)
            assertEquals(0, recoveryCalls)
            requireNotNull(completedCallback).invoke()
            assertEquals(CindyAgentState.Idle, vm.agentState.value)

            audioPlayer.playCindyAudioInDir(
                cacheDir = tempDir,
                audioHash = missingHash,
                audioBase64 = null,
                fromAudioCache = true,
                bearerToken = "tok"
            )
            assertEquals(1, recoveryCalls)
            assertTrue(File(tempDir, "cindy_${missingHash}.mp3").exists())
            assertTrue(audioPlayer.isPlaying.value)
            requireNotNull(completedCallback).invoke()
        } finally {
            testScope.cancel()
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun educationalViewModelSyncsAnimationStateAcrossThinkingEmotionAndMediaPlayerLifecycle() = runBlocking {
        val tempDir = Files.createTempDirectory("cindy_anim_sync_test").toFile()
        val testScope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        try {
            assertEquals(CindyEmotion.HAPPY, CindyEmotion.from("happy"))
            assertEquals(CindyEmotion.EXCITED, CindyEmotion.from("EXCITED"))
            assertEquals(CindyEmotion.THINKING, CindyEmotion.from("THINKING"))
            assertEquals(CindyEmotion.NEUTRAL, CindyEmotion.from("NEUTRAL"))
            assertEquals(CindyEmotion.CELEBRATING, CindyEmotion.from("CELEBRATING"))
            assertEquals(CindyEmotion.NEUTRAL, CindyEmotion.from("UNKNOWN_VALUE"))

            var completedCallback: (() -> Unit)? = null
            val audioPlayer = CindyAudioPlayer(
                scope = testScope,
                mediaHandleFactory = VoiceMediaHandleFactory {
                    object : VoiceMediaHandle {
                        override fun prepareAndPlay(
                            file: File,
                            onReady: () -> Unit,
                            onCompleted: () -> Unit,
                            onError: () -> Unit
                        ) {
                            completedCallback = onCompleted
                            onReady()
                        }

                        override fun stopAndRelease() = Unit
                    }
                },
                ioDispatcher = Dispatchers.Unconfined,
                mainDispatcher = Dispatchers.Unconfined
            )

            val pendingResponse = CompletableDeferred<Result<EducationalFeedbackDataDto>>()
            val repo = object : EducationalFeedbackRepository {
                override suspend fun requestFeedback(
                    bearerToken: String,
                    request: EducationalFeedbackRequest
                ): Result<EducationalFeedbackDataDto> = pendingResponse.await()

                override suspend fun requestTip(
                    bearerToken: String,
                    request: CindyTipRequest
                ): Result<EducationalFeedbackDataDto> = pendingResponse.await()
            }

            val vm: EducationalViewModel = EducationalViewModel(repo, testScope, null, audioPlayer)
            assertEquals(
                CindyAnimationState(CindyEmotion.NEUTRAL, CindyActivity.IDLE),
                vm.animationState.value
            )

            vm.requestFeedback("tok", "64f1a2b3c4d5e6f7a8b9c0d1", "Jardim dos Números", 10, 10)
            assertEquals(
                CindyAnimationState(CindyEmotion.THINKING, CindyActivity.THINKING),
                vm.animationState.value
            )

            val mp3Base64 = java.util.Base64.getEncoder()
                .encodeToString(byteArrayOf(0x49, 0x44, 0x33, 0x04, 0x22, 0x33))
            val base = sampleFeedbackData("EXCITED")
            pendingResponse.complete(
                Result.success(
                    base.copy(
                        interactionId = "int-anim-1",
                        audioBase64 = mp3Base64,
                        feedback = base.feedback.copy(audioBase64 = mp3Base64)
                    )
                )
            )

            assertEquals(
                CindyAnimationState(CindyEmotion.EXCITED, CindyActivity.IDLE),
                vm.animationState.value
            )

            val speaking = vm.uiState.value as CindyUiState.Speaking
            vm.ensureAutoVoicePlayedInDir(tempDir, speaking.interactionId, speaking.feedback.cindyMessage)
            assertEquals(
                CindyAnimationState(CindyEmotion.EXCITED, CindyActivity.SPEAKING),
                vm.animationState.value
            )

            requireNotNull(completedCallback).invoke()
            assertEquals(
                CindyAnimationState(CindyEmotion.EXCITED, CindyActivity.IDLE),
                vm.animationState.value
            )

            vm.dismiss()
            assertEquals(
                CindyAnimationState(CindyEmotion.NEUTRAL, CindyActivity.IDLE),
                vm.animationState.value
            )
        } finally {
            testScope.cancel()
            tempDir.deleteRecursively()
        }
    }
}
