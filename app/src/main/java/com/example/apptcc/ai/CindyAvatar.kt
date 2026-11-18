package com.example.apptcc.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateValue
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.ui.theme.BricolageGrotesqueFontFamily
import com.example.apptcc.ui.theme.ComicNeeFontFamily
import com.example.apptcc.ui.theme.GameColors
import kotlin.math.cos
import kotlin.math.sin

private data class CindyPalette(
    val helmetPrimary: Color,
    val helmetSecondary: Color,
    val visorGlow: Color,
    val auraColor: Color,
    val cheekColor: Color
)

@Composable
fun CindyAvatar(
    emotion: CindyEmotion,
    activity: CindyActivity = CindyActivity.IDLE,
    modifier: Modifier = Modifier,
    size: Dp = 92.dp
) {
    val palette = resolveCindyPalette(emotion)
    val stateTransition = updateTransition(
        targetState = Pair(emotion, activity),
        label = "cindyVisualTransition"
    )
    val helmetColor by stateTransition.animateColor(
        transitionSpec = { tween(durationMillis = 280) },
        label = "cindyHelmetColor"
    ) { (targetEmotion, _) ->
        resolveCindyPalette(targetEmotion).helmetPrimary
    }
    val visorGlowColor by stateTransition.animateColor(
        transitionSpec = { tween(durationMillis = 260) },
        label = "cindyVisorGlow"
    ) { (targetEmotion, _) ->
        resolveCindyPalette(targetEmotion).visorGlow
    }
    val auraTint by stateTransition.animateColor(
        transitionSpec = { tween(durationMillis = 260) },
        label = "cindyAuraTint"
    ) { (targetEmotion, targetActivity) ->
        when (targetActivity) {
            CindyActivity.SPEAKING -> Color(0xFF22C55E)
            CindyActivity.THINKING -> Color(0xFF7C3AED)
            CindyActivity.IDLE -> resolveCindyPalette(targetEmotion).auraColor
        }
    }

    val speakingWeight by animateFloatAsState(
        targetValue = if (activity == CindyActivity.SPEAKING) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "cindySpeakingWeight"
    )
    val thinkingWeight by animateFloatAsState(
        targetValue = if (activity == CindyActivity.THINKING) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "cindyThinkingWeight"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "cindyLoopTransition")

    val idleOffsetY by infiniteTransition.animateValue(
        initialValue = 0.dp,
        targetValue = (-8).dp,
        typeConverter = Dp.VectorConverter,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cindyIdleOffsetY"
    )
    val idleScale by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cindyIdleScale"
    )
    val speakingScale by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.075f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 210, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cindySpeakingScale"
    )
    val speakingTilt by infiniteTransition.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cindySpeakingTilt"
    )
    val mouthWave by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 175, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cindyMouthWave"
    )
    val thinkingOrbitDegrees by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cindyThinkingOrbit"
    )
    val thinkingPulse by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cindyThinkingPulse"
    )

    val density = LocalDensity.current
    val idleOffsetPx = with(density) { idleOffsetY.toPx() }
    val emotionBoost = when (emotion) {
        CindyEmotion.EXCITED, CindyEmotion.CELEBRATING -> 1.02f
        else -> 1f
    }

    val effectiveScale = when (activity) {
        CindyActivity.SPEAKING -> speakingScale * emotionBoost
        CindyActivity.THINKING -> thinkingPulse
        CindyActivity.IDLE -> idleScale * emotionBoost
    }
    val effectiveTranslationY = when (activity) {
        CindyActivity.IDLE -> idleOffsetPx
        CindyActivity.THINKING -> idleOffsetPx * 0.45f
        CindyActivity.SPEAKING -> idleOffsetPx * 0.2f
    }
    val effectiveRotation = speakingTilt * speakingWeight

    val accessibilityLabel = buildString {
        append(emotion.avatarDescription)
        when (activity) {
            CindyActivity.SPEAKING -> append(", falando")
            CindyActivity.THINKING -> append(", pensando")
            CindyActivity.IDLE -> Unit
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = effectiveTranslationY
                scaleX = effectiveScale
                scaleY = effectiveScale
                rotationZ = effectiveRotation
            }
            .semantics { contentDescription = accessibilityLabel },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCindyCharacter(
                emotion = emotion,
                activity = activity,
                helmetPrimary = helmetColor,
                helmetSecondary = palette.helmetSecondary,
                visorGlow = visorGlowColor,
                auraColor = auraTint,
                cheekColor = palette.cheekColor,
                speakingWeight = speakingWeight,
                thinkingWeight = thinkingWeight,
                mouthWave = mouthWave,
                orbitDegrees = thinkingOrbitDegrees
            )
        }
    }
}

@Composable
fun CindyAvatar(
    emotion: CindyEmotion,
    modifier: Modifier = Modifier,
    thinking: Boolean = false,
    speaking: Boolean = false,
    size: Dp = 84.dp
) {
    val resolvedActivity = when {
        speaking -> CindyActivity.SPEAKING
        thinking -> CindyActivity.THINKING
        else -> CindyActivity.IDLE
    }
    CindyAvatar(
        emotion = emotion,
        activity = resolvedActivity,
        modifier = modifier,
        size = size
    )
}

@Composable
fun CindySpeechBubble(
    message: String,
    activity: CindyActivity,
    modifier: Modifier = Modifier,
    headerContent: @Composable () -> Unit = {},
    footerContent: @Composable () -> Unit = {}
) {
    val isSpeaking = activity == CindyActivity.SPEAKING
    val bubbleScale by animateFloatAsState(
        targetValue = if (isSpeaking) 1.012f else 1f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "cindyBubbleScale"
    )
    val infiniteWave = rememberInfiniteTransition(label = "cindyVoiceIndicator")
    val barA by infiniteWave.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(220), RepeatMode.Reverse),
        label = "cindyVoiceBarA"
    )
    val barB by infiniteWave.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(180), RepeatMode.Reverse),
        label = "cindyVoiceBarB"
    )
    val barC by infiniteWave.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(250), RepeatMode.Reverse),
        label = "cindyVoiceBarC"
    )

    Surface(
        modifier = modifier.graphicsLayer {
            scaleX = bubbleScale
            scaleY = bubbleScale
        },
        color = GameColors.LilacSurface,
        border = BorderStroke(
            width = if (isSpeaking) 2.dp else 1.dp,
            color = if (isSpeaking) GameColors.Purple else Color(0xFFDDD6FE)
        ),
        shape = RoundedCornerShape(
            topStart = 8.dp,
            topEnd = 22.dp,
            bottomEnd = 22.dp,
            bottomStart = 22.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            headerContent()

            AnimatedVisibility(
                visible = isSpeaking,
                enter = fadeIn(tween(150)) + expandVertically(tween(150)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(120))
            ) {
                Surface(
                    color = Color(0xFFDCFCE7),
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.height(12.dp)
                        ) {
                            listOf(barA, barB, barC).forEach { factor ->
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height((12f * factor).dp)
                                        .background(Color(0xFF15803D), CircleShape)
                                )
                            }
                        }
                        Text(
                            text = "Cindy Falando...",
                            color = Color(0xFF15803D),
                            fontFamily = BricolageGrotesqueFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Text(
                text = message,
                color = GameColors.Ink,
                fontFamily = ComicNeeFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )

            footerContent()
        }
    }
}

private fun DrawScope.drawCindyCharacter(
    emotion: CindyEmotion,
    activity: CindyActivity,
    helmetPrimary: Color,
    helmetSecondary: Color,
    visorGlow: Color,
    auraColor: Color,
    cheekColor: Color,
    speakingWeight: Float,
    thinkingWeight: Float,
    mouthWave: Float,
    orbitDegrees: Float
) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.52f)
    val radius = minOf(w, h) * 0.46f

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                auraColor.copy(alpha = 0.28f + 0.16f * speakingWeight),
                auraColor.copy(alpha = 0.04f),
                Color.Transparent
            ),
            center = center,
            radius = radius * (1.12f + 0.10f * speakingWeight)
        ),
        radius = radius * (1.12f + 0.10f * speakingWeight),
        center = center
    )

    if (speakingWeight > 0.05f) {
        drawCircle(
            color = auraColor.copy(alpha = 0.42f * speakingWeight),
            radius = radius * (0.98f + 0.08f * mouthWave),
            center = center,
            style = Stroke(width = w * 0.028f)
        )
    }

    val antennaTop = Offset(w * 0.5f, h * 0.09f)
    val antennaBase = Offset(w * 0.5f, h * 0.22f)
    drawLine(
        color = Color(0xFF334155),
        start = antennaBase,
        end = antennaTop,
        strokeWidth = w * 0.042f,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = visorGlow,
        radius = w * (0.058f + 0.014f * speakingWeight),
        center = antennaTop
    )

    drawRoundRect(
        brush = Brush.verticalGradient(listOf(helmetPrimary, helmetSecondary)),
        topLeft = Offset(w * 0.15f, h * 0.17f),
        size = Size(w * 0.70f, h * 0.62f),
        cornerRadius = CornerRadius(w * 0.34f, w * 0.34f)
    )

    val earWidth = w * 0.09f
    val earHeight = h * 0.22f
    drawRoundRect(
        color = Color(0xFFCBD5E1),
        topLeft = Offset(w * 0.10f, h * 0.41f),
        size = Size(earWidth, earHeight),
        cornerRadius = CornerRadius(earWidth * 0.5f, earWidth * 0.5f)
    )
    drawRoundRect(
        color = Color(0xFFCBD5E1),
        topLeft = Offset(w * 0.81f, h * 0.41f),
        size = Size(earWidth, earHeight),
        cornerRadius = CornerRadius(earWidth * 0.5f, earWidth * 0.5f)
    )

    drawRoundRect(
        color = Color(0xFFF8FAFC),
        topLeft = Offset(w * 0.19f, h * 0.25f),
        size = Size(w * 0.62f, h * 0.54f),
        cornerRadius = CornerRadius(w * 0.25f, w * 0.25f)
    )
    drawRoundRect(
        color = Color(0xFF334155),
        topLeft = Offset(w * 0.19f, h * 0.25f),
        size = Size(w * 0.62f, h * 0.54f),
        cornerRadius = CornerRadius(w * 0.25f, w * 0.25f),
        style = Stroke(width = w * 0.026f)
    )

    val visorLeft = w * 0.25f
    val visorTop = h * 0.32f
    val visorWidth = w * 0.50f
    val visorHeight = h * 0.38f
    drawRoundRect(
        color = Color(0xFF162038),
        topLeft = Offset(visorLeft, visorTop),
        size = Size(visorWidth, visorHeight),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
    )

    drawEyesForEmotion(
        emotion = emotion,
        activity = activity,
        visorGlow = visorGlow,
        w = w,
        h = h
    )

    drawCircle(
        color = cheekColor.copy(alpha = 0.78f),
        radius = w * 0.042f,
        center = Offset(w * 0.32f, h * 0.56f)
    )
    drawCircle(
        color = cheekColor.copy(alpha = 0.78f),
        radius = w * 0.042f,
        center = Offset(w * 0.68f, h * 0.56f)
    )

    drawMouthForState(
        emotion = emotion,
        activity = activity,
        visorGlow = visorGlow,
        mouthWave = mouthWave,
        w = w,
        h = h
    )

    if (thinkingWeight > 0.05f || emotion == CindyEmotion.THINKING) {
        val alphaFactor = maxOf(thinkingWeight, if (emotion == CindyEmotion.THINKING) 0.75f else 0f)
        val orbitRadius = radius * 1.02f
        for (index in 0 until 3) {
            val angleRad = Math.toRadians((orbitDegrees + index * 120f).toDouble())
            val px = center.x + (orbitRadius * cos(angleRad)).toFloat()
            val py = center.y + (orbitRadius * 0.72f * sin(angleRad)).toFloat()
            drawCircle(
                color = visorGlow.copy(alpha = 0.85f * alphaFactor),
                radius = w * (0.032f + index * 0.006f),
                center = Offset(px, py)
            )
        }
    }

    if (emotion == CindyEmotion.CELEBRATING || emotion == CindyEmotion.EXCITED) {
        val sparkleColor = Color(0xFFFACC15)
        drawCircle(sparkleColor, radius = w * 0.028f, center = Offset(w * 0.14f, h * 0.22f))
        drawCircle(sparkleColor, radius = w * 0.024f, center = Offset(w * 0.86f, h * 0.20f))
    }
}

private fun DrawScope.drawEyesForEmotion(
    emotion: CindyEmotion,
    activity: CindyActivity,
    visorGlow: Color,
    w: Float,
    h: Float
) {
    val leftX = w * 0.39f
    val rightX = w * 0.61f
    val eyeY = if (emotion == CindyEmotion.THINKING || activity == CindyActivity.THINKING) {
        h * 0.43f
    } else {
        h * 0.46f
    }

    when (emotion) {
        CindyEmotion.HAPPY, CindyEmotion.PROUD, CindyEmotion.CELEBRATING, CindyEmotion.EXCITED -> {
            val arcWidth = w * 0.11f
            val arcHeight = h * 0.09f
            drawArc(
                color = visorGlow,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(leftX - arcWidth * 0.5f, eyeY - arcHeight * 0.4f),
                size = Size(arcWidth, arcHeight),
                style = Stroke(width = w * 0.036f, cap = StrokeCap.Round)
            )
            drawArc(
                color = visorGlow,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(rightX - arcWidth * 0.5f, eyeY - arcHeight * 0.4f),
                size = Size(arcWidth, arcHeight),
                style = Stroke(width = w * 0.036f, cap = StrokeCap.Round)
            )
        }
        CindyEmotion.THINKING -> {
            drawCircle(visorGlow, radius = w * 0.038f, center = Offset(leftX + w * 0.015f, eyeY - h * 0.015f))
            drawCircle(visorGlow, radius = w * 0.038f, center = Offset(rightX + w * 0.015f, eyeY - h * 0.015f))
        }
        CindyEmotion.NEUTRAL, CindyEmotion.SUPPORTIVE -> {
            drawCircle(visorGlow, radius = w * 0.038f, center = Offset(leftX, eyeY))
            drawCircle(visorGlow, radius = w * 0.038f, center = Offset(rightX, eyeY))
        }
    }
}

private fun DrawScope.drawMouthForState(
    emotion: CindyEmotion,
    activity: CindyActivity,
    visorGlow: Color,
    mouthWave: Float,
    w: Float,
    h: Float
) {
    if (activity == CindyActivity.SPEAKING) {
        val mouthWidth = w * 0.16f
        val mouthHeight = h * (0.045f + 0.065f * mouthWave)
        drawRoundRect(
            color = visorGlow,
            topLeft = Offset(w * 0.5f - mouthWidth * 0.5f, h * 0.56f - mouthHeight * 0.35f),
            size = Size(mouthWidth, mouthHeight),
            cornerRadius = CornerRadius(mouthWidth * 0.5f, mouthWidth * 0.5f)
        )
        return
    }

    if (emotion == CindyEmotion.THINKING || activity == CindyActivity.THINKING) {
        drawCircle(
            color = visorGlow,
            radius = w * 0.026f,
            center = Offset(w * 0.52f, h * 0.58f),
            style = Stroke(width = w * 0.025f)
        )
        return
    }

    val smileWidth = if (emotion == CindyEmotion.NEUTRAL) w * 0.12f else w * 0.16f
    val smileHeight = if (emotion == CindyEmotion.NEUTRAL) h * 0.05f else h * 0.08f
    drawArc(
        color = visorGlow,
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(w * 0.5f - smileWidth * 0.5f, h * 0.53f),
        size = Size(smileWidth, smileHeight),
        style = Stroke(width = w * 0.032f, cap = StrokeCap.Round)
    )
}

private fun resolveCindyPalette(emotion: CindyEmotion): CindyPalette = when (emotion) {
    CindyEmotion.HAPPY, CindyEmotion.PROUD -> CindyPalette(
        helmetPrimary = Color(0xFFFF7A2F),
        helmetSecondary = Color(0xFFF97316),
        visorGlow = Color(0xFF2EE59D),
        auraColor = Color(0xFFA78BFA),
        cheekColor = Color(0xFFFF7EB6)
    )
    CindyEmotion.EXCITED, CindyEmotion.CELEBRATING -> CindyPalette(
        helmetPrimary = Color(0xFFFF8C1A),
        helmetSecondary = Color(0xFFEC4899),
        visorGlow = Color(0xFF38BDF8),
        auraColor = Color(0xFFFACC15),
        cheekColor = Color(0xFFFF6B9D)
    )
    CindyEmotion.THINKING -> CindyPalette(
        helmetPrimary = Color(0xFF7C3AED),
        helmetSecondary = Color(0xFF4F46E5),
        visorGlow = Color(0xFF67E8F9),
        auraColor = Color(0xFF818CF8),
        cheekColor = Color(0xFFC084FC)
    )
    CindyEmotion.NEUTRAL, CindyEmotion.SUPPORTIVE -> CindyPalette(
        helmetPrimary = Color(0xFF6366F1),
        helmetSecondary = Color(0xFF8B5CF6),
        visorGlow = Color(0xFF34D399),
        auraColor = Color(0xFFC4B5FD),
        cheekColor = Color(0xFFF472B6)
    )
}

val CindyEmotion.face: String
    get() = when (this) {
        CindyEmotion.HAPPY -> "\uD83D\uDE0A"
        CindyEmotion.EXCITED -> "\uD83E\uDD29"
        CindyEmotion.PROUD -> "\uD83E\uDD73"
        CindyEmotion.THINKING -> "\uD83D\uDC40"
        CindyEmotion.NEUTRAL -> "\uD83D\uDE42"
        CindyEmotion.SUPPORTIVE -> "\uD83E\uDD17"
        CindyEmotion.CELEBRATING -> "\uD83C\uDF89"
    }

val CindyEmotion.avatarDescription: String
    get() = when (this) {
        CindyEmotion.HAPPY -> "Cindy sorrindo"
        CindyEmotion.EXCITED -> "Cindy muito animada"
        CindyEmotion.PROUD -> "Cindy orgulhosa da conquista"
        CindyEmotion.THINKING -> "Cindy pensando"
        CindyEmotion.NEUTRAL -> "Cindy tranquila"
        CindyEmotion.SUPPORTIVE -> "Cindy dando um abraço de apoio"
        CindyEmotion.CELEBRATING -> "Cindy comemorando"
    }
