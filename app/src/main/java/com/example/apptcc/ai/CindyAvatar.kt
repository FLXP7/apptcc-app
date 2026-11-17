package com.example.apptcc.ai

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.example.apptcc.ui.theme.GameColors

@Composable
fun CindyAvatar(
    emotion: CindyEmotion,
    modifier: Modifier = Modifier,
    thinking: Boolean = false,
    speaking: Boolean = false,
    size: Dp = 84.dp
) {
    val transition = rememberInfiniteTransition(label = "cindyAvatar")
    val animating = thinking || speaking
    val pulse by transition.animateFloat(
        initialValue = if (animating) 0.95f else 1f,
        targetValue = if (speaking) 1.09f else if (thinking) 1.07f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (speaking) 380 else 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cindyAvatarPulse"
    )
    val borderColor = if (speaking) GameColors.Green else GameColors.Purple

    Box(
        modifier = modifier
            .size(size)
            .scale(pulse)
            .background(
                brush = Brush.radialGradient(listOf(GameColors.Solar, GameColors.Lilac)),
                shape = CircleShape
            )
            .border(3.dp, borderColor, CircleShape)
            .semantics {
                contentDescription = if (speaking) {
                    "${emotion.avatarDescription}, falando"
                } else {
                    emotion.avatarDescription
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(text = emotion.face, fontSize = (size.value * 0.48f).sp, fontWeight = FontWeight.Bold)
    }
}

val CindyEmotion.face: String
    get() = when (this) {
        CindyEmotion.HAPPY -> "\uD83D\uDE0A"
        CindyEmotion.EXCITED -> "\uD83E\uDD29"
        CindyEmotion.PROUD -> "\uD83E\uDD73"
        CindyEmotion.THINKING -> "\uD83D\uDC40"
        CindyEmotion.SUPPORTIVE -> "\uD83E\uDD17"
        CindyEmotion.CELEBRATING -> "\uD83C\uDF89"
    }

val CindyEmotion.avatarDescription: String
    get() = when (this) {
        CindyEmotion.HAPPY -> "Cindy sorrindo"
        CindyEmotion.EXCITED -> "Cindy muito animada"
        CindyEmotion.PROUD -> "Cindy orgulhosa da conquista"
        CindyEmotion.THINKING -> "Cindy pensando"
        CindyEmotion.SUPPORTIVE -> "Cindy dando um abraço de apoio"
        CindyEmotion.CELEBRATING -> "Cindy comemorando"
    }
