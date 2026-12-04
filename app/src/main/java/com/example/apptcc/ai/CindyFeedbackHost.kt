package com.example.apptcc.ai

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.apptcc.ui.game.GameApi

@Composable
fun CindyFeedbackHost(
    requestKey: String?,
    token: String?,
    childId: String?,
    activityType: String,
    score: Int,
    maxScore: Int,
    errorsCount: Int,
    timeSpentSeconds: Int = 0,
    showDialog: Boolean = true,
    viewModel: EducationalFeedbackViewModel = viewModel()
) {
    val context = LocalContext.current
    remember(viewModel, context) {
        viewModel.bindCacheContext(context)
        true
    }
    val activeChildId = childId?.trim()?.takeIf { it.isNotEmpty() }
        ?: GameApi.child?.id?.trim()
    var lastDispatchedKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(requestKey, token, activeChildId) {
        if (
            requestKey != null &&
            requestKey != lastDispatchedKey &&
            !activeChildId.isNullOrBlank() &&
            maxScore > 0
        ) {
            lastDispatchedKey = requestKey
            viewModel.requestFeedback(
                token = token.orEmpty(),
                childId = activeChildId,
                activityType = activityType,
                score = score,
                maxScore = maxScore,
                errorsCount = errorsCount,
                timeSpentSeconds = timeSpentSeconds
            )
        }
    }

    if (!showDialog) return

    val uiState by viewModel.uiState.collectAsState()
    val animationState by viewModel.animationState.collectAsState()
    val agentState by viewModel.agentState.collectAsState()
    val voiceState by viewModel.voiceState.collectAsState()
    val isAudioPlaying by viewModel.isAudioPlaying.collectAsState()
    val isAudioLoading by viewModel.isAudioLoading.collectAsState()
    val voiceEnabled by viewModel.voiceEnabled.collectAsState()

    CindyFeedbackDialog(
        uiState = uiState,
        onRetry = viewModel::retry,
        onDismiss = viewModel::dismiss,
        animationState = animationState,
        agentState = agentState,
        voiceState = voiceState,
        isBase64Playing = isAudioPlaying,
        voiceEnabled = voiceEnabled,
        onAutoPlayVoice = { interactionId, text ->
            viewModel.ensureAutoVoicePlayed(context, interactionId, text)
        },
        onReplayVoice = {
            viewModel.replayAudio(context)
        },
        onToggleVoiceEnabled = { currentText ->
            viewModel.toggleVoiceEnabled(context, currentText)
        },
        onPlayOrStopVoice = { text ->
            viewModel.togglePlayOrStopVoice(context, text)
        },
        onStopVoice = viewModel::stopVoice,
        isAudioLoading = isAudioLoading
    )
}
