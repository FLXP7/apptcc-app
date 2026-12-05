package com.example.apptcc.ai

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.GameColors
import com.example.apptcc.ui.theme.LudikoBorders
import com.example.apptcc.ui.theme.LudikoCindyAccent
import com.example.apptcc.ui.theme.LudikoCindyAccentDeep
import com.example.apptcc.ui.theme.LudikoCindyBadgeBg
import com.example.apptcc.ui.theme.LudikoCindyBadgeBorder
import com.example.apptcc.ui.theme.LudikoCindyBadgeInk
import com.example.apptcc.ui.theme.LudikoCindyBorder
import com.example.apptcc.ui.theme.LudikoCindyInk
import com.example.apptcc.ui.theme.LudikoCindyTipBg
import com.example.apptcc.ui.theme.LudikoCindyTipBorder
import com.example.apptcc.ui.theme.LudikoCindyTipInk
import com.example.apptcc.ui.theme.LudikoCindyTitle
import com.example.apptcc.ui.theme.LudikoElevation
import com.example.apptcc.ui.theme.LudikoErrorDeep
import com.example.apptcc.ui.theme.LudikoPillShape
import com.example.apptcc.ui.theme.LudikoRadius
import com.example.apptcc.ui.theme.LudikoSurface
import kotlinx.coroutines.delay

private const val COLD_START_HINT_DELAY_MS = 6_000L

private val DialogCardShape = RoundedCornerShape(LudikoRadius.Modal)
private val PillShape = LudikoPillShape
private val TipCardShape = RoundedCornerShape(LudikoRadius.Button)
private val PrimaryActionShape = RoundedCornerShape(LudikoRadius.Button)
private val ErrorActionShape = RoundedCornerShape(LudikoRadius.Input)
private val ThinkingDotsSpec = infiniteRepeatable<Float>(tween(1200, easing = FastOutSlowInEasing))

@Composable
fun CindyFeedbackDialog(
    uiState: CindyUiState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    animationState: CindyAnimationState = CindyAnimationState(),
    agentState: CindyAgentState = CindyAgentState.Idle,
    voiceState: CindyVoiceState = CindyVoiceState.Idle,
    isBase64Playing: Boolean = false,
    voiceEnabled: Boolean = true,
    onAutoPlayVoice: (String, String) -> Unit = { _, _ -> },
    onReplayVoice: () -> Unit = {},
    onToggleVoiceEnabled: (String?) -> Unit = {},
    onPlayOrStopVoice: (String) -> Unit = {},
    onStopVoice: () -> Unit = {},
    isAudioLoading: Boolean = false
) {
    if (uiState is CindyUiState.Idle) return

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                onStopVoice()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onStopVoice()
        }
    }

    Dialog(
        onDismissRequest = {
            onStopVoice()
            onDismiss()
        },
        properties = DialogProperties(
            dismissOnClickOutside = uiState !is CindyUiState.Thinking
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            shape = DialogCardShape,
            border = BorderStroke(LudikoBorders.Emphasis, LudikoCindyBorder),
            colors = CardDefaults.cardColors(containerColor = LudikoSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = LudikoElevation.Modal)
        ) {
            AnimatedContent(
                targetState = uiState,
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(tween(240), initialScale = 0.94f)) togetherWith
                        fadeOut(tween(140))
                },
                label = "cindyState"
            ) { state ->
                when (state) {
                    is CindyUiState.Speaking -> CindySpeakingContent(
                        state = state,
                        animationState = animationState,
                        agentState = agentState,
                        voiceState = voiceState,
                        isBase64Playing = isBase64Playing,
                        isAudioLoading = isAudioLoading,
                        voiceEnabled = voiceEnabled,
                        onAutoPlayVoice = onAutoPlayVoice,
                        onReplayVoice = onReplayVoice,
                        onToggleVoiceEnabled = onToggleVoiceEnabled,
                        onPlayOrStopVoice = onPlayOrStopVoice,
                        onDismiss = {
                            onStopVoice()
                            onDismiss()
                        }
                    )
                    is CindyUiState.Error -> CindyErrorContent(state, onRetry) {
                        onStopVoice()
                        onDismiss()
                    }
                    CindyUiState.Thinking -> CindyThinkingContent()
                    CindyUiState.Idle -> Unit
                }
            }
        }
    }
}

@Composable
private fun CindySpeakingContent(
    state: CindyUiState.Speaking,
    animationState: CindyAnimationState,
    agentState: CindyAgentState,
    voiceState: CindyVoiceState,
    isBase64Playing: Boolean,
    isAudioLoading: Boolean,
    voiceEnabled: Boolean,
    onAutoPlayVoice: (String, String) -> Unit,
    onReplayVoice: () -> Unit,
    onToggleVoiceEnabled: (String?) -> Unit,
    onPlayOrStopVoice: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val feedback = state.feedback
    val emotion = state.emotion
    val hasCachedAudio = !state.audioBase64.isNullOrBlank() || !state.audioHash.isNullOrBlank()
    val isSpeaking =
        animationState.activity == CindyActivity.SPEAKING ||
            agentState == CindyAgentState.Speaking ||
            isBase64Playing ||
            voiceState is CindyVoiceState.Playing
    val currentActivity = if (isSpeaking) CindyActivity.SPEAKING else CindyActivity.IDLE
    val spokenText = remember(feedback.cindyMessage) {
        feedback.cindyMessage.trim()
    }

    LaunchedEffect(state.interactionId) {
        if (hasCachedAudio || spokenText.isNotBlank()) {
            onAutoPlayVoice(state.interactionId, spokenText)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CindyAvatar(
                emotion = emotion,
                activity = currentActivity,
                size = 92.dp
            )
            CindySpeechBubble(
                message = feedback.cindyMessage,
                activity = currentActivity,
                modifier = Modifier.weight(1f),
                headerContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Cindy",
                            color = LudikoCindyTitle,
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                        if (hasCachedAudio || spokenText.isNotBlank()) {
                            CindyVoiceControls(
                                voiceState = voiceState,
                                isSpeaking = isSpeaking,
                                isAudioLoading = isAudioLoading,
                                hasCachedAudio = hasCachedAudio,
                                voiceEnabled = voiceEnabled,
                                onToggleVoiceEnabled = { onToggleVoiceEnabled(spokenText) },
                                onPlayOrStopVoice = {
                                    if (hasCachedAudio) {
                                        onReplayVoice()
                                    } else {
                                        onPlayOrStopVoice(spokenText)
                                    }
                                }
                            )
                        }
                    }
                },
                footerContent = {
                    if (voiceState is CindyVoiceState.Error) {
                        Text(
                            text = voiceState.message,
                            color = LudikoErrorDeep,
                            fontFamily = Baloo2FontFamily,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            )
        }

        Surface(
            color = LudikoCindyBadgeBg,
            border = BorderStroke(LudikoBorders.Tactile, LudikoCindyBadgeBorder),
            shape = PillShape
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = LudikoCindyBadgeInk,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = feedback.encouragementBadge,
                    color = LudikoCindyBadgeInk,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            CindyStars(starsEarned = feedback.starsEarned)
        }

        Surface(
            color = LudikoCindyTipBg,
            border = BorderStroke(LudikoBorders.Tactile, LudikoCindyTipBorder),
            shape = TipCardShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = LudikoCindyTipInk,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = feedback.nextStepTip,
                    color = LudikoCindyTipInk,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    lineHeight = 20.sp
                )
            }
        }

        Button(
            onClick = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = PrimaryActionShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = LudikoCindyAccent,
                contentColor = LudikoSurface
            )
        ) {
            Text(
                text = "Continuar aventura!",
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }
    }
}

@Composable
private fun CindyThinkingContent() {
    var showColdStartHint by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(COLD_START_HINT_DELAY_MS)
        showColdStartHint = true
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CindyAvatar(
            emotion = CindyEmotion.THINKING,
            activity = CindyActivity.THINKING,
            size = 104.dp
        )

        Text(
            text = "Cindy está pensando...",
            color = GameColors.Ink,
            fontFamily = Baloo2FontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            textAlign = TextAlign.Center
        )

        Text(
            text = if (showColdStartHint) {
                "A Cindy está acordando o servidor mágico... só mais um segundinho!"
            } else {
                "Ela está preparando uma dica mágica sobre a sua conquista."
            },
            color = GameColors.Muted,
            fontFamily = Baloo2FontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )

        CindyThinkingDots()

        CircularProgressIndicator(
            color = GameColors.Purple,
            strokeWidth = 4.dp,
            modifier = Modifier.size(30.dp)
        )
    }
}

@Composable
private fun CindyThinkingDots() {
    val dotTransition = rememberInfiniteTransition(label = "cindyDots")
    val dotPhaseState = dotTransition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = ThinkingDotsSpec,
        label = "cindyDotsPhase"
    )
    Canvas(
        modifier = Modifier
            .width(42.dp)
            .height(10.dp)
    ) {
        val radius = 5.dp.toPx()
        val spacing = 16.dp.toPx()
        val cy = size.height * 0.5f
        val phase = dotPhaseState.value
        for (index in 0 until 3) {
            drawCircle(
                color = if (phase >= index) GameColors.Purple else GameColors.Lilac,
                radius = radius,
                center = Offset(radius + index * spacing, cy)
            )
        }
    }
}

@Composable
private fun CindyErrorContent(
    state: CindyUiState.Error,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CindyAvatar(
            emotion = CindyEmotion.SUPPORTIVE,
            activity = CindyActivity.IDLE,
            size = 92.dp
        )

        Text(
            text = "Quase lá!",
            color = GameColors.OrangeDepth,
            fontFamily = Baloo2FontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            textAlign = TextAlign.Center
        )

        Text(
            text = state.message,
            color = GameColors.Muted,
            fontFamily = Baloo2FontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = ErrorActionShape
            ) {
                Text(
                    text = "Fechar",
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.Bold
                )
            }

            if (state.isRetryable) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = ErrorActionShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LudikoCindyAccent,
                        contentColor = LudikoSurface
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Tentar",
                        modifier = Modifier.padding(start = 6.dp),
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CindyStars(starsEarned: Int) {
    val filledStars = starsEarned.coerceIn(1, 5)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (star in 1..5) {
            val filled = star <= filledStars
            Icon(
                imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = null,
                tint = if (filled) GameColors.Orange else GameColors.Lilac,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun CindyVoiceControls(
    voiceState: CindyVoiceState,
    isSpeaking: Boolean,
    isAudioLoading: Boolean,
    hasCachedAudio: Boolean,
    voiceEnabled: Boolean,
    onToggleVoiceEnabled: () -> Unit,
    onPlayOrStopVoice: () -> Unit
) {
    val isLoading = voiceState is CindyVoiceState.Loading || isAudioLoading
    val isActive = isLoading || isSpeaking

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onPlayOrStopVoice,
            color = if (isActive) LudikoCindyAccent else LudikoSurface,
            border = BorderStroke(LudikoBorders.Standard, LudikoCindyBorder),
            shape = PillShape,
            modifier = Modifier.heightIn(min = 36.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                when {
                    isLoading -> {
                        CircularProgressIndicator(
                            color = LudikoSurface,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Voz...",
                            color = LudikoSurface,
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    isSpeaking -> {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Parar voz da Cindy",
                            tint = LudikoSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Parar",
                            color = LudikoSurface,
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    hasCachedAudio -> {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = "Ouvir novamente a Cindy",
                            tint = LudikoCindyAccentDeep,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Ouvir novamente",
                            color = LudikoCindyAccentDeep,
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Ouvir Cindy",
                            tint = LudikoCindyAccentDeep,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Ouvir",
                            color = LudikoCindyAccentDeep,
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        Surface(
            onClick = onToggleVoiceEnabled,
            color = if (voiceEnabled) GameColors.Lilac else LudikoSurface,
            border = BorderStroke(LudikoBorders.Standard, LudikoCindyBorder),
            shape = CircleShape,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (voiceEnabled) {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    },
                    contentDescription = if (voiceEnabled) {
                        "Desativar voz automática"
                    } else {
                        "Ativar voz automática"
                    },
                    tint = if (voiceEnabled) GameColors.PurpleDepth else GameColors.Muted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
