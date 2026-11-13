package com.example.apptcc.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CindyUiState {
    data object Idle : CindyUiState
    data object Thinking : CindyUiState
    data class Speaking(
        val feedback: EducationalFeedbackContentDto,
        val interactionId: String
    ) : CindyUiState {
        val emotion: CindyEmotion get() = CindyEmotion.from(feedback.emotionState)
    }
    data class Error(
        val message: String,
        val isRetryable: Boolean = true
    ) : CindyUiState
}

class EducationalFeedbackViewModel(
    private val repository: EducationalFeedbackRepository = DefaultEducationalFeedbackRepository()
) : ViewModel() {

    private sealed interface CindyRequest {
        data class Feedback(val payload: EducationalFeedbackRequest) : CindyRequest
        data class Tip(val payload: CindyTipRequest) : CindyRequest
    }

    private val _uiState = MutableStateFlow<CindyUiState>(CindyUiState.Idle)
    val uiState: StateFlow<CindyUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var lastToken: String? = null
    private var lastRequest: CindyRequest? = null

    fun requestFeedback(
        token: String,
        childId: String,
        activityType: String,
        score: Int,
        maxScore: Int,
        errorsCount: Int = 0,
        timeSpentSeconds: Int = 0
    ) {
        val request = CindyRequest.Feedback(
            EducationalFeedbackRequest(
                childId = childId,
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
        focus: String? = null
    ) {
        val request = CindyRequest.Tip(
            CindyTipRequest(
                childId = childId,
                childName = childName,
                schoolYear = schoolYear,
                points = points,
                focus = focus
            )
        )
        send(request, token)
    }

    fun retry() {
        val token = lastToken ?: return
        val request = lastRequest ?: return
        Log.d("CindyAI", "tentando novamente a resposta da Cindy")
        execute(token, request)
    }

    fun dismiss() {
        activeJob?.cancel()
        publish(CindyUiState.Idle)
    }

    private fun send(request: CindyRequest, token: String) {
        lastToken = token
        lastRequest = request
        execute(token, request)
    }

    private fun execute(token: String, request: CindyRequest) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            publish(CindyUiState.Thinking)
            try {
                val result = when (request) {
                    is CindyRequest.Feedback -> repository.requestFeedback(token, request.payload)
                    is CindyRequest.Tip -> repository.requestTip(token, request.payload)
                }
                result.fold(
                    onSuccess = { data ->
                        publish(
                            CindyUiState.Speaking(
                                feedback = data.feedback,
                                interactionId = data.interactionId
                            )
                        )
                    },
                    onFailure = { error ->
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

    private fun publish(state: CindyUiState) {
        _uiState.value = state
        val detail = when (state) {
            is CindyUiState.Speaking ->
                "emotion=${state.feedback.emotionState} interaction=${state.interactionId}"
            is CindyUiState.Error -> "mensagem=${state.message}"
            else -> "-"
        }
        Log.d("CindyAI", "estado=${state::class.simpleName} $detail")
    }
}
