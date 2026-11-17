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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.BricolageGrotesqueFontFamily
import com.example.apptcc.ui.theme.ComicNeeFontFamily
import com.example.apptcc.ui.theme.GameColors

@Composable
fun CindyFeedbackDialog(
    uiState: CindyUiState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    agentState: CindyAgentState = CindyAgentState.Idle,
    voiceState: CindyVoiceState = CindyVoiceState.Idle,
    isBase64Playing: Boolean = false,
    voiceEnabled: Boolean = true,
    onAutoPlayVoice: (String, String) -> Unit = { _, _ -> },
    onReplayVoice: () -> Unit = {},
    onToggleVoiceEnabled: (String?) -> Unit = {},
    onPlayOrStopVoice: (String) -> Unit = {},
    onStopVoice: () -> Unit = {}
) {
    if (uiState is CindyUiState.Idle) return

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                onStopVoice()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onStopVoice()
        }
    }

    Dialog(onDismissRequest = {
        onStopVoice()
        onDismiss()
    }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            shape = RoundedCornerShape(30.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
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
                        agentState = agentState,
                        voiceState = voiceState,
                        isBase64Playing = isBase64Playing,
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
    agentState: CindyAgentState,
    voiceState: CindyVoiceState,
    isBase64Playing: Boolean,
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
        agentState == CindyAgentState.Speaking ||
            isBase64Playing ||
            voiceState is CindyVoiceState.Playing
    val spokenText = remember(feedback.cindyMessage, feedback.nextStepTip) {
        listOf(feedback.cindyMessage, feedback.nextStepTip)
            .filter { it.isNotBlank() }
            .joinToString(". ")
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
            CindyAvatar(emotion = emotion, speaking = isSpeaking)
            Surface(
                modifier = Modifier.weight(1f),
                color = GameColors.LilacSurface,
                shape = RoundedCornerShape(
                    topStart = 6.dp,
                    topEnd = 22.dp,
                    bottomEnd = 22.dp,
                    bottomStart = 22.dp
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isSpeaking) "Cindy · Falando" else "Cindy",
                            color = GameColors.PurpleDepth,
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        if (hasCachedAudio || spokenText.isNotBlank()) {
                            CindyVoiceControls(
                                voiceState = voiceState,
                                isSpeaking = isSpeaking,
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
                    Text(
                        text = feedback.cindyMessage,
                        color = GameColors.Ink,
                        fontFamily = ComicNeeFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    if (voiceState is CindyVoiceState.Error) {
                        Text(
                            text = voiceState.message,
                            color = GameColors.OrangeDepth,
                            fontFamily = BricolageGrotesqueFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        Surface(
            color = GameColors.Solar,
            shape = RoundedCornerShape(50)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = GameColors.OrangeDepth,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = feedback.encouragementBadge,
                    color = GameColors.Ink,
                    fontFamily = BricolageGrotesqueFontFamily,
                    fontWeight = FontWeight.Bold,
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
            color = GameColors.Mint,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = GameColors.GreenDepth,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = feedback.nextStepTip,
                    color = GameColors.Ink,
                    fontFamily = ComicNeeFontFamily,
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
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = GameColors.Purple,
                contentColor = Color.White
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
    val dotTransition = rememberInfiniteTransition(label = "cindyDots")
    val dotPhase by dotTransition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing)),
        label = "cindyDotsPhase"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CindyAvatar(emotion = CindyEmotion.THINKING, thinking = true)

        Text(
            text = "Cindy está pensando...",
            color = GameColors.Ink,
            fontFamily = Baloo2FontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Ela está preparando uma dica mágica sobre a sua conquista.",
            color = GameColors.Muted,
            fontFamily = ComicNeeFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (index in 0 until 3) {
                val active = dotPhase >= index
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(
                            if (active) GameColors.Purple else GameColors.Lilac,
                            CircleShape
                        )
                )
            }
        }

        CircularProgressIndicator(
            color = GameColors.Purple,
            strokeWidth = 4.dp,
            modifier = Modifier.size(30.dp)
        )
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
        CindyAvatar(emotion = CindyEmotion.SUPPORTIVE)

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
            fontFamily = ComicNeeFontFamily,
            fontWeight = FontWeight.Bold,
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
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "Fechar",
                    fontFamily = ComicNeeFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }

            if (state.isRetryable) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GameColors.Purple,
                        contentColor = Color.White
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
                        fontFamily = ComicNeeFontFamily,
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
    hasCachedAudio: Boolean,
    voiceEnabled: Boolean,
    onToggleVoiceEnabled: () -> Unit,
    onPlayOrStopVoice: () -> Unit
) {
    val isLoading = voiceState is CindyVoiceState.Loading
    val isActive = isLoading || isSpeaking

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onPlayOrStopVoice,
            color = if (isActive) GameColors.Purple else Color.White,
            shape = RoundedCornerShape(50),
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
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Voz...",
                            color = Color.White,
                            fontFamily = BricolageGrotesqueFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    isSpeaking -> {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Parar voz da Cindy",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Parar",
                            color = Color.White,
                            fontFamily = BricolageGrotesqueFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    hasCachedAudio -> {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = "Ouvir novamente a Cindy",
                            tint = GameColors.PurpleDepth,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Ouvir novamente",
                            color = GameColors.PurpleDepth,
                            fontFamily = BricolageGrotesqueFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Ouvir Cindy",
                            tint = GameColors.PurpleDepth,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Ouvir",
                            color = GameColors.PurpleDepth,
                            fontFamily = BricolageGrotesqueFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        Surface(
            onClick = onToggleVoiceEnabled,
            color = if (voiceEnabled) GameColors.Lilac else Color.White,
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
