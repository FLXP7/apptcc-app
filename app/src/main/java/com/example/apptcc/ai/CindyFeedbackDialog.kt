package com.example.apptcc.ai

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.BricolageGrotesqueFontFamily
import com.example.apptcc.ui.theme.ComicNeeFontFamily
import com.example.apptcc.ui.theme.GameColors

@Composable
fun CindyFeedbackDialog(
    uiState: CindyUiState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    if (uiState is CindyUiState.Idle) return

    Dialog(onDismissRequest = onDismiss) {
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
                    is CindyUiState.Speaking -> CindySpeakingContent(state, onDismiss)
                    is CindyUiState.Error -> CindyErrorContent(state, onRetry, onDismiss)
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
    onDismiss: () -> Unit
) {
    val feedback = state.feedback
    val emotion = state.emotion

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
            CindyAvatar(emotion = emotion)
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
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Cindy",
                        color = GameColors.PurpleDepth,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = feedback.cindyMessage,
                        color = GameColors.Ink,
                        fontFamily = ComicNeeFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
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
private fun CindyAvatar(
    emotion: CindyEmotion,
    modifier: Modifier = Modifier,
    thinking: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "cindyAvatar")
    val pulse by transition.animateFloat(
        initialValue = if (thinking) 0.94f else 1f,
        targetValue = if (thinking) 1.07f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cindyAvatarPulse"
    )

    Box(
        modifier = modifier
            .size(84.dp)
            .scale(pulse)
            .background(
                brush = Brush.radialGradient(listOf(GameColors.Solar, GameColors.Lilac)),
                shape = CircleShape
            )
            .border(3.dp, GameColors.Purple, CircleShape)
            .semantics { contentDescription = emotion.avatarDescription },
        contentAlignment = Alignment.Center
    ) {
        Text(text = emotion.face, fontSize = 40.sp)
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

private val CindyEmotion.face: String
    get() = when (this) {
        CindyEmotion.HAPPY -> "\uD83D\uDE0A"
        CindyEmotion.EXCITED -> "\uD83E\uDD29"
        CindyEmotion.PROUD -> "\uD83E\uDD73"
        CindyEmotion.THINKING -> "\uD83D\uDC40"
        CindyEmotion.SUPPORTIVE -> "\uD83E\uDD17"
        CindyEmotion.CELEBRATING -> "\uD83C\uDF89"
    }

private val CindyEmotion.avatarDescription: String
    get() = when (this) {
        CindyEmotion.HAPPY -> "Cindy sorrindo"
        CindyEmotion.EXCITED -> "Cindy muito animada"
        CindyEmotion.PROUD -> "Cindy orgulhosa da conquista"
        CindyEmotion.THINKING -> "Cindy pensando"
        CindyEmotion.SUPPORTIVE -> "Cindy dando um abraço de apoio"
        CindyEmotion.CELEBRATING -> "Cindy comemorando"
    }
