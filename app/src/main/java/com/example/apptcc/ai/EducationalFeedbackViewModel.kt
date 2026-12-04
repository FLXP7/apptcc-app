package com.example.apptcc.ai

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.apptcc.ui.game.GameApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

enum class CindyAgentState {
    Idle,
    Speaking
}

sealed interface CindyUiState {
    data object Idle : CindyUiState
    data object Thinking : CindyUiState
    data class Speaking(
        val feedback: EducationalFeedbackContentDto,
        val interactionId: String,
        val audioBase64: String? = null,
        val audioHash: String? = null,
        val fromAudioCache: Boolean = false,
        val clientCacheHit: Boolean = false
    ) : CindyUiState {
        val emotion: CindyEmotion get() = CindyEmotion.from(feedback.emotionState)
    }
    data class Error(
        val message: String,
        val isRetryable: Boolean = true
    ) : CindyUiState
}

class EducationalFeedbackViewModel internal constructor(
    private val repository: EducationalFeedbackRepository,
    private val scopeOverride: CoroutineScope?,
    private val customVoicePlayer: CindyVoicePlayer? = null,
    private val customAudioPlayer: CindyAudioPlayer? = null
) : ViewModel() {

    internal constructor(
        repository: EducationalFeedbackRepository,
        scopeOverride: CoroutineScope?,
        customVoicePlayer: CindyVoicePlayer?
    ) : this(repository, scopeOverride, customVoicePlayer, null)

    constructor() : this(DefaultEducationalFeedbackRepository(), null, null, null)

    private sealed interface CindyRequest {
        data class Feedback(val payload: EducationalFeedbackRequest) : CindyRequest
        data class Tip(val payload: CindyTipRequest) : CindyRequest
    }

    private val _uiState = MutableStateFlow<CindyUiState>(CindyUiState.Idle)
    val uiState: StateFlow<CindyUiState> = _uiState.asStateFlow()

    private val _agentState = MutableStateFlow(CindyAgentState.Idle)
    val agentState: StateFlow<CindyAgentState> = _agentState.asStateFlow()

    private val _animationState = MutableStateFlow(CindyAnimationState())
    val animationState: StateFlow<CindyAnimationState> = _animationState.asStateFlow()

    private val _voiceEnabled = MutableStateFlow(true)
    val voiceEnabled: StateFlow<Boolean> = _voiceEnabled.asStateFlow()

    private val scope: CoroutineScope
        get() = scopeOverride ?: viewModelScope

    private val voicePlayer: CindyVoicePlayer by lazy {
        (customVoicePlayer ?: CindyVoicePlayer(scope = scope)).also { player ->
            scope.launch {
                player.state.collect { current ->
                    when (current) {
                        is CindyVoiceState.Playing -> {
                            updateVisualState(currentActiveEmotion(), CindyActivity.SPEAKING)
                        }
                        is CindyVoiceState.Idle, is CindyVoiceState.Error -> {
                            if (!audioPlayer.isPlaying.value && _animationState.value.activity == CindyActivity.SPEAKING) {
                                updateVisualState(currentActiveEmotion(), CindyActivity.IDLE)
                            }
                        }
                        is CindyVoiceState.Loading -> Unit
                    }
                }
            }
        }
    }

    private val audioPlayer: CindyAudioPlayer by lazy {
        customAudioPlayer ?: CindyAudioPlayer(scope = scope)
    }

    val voiceState: StateFlow<CindyVoiceState>
        get() = voicePlayer.state

    val isAudioPlaying: StateFlow<Boolean>
        get() = audioPlayer.isPlaying

    val isAudioLoading: StateFlow<Boolean>
        get() = audioPlayer.isLoading

    private var activeJob: Job? = null
    private var lastToken: String? = null
    private var lastRequest: CindyRequest? = null
    private var lastAutoSpokenInteractionId: String? = null
    private var tipFocusRotationIndex: Int = 0
    private var lastTipChildId: String? = null

    fun bindCacheContext(context: Context) {
        audioPlayer.bindContext(context)
    }

    internal fun bindCacheDirectory(cacheDir: File) {
        audioPlayer.bindCacheDirectory(cacheDir)
    }

    fun requestFeedback(
        token: String,
        childId: String,
        activityType: String,
        score: Int,
        maxScore: Int,
        errorsCount: Int = 0,
        timeSpentSeconds: Int = 0
    ) {
        if (_uiState.value is CindyUiState.Thinking) {
            logViewModelDebug("ignorando requestFeedback duplicado enquanto Cindy está pensando")
            return
        }
        val activeChildId = resolveActiveChildId(childId)
        if (activeChildId.isEmpty()) {
            logViewModelDebug("bloqueado envio de feedback sem childId ativo na sessão")
            publish(
                CindyUiState.Error(
                    message = "Selecione o perfil da criança para ouvir a Cindy.",
                    isRetryable = false
                )
            )
            return
        }
        val request = CindyRequest.Feedback(
            EducationalFeedbackRequest(
                childId = activeChildId,
                activityData = ActivityDataDto(
                    activityType = activityType,
                    score = score,
                    maxScore = maxScore,
                    errorsCount = errorsCount,
                    timeSpentSeconds = timeSpentSeconds
                )
            )
        )
        send(request, token)
    }

    fun requestTip(
        token: String,
        childId: String,
        childName: String,
        schoolYear: String,
        points: Int,
        focus: String? = null,
        availableTopics: List<String> = emptyList()
    ) {
        if (_uiState.value is CindyUiState.Thinking) {
            logViewModelDebug("ignorando requestTip duplicado enquanto Cindy está pensando")
            return
        }
        val activeChildId = resolveActiveChildId(childId)
        if (activeChildId.isEmpty()) {
            logViewModelDebug("bloqueado pedido de dica sem childId ativo na sessão")
            publish(
                CindyUiState.Error(
                    message = "Selecione o perfil da criança para ouvir a Cindy.",
                    isRetryable = false
                )
            )
            return
        }
        val resolvedFocus = resolveNextTipFocus(
            childId = activeChildId,
            explicitFocus = focus,
            availableTopics = availableTopics
        )
        val request = CindyRequest.Tip(
            CindyTipRequest(
                childId = activeChildId,
                childName = childName,
                schoolYear = schoolYear,
                points = points,
                focus = resolvedFocus
            )
        )
        send(request, token)
    }

    fun retry() {
        if (_uiState.value is CindyUiState.Thinking) {
            logViewModelDebug("ignorando retry duplicado enquanto Cindy está pensando")
            return
        }
        val token = lastToken ?: return
        val request = lastRequest ?: return
        logViewModelDebug("tentando novamente a resposta da Cindy")
        execute(token, request)
    }

    fun dismiss() {
        activeJob?.cancel()
        lastAutoSpokenInteractionId = null
        stopAllAudio()
        updateVisualState(CindyEmotion.NEUTRAL, CindyActivity.IDLE)
        publish(CindyUiState.Idle)
    }

    fun ensureAutoVoicePlayed(context: Context, interactionId: String, text: String) {
        if (!_voiceEnabled.value || lastAutoSpokenInteractionId == interactionId) {
            return
        }
        lastAutoSpokenInteractionId = interactionId
        val speaking = _uiState.value as? CindyUiState.Speaking
        if (speaking != null && hasPlayableCachedPayload(speaking)) {
            playCachedAudio(context, speaking)
            return
        }
        if (customVoicePlayer != null && text.isNotBlank()) {
            voicePlayer.falar(context, text, lastToken ?: GameApi.token)
            return
        }
        updateVisualState(currentActiveEmotion(), CindyActivity.IDLE)
    }

    internal fun ensureAutoVoicePlayedInDir(cacheDir: File, interactionId: String, text: String) {
        if (!_voiceEnabled.value || lastAutoSpokenInteractionId == interactionId) {
            return
        }
        lastAutoSpokenInteractionId = interactionId
        val speaking = _uiState.value as? CindyUiState.Speaking
        if (speaking != null && hasPlayableCachedPayload(speaking)) {
            playCachedAudioInDir(cacheDir, speaking)
            return
        }
        if (customVoicePlayer != null && text.isNotBlank()) {
            voicePlayer.falarEmDiretorio(cacheDir, text, lastToken ?: GameApi.token)
            return
        }
        updateVisualState(currentActiveEmotion(), CindyActivity.IDLE)
    }

    fun replayAudio(context: Context) {
        if (stopIfActive()) return
        val speaking = (_uiState.value as? CindyUiState.Speaking)
            ?.takeIf(::hasPlayableCachedPayload)
            ?: return
        _voiceEnabled.value = true
        logViewModelDebug(
            "replay local acionado sem nova requisição ao backend (hash=${speaking.audioHash})"
        )
        playCachedAudio(context, speaking)
    }

    internal fun replayAudioInDir(cacheDir: File) {
        if (stopIfActive()) return
        val speaking = (_uiState.value as? CindyUiState.Speaking)
            ?.takeIf(::hasPlayableCachedPayload)
            ?: return
        _voiceEnabled.value = true
        logViewModelDebug(
            "replay local acionado em diretório de teste (hash=${speaking.audioHash})"
        )
        playCachedAudioInDir(cacheDir, speaking)
    }

    fun toggleVoiceEnabled(context: Context, currentText: String?) {
        val nextEnabled = !_voiceEnabled.value
        _voiceEnabled.value = nextEnabled
        if (!nextEnabled) {
            stopAllAudio()
            return
        }
        val speaking = _uiState.value as? CindyUiState.Speaking
        if (speaking != null && hasPlayableCachedPayload(speaking)) {
            lastAutoSpokenInteractionId = speaking.interactionId
            playCachedAudio(context, speaking)
            return
        }
        if (!currentText.isNullOrBlank()) {
            lastAutoSpokenInteractionId = speaking?.interactionId
            voicePlayer.falar(context, currentText, lastToken ?: GameApi.token)
        }
    }

    fun togglePlayOrStopVoice(context: Context, text: String) {
        if (stopIfActive()) return
        _voiceEnabled.value = true
        val speaking = _uiState.value as? CindyUiState.Speaking
        lastAutoSpokenInteractionId = speaking?.interactionId
        if (speaking != null && hasPlayableCachedPayload(speaking)) {
            logViewModelDebug(
                "replay local pelo controle de voz (hash=${speaking.audioHash})"
            )
            playCachedAudio(context, speaking)
            return
        }
        voicePlayer.falar(context, text, lastToken ?: GameApi.token)
    }

    fun toggleWelcomeVoice(context: Context, text: String, token: String? = GameApi.token) {
        if (stopIfActive()) return
        voicePlayer.falar(context, text, lastToken ?: token)
    }

    internal fun toggleWelcomeVoiceInDir(cacheDir: File, text: String, token: String? = GameApi.token) {
        if (stopIfActive()) return
        voicePlayer.falarEmDiretorio(cacheDir, text, lastToken ?: token)
    }

    private fun playCachedAudio(context: Context, speaking: CindyUiState.Speaking) {
        voicePlayer.parar()
        val activeEmotion = speaking.emotion
        audioPlayer.playCindyAudio(
            context = context,
            audioHash = speaking.audioHash,
            audioBase64 = speaking.audioBase64,
            fromAudioCache = speaking.fromAudioCache,
            bearerToken = lastToken ?: GameApi.token,
            onPlaybackStarted = {
                updateVisualState(activeEmotion, CindyActivity.SPEAKING)
                logViewModelDebug("estado visual da Cindy sincronizado -> Speaking")
            },
            onPlaybackCompleted = {
                updateVisualState(activeEmotion, CindyActivity.IDLE)
                logViewModelDebug("estado visual da Cindy sincronizado -> Idle")
            }
        )
    }

    private fun playCachedAudioInDir(cacheDir: File, speaking: CindyUiState.Speaking) {
        voicePlayer.parar()
        val activeEmotion = speaking.emotion
        audioPlayer.playCindyAudioInDir(
            cacheDir = cacheDir,
            audioHash = speaking.audioHash,
            audioBase64 = speaking.audioBase64,
            fromAudioCache = speaking.fromAudioCache,
            bearerToken = lastToken ?: GameApi.token,
            onPlaybackStarted = {
                updateVisualState(activeEmotion, CindyActivity.SPEAKING)
                logViewModelDebug("estado visual da Cindy sincronizado -> Speaking")
            },
            onPlaybackCompleted = {
                updateVisualState(activeEmotion, CindyActivity.IDLE)
                logViewModelDebug("estado visual da Cindy sincronizado -> Idle")
            }
        )
    }

    private fun hasPlayableCachedPayload(speaking: CindyUiState.Speaking): Boolean =
        !speaking.audioBase64.isNullOrBlank() || !speaking.audioHash.isNullOrBlank()

    private fun stopIfActive(): Boolean {
        if (audioPlayer.isPlaying.value || audioPlayer.isLoading.value) {
            audioPlayer.stop()
            updateVisualState(currentActiveEmotion(), CindyActivity.IDLE)
            return true
        }
        val currentState = voiceState.value
        if (currentState is CindyVoiceState.Loading || currentState is CindyVoiceState.Playing) {
            voicePlayer.parar()
            updateVisualState(currentActiveEmotion(), CindyActivity.IDLE)
            return true
        }
        return false
    }

    fun stopVoice() {
        stopAllAudio()
    }

    private fun stopAllAudio() {
        audioPlayer.release()
        voicePlayer.parar()
        updateVisualState(currentActiveEmotion(), CindyActivity.IDLE)
    }

    override fun onCleared() {
        stopAllAudio()
        super.onCleared()
    }

    private fun send(request: CindyRequest, token: String) {
        if (_uiState.value is CindyUiState.Thinking) {
            logViewModelDebug("ignorando requisição duplicada enquanto Cindy está pensando")
            return
        }
        lastToken = token
        lastRequest = request
        execute(token, request)
    }

    private fun execute(token: String, request: CindyRequest) {
        activeJob?.cancel()
        lastAutoSpokenInteractionId = null
        stopAllAudio()
        val requestChildId = when (request) {
            is CindyRequest.Feedback -> request.payload.childId
            is CindyRequest.Tip -> request.payload.childId
        }
        val requestKind = when (request) {
            is CindyRequest.Feedback -> "EDUCATIONAL_FEEDBACK(${request.payload.activityData.activityType})"
            is CindyRequest.Tip -> "CINDY_TIP(${request.payload.schoolYear})"
        }
        logViewModelDebug("disparando requisição contextual childId=$requestChildId tipo=$requestKind")
        updateVisualState(CindyEmotion.THINKING, CindyActivity.THINKING)
        publish(CindyUiState.Thinking)
        activeJob = scope.launch {
            try {
                val localHashes = audioPlayer.getLocalCachedHashesAsync()
                val result = when (request) {
                    is CindyRequest.Feedback -> {
                        val payload = if (request.payload.cachedAudioHashes.isNotEmpty()) {
                            request.payload
                        } else {
                            request.payload.copy(cachedAudioHashes = localHashes)
                        }
                        repository.requestFeedback(token, payload)
                    }
                    is CindyRequest.Tip -> {
                        val payload = if (request.payload.cachedAudioHashes.isNotEmpty()) {
                            request.payload
                        } else {
                            request.payload.copy(cachedAudioHashes = localHashes)
                        }
                        repository.requestTip(token, payload)
                    }
                }
                result.fold(
                    onSuccess = { data ->
                        val resolvedAudio = data.audioBase64?.takeIf { it.isNotBlank() }
                            ?: data.feedback.audioBase64?.takeIf { it.isNotBlank() }
                        val resolvedHash = data.audioHash?.takeIf { it.isNotBlank() }
                            ?: data.feedback.audioHash?.takeIf { it.isNotBlank() }
                        val resolvedFromCache = data.fromAudioCache || data.feedback.fromAudioCache
                        val resolvedClientCacheHit = data.clientCacheHit || data.feedback.clientCacheHit
                        val resolvedEmotion = CindyEmotion.from(data.feedback.emotionState)
                        val audioChars = resolvedAudio?.length ?: 0
                        logViewModelDebug(
                            "Hash: $resolvedHash | ClientCacheHit: $resolvedClientCacheHit | Base64 Received: ${resolvedAudio != null}"
                        )
                        logViewModelDebug(
                            "Audio Cache Hit (Backend): $resolvedFromCache | Hash: $resolvedHash"
                        )
                        logViewModelDebug(
                            "retorno contextualizado childId=${data.childId} interactionId=${data.interactionId} " +
                                "emotion=${data.feedback.emotionState} stars=${data.feedback.starsEarned} " +
                                "audioBase64Chars=$audioChars " +
                                "badge=\"${data.feedback.encouragementBadge}\" " +
                                "cindyMessage=\"${data.feedback.cindyMessage}\" " +
                                "nextStepTip=\"${data.feedback.nextStepTip}\""
                        )
                        updateVisualState(resolvedEmotion, CindyActivity.IDLE)
                        publish(
                            CindyUiState.Speaking(
                                feedback = data.feedback,
                                interactionId = data.interactionId,
                                audioBase64 = resolvedAudio,
                                audioHash = resolvedHash,
                                fromAudioCache = resolvedFromCache,
                                clientCacheHit = resolvedClientCacheHit
                            )
                        )
                    },
                    onFailure = { error ->
                        logViewModelDebug(
                            "falha no retorno contextual childId=$requestChildId erro=${error.message}"
                        )
                        updateVisualState(CindyEmotion.SUPPORTIVE, CindyActivity.IDLE)
                        publish(
                            CindyUiState.Error(
                                message = error.message
                                    ?: "Não foi possível carregar o feedback.",
                                isRetryable = true
                            )
                        )
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            }
        }
    }

    private fun currentActiveEmotion(): CindyEmotion =
        (_uiState.value as? CindyUiState.Speaking)?.emotion ?: _animationState.value.emotion

    private fun updateVisualState(emotion: CindyEmotion, activity: CindyActivity) {
        val next = CindyAnimationState(emotion = emotion, activity = activity)
        val changed = _animationState.value != next
        _animationState.value = next
        _agentState.value = if (activity == CindyActivity.SPEAKING) {
            CindyAgentState.Speaking
        } else {
            CindyAgentState.Idle
        }
        if (changed) {
            logCindyAnimationTransition(activity, emotion)
        }
    }

    private fun resolveActiveChildId(explicitChildId: String): String =
        explicitChildId.trim().ifEmpty { GameApi.child?.id?.trim().orEmpty() }

    private fun resolveNextTipFocus(
        childId: String,
        explicitFocus: String?,
        availableTopics: List<String>
    ): String {
        if (lastTipChildId != childId) {
            lastTipChildId = childId
            tipFocusRotationIndex = 0
        }
        val trimmedExplicit = explicitFocus?.trim()?.takeIf { it.isNotEmpty() }
        if (trimmedExplicit != null) {
            return trimmedExplicit
        }
        val topics = availableTopics
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()
            .ifEmpty { DEFAULT_TIP_TOPICS }
        val chosen = topics[tipFocusRotationIndex % topics.size]
        tipFocusRotationIndex = (tipFocusRotationIndex + 1) % topics.size
        return chosen
    }

    private fun logViewModelDebug(message: String) {
        runCatching { Log.d("CindyAI", message) }
    }

    private fun publish(state: CindyUiState) {
        _uiState.value = state
        val detail = when (state) {
            is CindyUiState.Speaking ->
                "emotion=${state.feedback.emotionState} interaction=${state.interactionId} hasAudio=${!state.audioBase64.isNullOrBlank()}"
            is CindyUiState.Error -> "mensagem=${state.message}"
            else -> "-"
        }
        logCindyDebug("estado=${state::class.simpleName} $detail")
    }

    private companion object {
        val DEFAULT_TIP_TOPICS = listOf(
            "Leitura e sílabas",
            "Números e operações",
            "Curiosidades da natureza",
            "História e mapas",
            "Desafio rápido de raciocínio",
            "Palavras e rimas"
        )
    }
}
