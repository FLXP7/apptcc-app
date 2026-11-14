package com.example.apptcc.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ParentInsightsUiState {
    data object Idle : ParentInsightsUiState
    data object Loading : ParentInsightsUiState
    data class Success(
        val childId: String,
        val weeksAgo: Int,
        val data: ParentInsightsDataDto
    ) : ParentInsightsUiState
    data class Error(
        val message: String,
        val isRetryable: Boolean = true
    ) : ParentInsightsUiState
}

class ParentInsightsViewModel internal constructor(
    private val repository: ParentInsightsRepository,
    private val scopeOverride: CoroutineScope?
) : ViewModel() {

    constructor() : this(DefaultParentInsightsRepository(), null)

    private val _uiState = MutableStateFlow<ParentInsightsUiState>(ParentInsightsUiState.Idle)
    val uiState: StateFlow<ParentInsightsUiState> = _uiState.asStateFlow()

    private val scope: CoroutineScope
        get() = scopeOverride ?: viewModelScope

    private var activeJob: Job? = null
    private var activeUnlocked = false
    private var activeContextKey: String? = null
    private var lastToken: String? = null
    private var lastRequest: ParentInsightsRequest? = null
    private var lastWeeksAgo: Int = 0

    fun syncContext(unlocked: Boolean, childId: String?, weeksAgo: Int) {
        val nextKey = if (unlocked && !childId.isNullOrBlank()) "$childId:$weeksAgo" else null
        if (activeUnlocked == unlocked && activeContextKey == nextKey) return
        activeUnlocked = unlocked
        activeContextKey = nextKey
        if (nextKey == null || _uiState.value !is ParentInsightsUiState.Idle) {
            activeJob?.cancel()
            lastRequest = null
            publish(ParentInsightsUiState.Idle)
        }
    }

    fun requestInsights(token: String?, request: ParentInsightsRequest, weeksAgo: Int) {
        if (request.childId.isBlank() || request.progressHistory.isEmpty()) {
            publish(
                ParentInsightsUiState.Error(
                    message = "Ainda não há dados carregados para gerar a análise.",
                    isRetryable = false
                )
            )
            return
        }
        val normalizedToken = token?.trim().orEmpty()
        if (normalizedToken.isBlank()) {
            publish(
                ParentInsightsUiState.Error(
                    message = "Sua sessão expirou. Entre novamente para gerar a análise.",
                    isRetryable = false
                )
            )
            return
        }
        if (_uiState.value is ParentInsightsUiState.Loading) return

        val expectedKey = "${request.childId}:$weeksAgo"
        activeUnlocked = true
        activeContextKey = expectedKey
        lastToken = normalizedToken
        lastRequest = request
        lastWeeksAgo = weeksAgo
        execute(normalizedToken, request, weeksAgo, expectedKey)
    }

    fun retry() {
        val token = lastToken ?: return
        val request = lastRequest ?: return
        val expectedKey = "${request.childId}:$lastWeeksAgo"
        if (!activeUnlocked || activeContextKey != expectedKey) return
        if (_uiState.value is ParentInsightsUiState.Loading) return
        logCindyDebug("tentando novamente a analise dos pais")
        execute(token, request, lastWeeksAgo, expectedKey)
    }

    private fun execute(
        token: String,
        request: ParentInsightsRequest,
        weeksAgo: Int,
        expectedKey: String
    ) {
        activeJob?.cancel()
        activeJob = scope.launch {
            publish(ParentInsightsUiState.Loading)
            try {
                val result = repository.requestInsights(token, request)
                if (!activeUnlocked || activeContextKey != expectedKey) return@launch
                result.fold(
                    onSuccess = { data ->
                        publish(
                            ParentInsightsUiState.Success(
                                childId = request.childId,
                                weeksAgo = weeksAgo,
                                data = data
                            )
                        )
                    },
                    onFailure = { error ->
                        publish(
                            ParentInsightsUiState.Error(
                                message = error.message
                                    ?: "Não foi possível gerar o relatório pedagógico.",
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

    private fun publish(state: ParentInsightsUiState) {
        _uiState.value = state
        val detail = when (state) {
            is ParentInsightsUiState.Success -> "score=${state.data.insights.engagementScore}"
            is ParentInsightsUiState.Error -> "mensagem=${state.message}"
            else -> "-"
        }
        logCindyDebug("parentInsights=${state::class.simpleName} $detail")
    }
}
