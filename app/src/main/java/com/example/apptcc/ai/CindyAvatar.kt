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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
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
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.GameColors
import com.example.apptcc.ui.theme.LudikoGreenDeep
import com.example.apptcc.ui.theme.LudikoGreenSoft
import com.example.apptcc.ui.theme.LudikoLilacBorder
import kotlin.math.cos
import kotlin.math.sin

@Immutable
private data class CindyPalette(
    val helmetPrimary: Color,
    val helmetSecondary: Color,
    val visorGlow: Color,
    val auraColor: Color,
    val cheekColor: Color
)

private class StaticFloatState(override val value: Float) : State<Float>

private val StaticZeroFloatState: State<Float> = StaticFloatState(0f)
private val StaticOneFloatState: State<Float> = StaticFloatState(1f)
private val StaticMouthRestState: State<Float> = StaticFloatState(0.2f)

private val SpeakingAuraColor = Color(0xFF22C55E)
private val ThinkingAuraColor = Color(0xFF7C3AED)
private val AntennaColor = Color(0xFF334155)
private val EarColor = Color(0xFFCBD5E1)
private val FaceFillColor = Color(0xFFF8FAFC)
private val VisorFillColor = Color(0xFF162038)
private val SparkleGoldColor = Color(0xFFFACC15)
private val BubbleIdleBorderColor = LudikoLilacBorder
private val SpeakingBadgeBgColor = LudikoGreenSoft
private val SpeakingBadgeInkColor = LudikoGreenDeep

private val SpeechBubbleShape = RoundedCornerShape(
    topStart = 8.dp,
    topEnd = 22.dp,
    bottomEnd = 22.dp,
    bottomStart = 22.dp
)
private val SpeakingBadgeShape = RoundedCornerShape(50)

private val PaletteHappy = CindyPalette(
    helmetPrimary = Color(0xFFFF7A2F),
    helmetSecondary = Color(0xFFF97316),
    visorGlow = Color(0xFF2EE59D),
    auraColor = Color(0xFFA78BFA),
    cheekColor = Color(0xFFFF7EB6)
)
private val PaletteExcited = CindyPalette(
    helmetPrimary = Color(0xFFFF8C1A),
    helmetSecondary = Color(0xFFEC4899),
    visorGlow = Color(0xFF38BDF8),
    auraColor = Color(0xFFFACC15),
    cheekColor = Color(0xFFFF6B9D)
)
private val PaletteThinking = CindyPalette(
    helmetPrimary = Color(0xFF7C3AED),
    helmetSecondary = Color(0xFF4F46E5),
    visorGlow = Color(0xFF67E8F9),
    auraColor = Color(0xFF818CF8),
    cheekColor = Color(0xFFC084FC)
)
private val PaletteNeutral = CindyPalette(
    helmetPrimary = Color(0xFF6366F1),
    helmetSecondary = Color(0xFF8B5CF6),
    visorGlow = Color(0xFF34D399),
    auraColor = Color(0xFFC4B5FD),
    cheekColor = Color(0xFFF472B6)
)

private val IdleOffsetSpec = infiniteRepeatable<Dp>(
    animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
    repeatMode = RepeatMode.Reverse
)
private val IdleScaleSpec = infiniteRepeatable<Float>(
    animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
    repeatMode = RepeatMode.Reverse
)
private val SpeakingScaleSpec = infiniteRepeatable<Float>(
    animation = tween(durationMillis = 210, easing = FastOutSlowInEasing),
    repeatMode = RepeatMode.Reverse
)
private val SpeakingTiltSpec = infiniteRepeatable<Float>(
    animation = tween(durationMillis = 260, easing = FastOutSlowInEasing),
    repeatMode = RepeatMode.Reverse
)
private val MouthWaveSpec = infiniteRepeatable<Float>(
    animation = tween(durationMillis = 175, easing = FastOutSlowInEasing),
    repeatMode = RepeatMode.Reverse
)
private val ThinkingOrbitSpec = infiniteRepeatable<Float>(
    animation = tween(durationMillis = 2800, easing = LinearEasing),
    repeatMode = RepeatMode.Restart
)
private val ThinkingPulseSpec = infiniteRepeatable<Float>(
    animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
    repeatMode = RepeatMode.Reverse
)
private val VoiceBarASpec = infiniteRepeatable<Float>(tween(220), RepeatMode.Reverse)
private val VoiceBarBSpec = infiniteRepeatable<Float>(tween(180), RepeatMode.Reverse)
private val VoiceBarCSpec = infiniteRepeatable<Float>(tween(250), RepeatMode.Reverse)

private class CindyAvatarGeometry(val w: Float, val h: Float) {
    val center = Offset(w * 0.5f, h * 0.52f)
    val radius = minOf(w, h) * 0.46f
    val antennaTop = Offset(w * 0.5f, h * 0.09f)
    val antennaBase = Offset(w * 0.5f, h * 0.22f)
    val antennaStrokeWidth = w * 0.042f
    val helmetTopLeft = Offset(w * 0.15f, h * 0.17f)
    val helmetSize = Size(w * 0.70f, h * 0.62f)
    val helmetCorner = CornerRadius(w * 0.34f, w * 0.34f)
    val earWidth = w * 0.09f
    val earSize = Size(earWidth, h * 0.22f)
    val earCorner = CornerRadius(earWidth * 0.5f, earWidth * 0.5f)
    val leftEarTopLeft = Offset(w * 0.10f, h * 0.41f)
    val rightEarTopLeft = Offset(w * 0.81f, h * 0.41f)
    val faceTopLeft = Offset(w * 0.19f, h * 0.25f)
    val faceSize = Size(w * 0.62f, h * 0.54f)
    val faceCorner = CornerRadius(w * 0.25f, w * 0.25f)
    val visorTopLeft = Offset(w * 0.25f, h * 0.32f)
    val visorSize = Size(w * 0.50f, h * 0.38f)
    val visorCorner = CornerRadius(w * 0.16f, w * 0.16f)
    val leftCheekCenter = Offset(w * 0.32f, h * 0.56f)
    val rightCheekCenter = Offset(w * 0.68f, h * 0.56f)
    val cheekRadius = w * 0.042f
    val sparkleLeftCenter = Offset(w * 0.14f, h * 0.22f)
    val sparkleRightCenter = Offset(w * 0.86f, h * 0.20f)
    val sparkleLeftRadius = w * 0.028f
    val sparkleRightRadius = w * 0.024f
    val speakingRingStroke = Stroke(width = w * 0.028f)
    val faceOutlineStroke = Stroke(width = w * 0.026f)
    val eyeArcStroke = Stroke(width = w * 0.036f, cap = StrokeCap.Round)
    val thinkingMouthStroke = Stroke(width = w * 0.025f)
    val smileStroke = Stroke(width = w * 0.032f, cap = StrokeCap.Round)
}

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
    val helmetColorState = stateTransition.animateColor(
        transitionSpec = { tween(durationMillis = 280) },
        label = "cindyHelmetColor"
    ) { (targetEmotion, _) ->
        resolveCindyPalette(targetEmotion).helmetPrimary
    }
    val visorGlowColorState = stateTransition.animateColor(
        transitionSpec = { tween(durationMillis = 260) },
        label = "cindyVisorGlow"
    ) { (targetEmotion, _) ->
        resolveCindyPalette(targetEmotion).visorGlow
    }
    val auraTintState = stateTransition.animateColor(
        transitionSpec = { tween(durationMillis = 260) },
        label = "cindyAuraTint"
    ) { (targetEmotion, targetActivity) ->
        when (targetActivity) {
            CindyActivity.SPEAKING -> SpeakingAuraColor
            CindyActivity.THINKING -> ThinkingAuraColor
            CindyActivity.IDLE -> resolveCindyPalette(targetEmotion).auraColor
        }
    }
    val speakingWeightState = stateTransition.animateFloat(
        transitionSpec = { tween(durationMillis = 180, easing = FastOutSlowInEasing) },
        label = "cindySpeakingWeight"
    ) { (_, targetActivity) ->
        if (targetActivity == CindyActivity.SPEAKING) 1f else 0f
    }
    val thinkingWeightState = stateTransition.animateFloat(
        transitionSpec = { tween(durationMillis = 220, easing = FastOutSlowInEasing) },
        label = "cindyThinkingWeight"
    ) { (_, targetActivity) ->
        if (targetActivity == CindyActivity.THINKING) 1f else 0f
    }

    val idleTransition = rememberInfiniteTransition(label = "cindyIdleTransition")
    val idleOffsetYState = idleTransition.animateValue(
        initialValue = 0.dp,
        targetValue = (-8).dp,
        typeConverter = Dp.VectorConverter,
        animationSpec = IdleOffsetSpec,
        label = "cindyIdleOffsetY"
    )
    val idleScaleState = idleTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.02f,
        animationSpec = IdleScaleSpec,
        label = "cindyIdleScale"
    )

    val speakingLoopActive =
        stateTransition.currentState.second == CindyActivity.SPEAKING ||
            stateTransition.targetState.second == CindyActivity.SPEAKING
    val speakingScaleState: State<Float>
    val speakingTiltState: State<Float>
    val mouthWaveState: State<Float>
    if (speakingLoopActive) {
        val speakingTransition = rememberInfiniteTransition(label = "cindySpeakingTransition")
        speakingScaleState = speakingTransition.animateFloat(
            initialValue = 0.97f,
            targetValue = 1.075f,
            animationSpec = SpeakingScaleSpec,
            label = "cindySpeakingScale"
        )
        speakingTiltState = speakingTransition.animateFloat(
            initialValue = -2.2f,
            targetValue = 2.2f,
            animationSpec = SpeakingTiltSpec,
            label = "cindySpeakingTilt"
        )
        mouthWaveState = speakingTransition.animateFloat(
            initialValue = 0.2f,
            targetValue = 1f,
            animationSpec = MouthWaveSpec,
            label = "cindyMouthWave"
        )
    } else {
        speakingScaleState = StaticOneFloatState
        speakingTiltState = StaticZeroFloatState
        mouthWaveState = StaticMouthRestState
    }

    val thinkingLoopActive =
        stateTransition.currentState.second == CindyActivity.THINKING ||
            stateTransition.targetState.second == CindyActivity.THINKING ||
            emotion == CindyEmotion.THINKING
    val thinkingOrbitState: State<Float>
    val thinkingPulseState: State<Float>
    if (thinkingLoopActive) {
        val thinkingTransition = rememberInfiniteTransition(label = "cindyThinkingTransition")
        thinkingOrbitState = thinkingTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = ThinkingOrbitSpec,
            label = "cindyThinkingOrbit"
        )
        thinkingPulseState = thinkingTransition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = ThinkingPulseSpec,
            label = "cindyThinkingPulse"
        )
    } else {
        thinkingOrbitState = StaticZeroFloatState
        thinkingPulseState = StaticOneFloatState
    }

    val density = LocalDensity.current
    val emotionBoost = if (emotion == CindyEmotion.EXCITED || emotion == CindyEmotion.CELEBRATING) {
        1.02f
    } else {
        1f
    }
    val accessibilityLabel = remember(emotion, activity) {
        buildString {
            append(emotion.avatarDescription)
            when (activity) {
                CindyActivity.SPEAKING -> append(", falando")
                CindyActivity.THINKING -> append(", pensando")
                CindyActivity.IDLE -> Unit
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                val idleOffsetPx = with(density) { idleOffsetYState.value.toPx() }
                val effectiveScale = when (activity) {
                    CindyActivity.SPEAKING -> speakingScaleState.value * emotionBoost
                    CindyActivity.THINKING -> thinkingPulseState.value
                    CindyActivity.IDLE -> idleScaleState.value * emotionBoost
                }
                val effectiveTranslationY = when (activity) {
                    CindyActivity.IDLE -> idleOffsetPx
                    CindyActivity.THINKING -> idleOffsetPx * 0.45f
                    CindyActivity.SPEAKING -> idleOffsetPx * 0.2f
                }
                translationY = effectiveTranslationY
                scaleX = effectiveScale
                scaleY = effectiveScale
                rotationZ = speakingTiltState.value * speakingWeightState.value
            }
            .semantics { contentDescription = accessibilityLabel },
        contentAlignment = Alignment.Center
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val geometry = CindyAvatarGeometry(this.size.width, this.size.height)
                    var cachedHelmetPrimary = Color.Unspecified
                    var cachedHelmetSecondary = Color.Unspecified
                    var cachedHelmetBrush: Brush? = null
                    var cachedAuraColor = Color.Unspecified
                    var cachedAuraSpeaking = -1f
                    var cachedAuraBrush: Brush? = null

                    onDrawBehind {
                        val helmetPrimary = helmetColorState.value
                        val helmetSecondary = palette.helmetSecondary
                        val helmetBrush = if (
                            cachedHelmetBrush != null &&
                            cachedHelmetPrimary == helmetPrimary &&
                            cachedHelmetSecondary == helmetSecondary
                        ) {
                            cachedHelmetBrush!!
                        } else {
                            cachedHelmetPrimary = helmetPrimary
                            cachedHelmetSecondary = helmetSecondary
                            Brush.verticalGradient(listOf(helmetPrimary, helmetSecondary)).also {
                                cachedHelmetBrush = it
                            }
                        }

                        val auraColor = auraTintState.value
                        val speakingWeight = speakingWeightState.value
                        val auraRadius = geometry.radius * (1.12f + 0.10f * speakingWeight)
                        val auraBrush = if (
                            cachedAuraBrush != null &&
                            cachedAuraColor == auraColor &&
                            cachedAuraSpeaking == speakingWeight
                        ) {
                            cachedAuraBrush!!
                        } else {
                            cachedAuraColor = auraColor
                            cachedAuraSpeaking = speakingWeight
                            Brush.radialGradient(
                                colors = listOf(
                                    auraColor.copy(alpha = 0.28f + 0.16f * speakingWeight),
                                    auraColor.copy(alpha = 0.04f),
                                    Color.Transparent
                                ),
                                center = geometry.center,
                                radius = auraRadius
                            ).also {
                                cachedAuraBrush = it
                            }
                        }

                        drawCindyCharacter(
                            geometry = geometry,
                            emotion = emotion,
                            activity = activity,
                            helmetBrush = helmetBrush,
                            auraBrush = auraBrush,
                            auraRadius = auraRadius,
                            visorGlow = visorGlowColorState.value,
                            auraColor = auraColor,
                            cheekColor = palette.cheekColor,
                            speakingWeight = speakingWeight,
                            thinkingWeight = thinkingWeightState.value,
                            mouthWave = mouthWaveState.value,
                            orbitDegrees = thinkingOrbitState.value
                        )
                    }
                }
        )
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
    val bubbleScaleState = animateFloatAsState(
        targetValue = if (isSpeaking) 1.012f else 1f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "cindyBubbleScale"
    )

    Surface(
        modifier = modifier.graphicsLayer {
            val scale = bubbleScaleState.value
            scaleX = scale
            scaleY = scale
        },
        color = GameColors.LilacSurface,
        border = BorderStroke(
            width = if (isSpeaking) 2.dp else 1.dp,
            color = if (isSpeaking) GameColors.Purple else BubbleIdleBorderColor
        ),
        shape = SpeechBubbleShape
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
                CindySpeakingWaveBadge()
            }

            Text(
                text = message,
                color = GameColors.Ink,
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.SemiBold,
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

@Composable
private fun CindySpeakingWaveBadge() {
    val infiniteWave = rememberInfiniteTransition(label = "cindyVoiceIndicator")
    val barAState = infiniteWave.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = VoiceBarASpec,
        label = "cindyVoiceBarA"
    )
    val barBState = infiniteWave.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = VoiceBarBSpec,
        label = "cindyVoiceBarB"
    )
    val barCState = infiniteWave.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = VoiceBarCSpec,
        label = "cindyVoiceBarC"
    )

    Surface(
        color = SpeakingBadgeBgColor,
        shape = SpeakingBadgeShape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .width(13.dp)
                    .height(12.dp)
            ) {
                val barWidth = 3.dp.toPx()
                val gap = 2.dp.toPx()
                val corner = CornerRadius(barWidth * 0.5f, barWidth * 0.5f)
                val fullHeight = size.height

                val hA = fullHeight * barAState.value
                drawRoundRect(
                    color = SpeakingBadgeInkColor,
                    topLeft = Offset(0f, (fullHeight - hA) * 0.5f),
                    size = Size(barWidth, hA),
                    cornerRadius = corner
                )
                val hB = fullHeight * barBState.value
                drawRoundRect(
                    color = SpeakingBadgeInkColor,
                    topLeft = Offset(barWidth + gap, (fullHeight - hB) * 0.5f),
                    size = Size(barWidth, hB),
                    cornerRadius = corner
                )
                val hC = fullHeight * barCState.value
                drawRoundRect(
                    color = SpeakingBadgeInkColor,
                    topLeft = Offset((barWidth + gap) * 2f, (fullHeight - hC) * 0.5f),
                    size = Size(barWidth, hC),
                    cornerRadius = corner
                )
            }
            Text(
                text = "Cindy Falando...",
                color = SpeakingBadgeInkColor,
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }
    }
}

private fun DrawScope.drawCindyCharacter(
    geometry: CindyAvatarGeometry,
    emotion: CindyEmotion,
    activity: CindyActivity,
    helmetBrush: Brush,
    auraBrush: Brush,
    auraRadius: Float,
    visorGlow: Color,
    auraColor: Color,
    cheekColor: Color,
    speakingWeight: Float,
    thinkingWeight: Float,
    mouthWave: Float,
    orbitDegrees: Float
) {
    val w = geometry.w
    val h = geometry.h

    drawCircle(
        brush = auraBrush,
        radius = auraRadius,
        center = geometry.center
    )

    if (speakingWeight > 0.05f) {
        drawCircle(
            color = auraColor.copy(alpha = 0.42f * speakingWeight),
            radius = geometry.radius * (0.98f + 0.08f * mouthWave),
            center = geometry.center,
            style = geometry.speakingRingStroke
        )
    }

    drawLine(
        color = AntennaColor,
        start = geometry.antennaBase,
        end = geometry.antennaTop,
        strokeWidth = geometry.antennaStrokeWidth,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = visorGlow,
        radius = w * (0.058f + 0.014f * speakingWeight),
        center = geometry.antennaTop
    )

    drawRoundRect(
        brush = helmetBrush,
        topLeft = geometry.helmetTopLeft,
        size = geometry.helmetSize,
        cornerRadius = geometry.helmetCorner
    )

    drawRoundRect(
        color = EarColor,
        topLeft = geometry.leftEarTopLeft,
        size = geometry.earSize,
        cornerRadius = geometry.earCorner
    )
    drawRoundRect(
        color = EarColor,
        topLeft = geometry.rightEarTopLeft,
        size = geometry.earSize,
        cornerRadius = geometry.earCorner
    )

    drawRoundRect(
        color = FaceFillColor,
        topLeft = geometry.faceTopLeft,
        size = geometry.faceSize,
        cornerRadius = geometry.faceCorner
    )
    drawRoundRect(
        color = AntennaColor,
        topLeft = geometry.faceTopLeft,
        size = geometry.faceSize,
        cornerRadius = geometry.faceCorner,
        style = geometry.faceOutlineStroke
    )

    drawRoundRect(
        color = VisorFillColor,
        topLeft = geometry.visorTopLeft,
        size = geometry.visorSize,
        cornerRadius = geometry.visorCorner
    )

    drawEyesForEmotion(
        geometry = geometry,
        emotion = emotion,
        activity = activity,
        visorGlow = visorGlow
    )

    val softCheek = cheekColor.copy(alpha = 0.78f)
    drawCircle(
        color = softCheek,
        radius = geometry.cheekRadius,
        center = geometry.leftCheekCenter
    )
    drawCircle(
        color = softCheek,
        radius = geometry.cheekRadius,
        center = geometry.rightCheekCenter
    )

    drawMouthForState(
        geometry = geometry,
        emotion = emotion,
        activity = activity,
        visorGlow = visorGlow,
        mouthWave = mouthWave
    )

    if (thinkingWeight > 0.05f || emotion == CindyEmotion.THINKING) {
        val alphaFactor = maxOf(thinkingWeight, if (emotion == CindyEmotion.THINKING) 0.75f else 0f)
        val orbitRadius = geometry.radius * 1.02f
        val dotColor = visorGlow.copy(alpha = 0.85f * alphaFactor)
        for (index in 0 until 3) {
            val angleRad = Math.toRadians((orbitDegrees + index * 120f).toDouble())
            val px = geometry.center.x + (orbitRadius * cos(angleRad)).toFloat()
            val py = geometry.center.y + (orbitRadius * 0.72f * sin(angleRad)).toFloat()
            drawCircle(
                color = dotColor,
                radius = w * (0.032f + index * 0.006f),
                center = Offset(px, py)
            )
        }
    }

    if (emotion == CindyEmotion.CELEBRATING || emotion == CindyEmotion.EXCITED) {
        drawCircle(SparkleGoldColor, radius = geometry.sparkleLeftRadius, center = geometry.sparkleLeftCenter)
        drawCircle(SparkleGoldColor, radius = geometry.sparkleRightRadius, center = geometry.sparkleRightCenter)
    }
}

private fun DrawScope.drawEyesForEmotion(
    geometry: CindyAvatarGeometry,
    emotion: CindyEmotion,
    activity: CindyActivity,
    visorGlow: Color
) {
    val w = geometry.w
    val h = geometry.h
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
            val arcSize = Size(arcWidth, arcHeight)
            drawArc(
                color = visorGlow,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(leftX - arcWidth * 0.5f, eyeY - arcHeight * 0.4f),
                size = arcSize,
                style = geometry.eyeArcStroke
            )
            drawArc(
                color = visorGlow,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(rightX - arcWidth * 0.5f, eyeY - arcHeight * 0.4f),
                size = arcSize,
                style = geometry.eyeArcStroke
            )
        }
        CindyEmotion.THINKING -> {
            val r = w * 0.038f
            drawCircle(visorGlow, radius = r, center = Offset(leftX + w * 0.015f, eyeY - h * 0.015f))
            drawCircle(visorGlow, radius = r, center = Offset(rightX + w * 0.015f, eyeY - h * 0.015f))
        }
        CindyEmotion.NEUTRAL, CindyEmotion.SUPPORTIVE -> {
            val r = w * 0.038f
            drawCircle(visorGlow, radius = r, center = Offset(leftX, eyeY))
            drawCircle(visorGlow, radius = r, center = Offset(rightX, eyeY))
        }
    }
}

private fun DrawScope.drawMouthForState(
    geometry: CindyAvatarGeometry,
    emotion: CindyEmotion,
    activity: CindyActivity,
    visorGlow: Color,
    mouthWave: Float
) {
    val w = geometry.w
    val h = geometry.h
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
            style = geometry.thinkingMouthStroke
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
        style = geometry.smileStroke
    )
}

private fun resolveCindyPalette(emotion: CindyEmotion): CindyPalette = when (emotion) {
    CindyEmotion.HAPPY, CindyEmotion.PROUD -> PaletteHappy
    CindyEmotion.EXCITED, CindyEmotion.CELEBRATING -> PaletteExcited
    CindyEmotion.THINKING -> PaletteThinking
    CindyEmotion.NEUTRAL, CindyEmotion.SUPPORTIVE -> PaletteNeutral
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
