package com.example.apptcc.ai

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel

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
    viewModel: EducationalFeedbackViewModel = viewModel()
) {
    LaunchedEffect(requestKey, token, childId) {
        if (
            requestKey != null &&
            !token.isNullOrBlank() &&
            !childId.isNullOrBlank() &&
            maxScore > 0
        ) {
            viewModel.requestFeedback(
                token = token,
                childId = childId,
                activityType = activityType,
                score = score,
                maxScore = maxScore,
                errorsCount = errorsCount,
                timeSpentSeconds = timeSpentSeconds
            )
        }
    }

    val uiState by viewModel.uiState.collectAsState()

    CindyFeedbackDialog(
        uiState = uiState,
        onRetry = viewModel::retry,
        onDismiss = viewModel::dismiss
    )
}
