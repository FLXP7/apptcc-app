package com.example.apptcc.avatar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.LudikoBackground
import com.example.apptcc.ui.theme.LudikoBorders
import com.example.apptcc.ui.theme.LudikoElevation
import com.example.apptcc.ui.theme.LudikoError
import com.example.apptcc.ui.theme.LudikoErrorDeep
import com.example.apptcc.ui.theme.LudikoGreenDeep
import com.example.apptcc.ui.theme.LudikoGreenSoft
import com.example.apptcc.ui.theme.LudikoGreenStrong
import com.example.apptcc.ui.theme.LudikoInkPrimary
import com.example.apptcc.ui.theme.LudikoLilac
import com.example.apptcc.ui.theme.LudikoLilacBorder
import com.example.apptcc.ui.theme.LudikoLilacDeep
import com.example.apptcc.ui.theme.LudikoLilacPrimary
import com.example.apptcc.ui.theme.LudikoLilacSoft
import com.example.apptcc.ui.theme.LudikoLilacSurface
import com.example.apptcc.ui.theme.LudikoNeutralBadge
import com.example.apptcc.ui.theme.LudikoOrange
import com.example.apptcc.ui.theme.LudikoOrangeInk
import com.example.apptcc.ui.theme.LudikoOrangeShadow
import com.example.apptcc.ui.theme.LudikoOrangeSoft
import com.example.apptcc.ui.theme.LudikoPillShape
import com.example.apptcc.ui.theme.LudikoPlumMuted
import com.example.apptcc.ui.theme.LudikoRadius
import com.example.apptcc.ui.theme.LudikoStarBadge
import com.example.apptcc.ui.theme.LudikoStarBorder
import com.example.apptcc.ui.theme.LudikoStarGold
import com.example.apptcc.ui.theme.LudikoStarInk
import com.example.apptcc.ui.theme.LudikoStarSurface
import com.example.apptcc.ui.theme.LudikoStarTextDeep
import com.example.apptcc.ui.theme.LudikoSurface
import com.example.apptcc.ui.theme.LudikoTeal
import com.example.apptcc.ui.theme.LudikoTealDeep
import com.example.apptcc.ui.theme.LudikoTealHover
import com.example.apptcc.ui.theme.LudikoTealInk
import com.example.apptcc.ui.theme.LudikoTealPrimary
import com.example.apptcc.ui.theme.LudikoTealSlate
import com.example.apptcc.ui.theme.LudikoTealSoft
import com.example.apptcc.ui.theme.LudikoTealSurface

@Immutable
object AvatarDesignTokens {
    val PaperCream = LudikoSurface
    val SoftSand = LudikoBackground
    val WarmParchment = LudikoTealSurface
    val CardCream = LudikoSurface
    val PlumInk = LudikoInkPrimary
    val PlumInkMuted = LudikoPlumMuted
    val PlumShadowSoft = LudikoLilacBorder

    val HoneyGold = LudikoStarBorder
    val HoneyGoldTint = LudikoStarSurface
    val HoneyGoldShadow = LudikoStarGold

    val MeadowGreen = LudikoGreenStrong
    val MeadowGreenShadow = LudikoGreenDeep
    val MeadowGreenTint = LudikoGreenSoft
    val MeadowGreenInk = LudikoGreenDeep

    val TangerineToy = LudikoOrange
    val TangerineShadow = LudikoOrangeShadow
    val TangerineTint = LudikoOrangeSoft
    val TangerineInk = LudikoOrangeInk

    val BerryPlum = LudikoLilacPrimary
    val BerryPlumShadow = LudikoLilacDeep
    val BerryPlumTint = LudikoLilacSurface
    val BerryPlumInk = LudikoLilacDeep

    val SkyCrayon = LudikoTealPrimary
    val SkyCrayonShadow = LudikoTealDeep
    val SkyCrayonTint = LudikoTealSurface
    val SkyCrayonInk = LudikoTealDeep

    val CoralAlert = LudikoError
    val CoralAlertShadow = LudikoErrorDeep

    val LockAmberBg = LudikoStarSurface
    val LockAmberShadow = LudikoStarGold
    val LockAmberInk = LudikoStarInk

    val StageCornerRadius = LudikoRadius.StageLarge
    val CardCornerRadius = LudikoRadius.CardComfort
    val ButtonCornerRadius = LudikoRadius.Button
    val PillCornerRadius = LudikoRadius.Pill
    val ToyBorderWidth = LudikoBorders.Tactile
    val StageBorderWidth = LudikoBorders.Emphasis
    val ToyBaseDepth = LudikoElevation.ToyDepth
    val ToyPressedDepth = LudikoElevation.Subtle
    val ToyPressOffset = LudikoElevation.Action
    val MinTouchTarget = 52.dp

    val StageShape = RoundedCornerShape(StageCornerRadius)
    val CardShape = RoundedCornerShape(CardCornerRadius)
    val ButtonShape = RoundedCornerShape(ButtonCornerRadius)
    val PillShape = LudikoPillShape
}

@Immutable
data class RarityStickerTokens(
    val label: String,
    val backgroundColor: Color,
    val topBorderColor: Color,
    val bottomShadowColor: Color,
    val textColor: Color,
    val badgeFillColor: Color,
    val stitchColor: Color,
    val starAccentColor: Color
)

private val ComumStickerTokens = RarityStickerTokens(
    label = "Comum",
    backgroundColor = LudikoBackground,
    topBorderColor = LudikoTeal,
    bottomShadowColor = LudikoTealSlate,
    textColor = LudikoInkPrimary,
    badgeFillColor = LudikoNeutralBadge,
    stitchColor = LudikoTealSlate,
    starAccentColor = LudikoTealPrimary
)

private val RaroStickerTokens = RarityStickerTokens(
    label = "Raro",
    backgroundColor = LudikoTealSurface,
    topBorderColor = LudikoTealHover,
    bottomShadowColor = LudikoTealPrimary,
    textColor = LudikoTealInk,
    badgeFillColor = LudikoTealSoft,
    stitchColor = LudikoTealPrimary,
    starAccentColor = LudikoTealDeep
)

private val EpicoStickerTokens = RarityStickerTokens(
    label = "Épico",
    backgroundColor = LudikoLilacSurface,
    topBorderColor = LudikoLilac,
    bottomShadowColor = LudikoLilacPrimary,
    textColor = LudikoInkPrimary,
    badgeFillColor = LudikoLilacSoft,
    stitchColor = LudikoLilacPrimary,
    starAccentColor = LudikoLilacDeep
)

private val LendarioStickerTokens = RarityStickerTokens(
    label = "Lendário",
    backgroundColor = LudikoStarSurface,
    topBorderColor = LudikoStarBorder,
    bottomShadowColor = LudikoStarGold,
    textColor = LudikoStarTextDeep,
    badgeFillColor = LudikoStarBadge,
    stitchColor = LudikoStarGold,
    starAccentColor = LudikoStarInk
)

fun ItemRarity.toStickerTokens(): RarityStickerTokens = when (this) {
    ItemRarity.COMUM -> ComumStickerTokens
    ItemRarity.RARO -> RaroStickerTokens
    ItemRarity.EPICO -> EpicoStickerTokens
    ItemRarity.LENDARIO -> LendarioStickerTokens
}

private val ToyPressSpringSpec = spring<Float>(
    dampingRatio = 0.62f,
    stiffness = 720f
)

private val StitchDashEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)

@Composable
fun TactileToySurface(
    modifier: Modifier = Modifier,
    shape: Shape = AvatarDesignTokens.CardShape,
    containerColor: Color = AvatarDesignTokens.PaperCream,
    borderColor: Color = AvatarDesignTokens.PlumInk,
    shadowColor: Color = AvatarDesignTokens.PlumShadowSoft,
    topHighlightColor: Color? = LudikoSurface.copy(alpha = 0.4f),
    borderWidth: Dp = AvatarDesignTokens.ToyBorderWidth,
    baseDepth: Dp = AvatarDesignTokens.ToyBaseDepth,
    pressedDepth: Dp = AvatarDesignTokens.ToyPressedDepth,
    enabled: Boolean = true,
    pressedOverride: Boolean? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    hapticType: HapticFeedbackType? = HapticFeedbackType.TextHandleMove,
    role: Role? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val interactionPressed by interactionSource.collectIsPressedAsState()
    val isPressed = pressedOverride ?: interactionPressed
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = ToyPressSpringSpec,
        label = "tactileSurfacePress"
    )
    val pressTravel = (baseDepth - pressedDepth).coerceAtLeast(0.dp)

    val interactiveModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = {
                if (hapticType != null) {
                    haptics.performHapticFeedback(hapticType)
                }
                onClick()
            }
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier.then(interactiveModifier),
        contentAlignment = Alignment.Center,
        propagateMinConstraints = true
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = baseDepth)
                .clip(shape)
                .background(shadowColor)
                .border(BorderStroke(borderWidth, borderColor), shape)
        )

        Box(
            modifier = Modifier
                .padding(bottom = baseDepth)
                .graphicsLayer {
                    translationY = pressTravel.toPx() * pressProgress
                }
                .clip(shape)
                .background(containerColor)
                .then(
                    if (topHighlightColor != null) {
                        Modifier.drawBehind {
                            val strokePx = 2.dp.toPx()
                            drawLine(
                                color = topHighlightColor,
                                start = Offset(size.width * 0.08f, strokePx),
                                end = Offset(size.width * 0.92f, strokePx),
                                strokeWidth = strokePx
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .border(BorderStroke(borderWidth, borderColor), shape),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
fun TactileToyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = AvatarDesignTokens.MeadowGreen,
    shadowColor: Color = AvatarDesignTokens.MeadowGreenShadow,
    contentColor: Color = LudikoSurface,
    borderColor: Color = AvatarDesignTokens.PlumInk,
    shape: Shape = AvatarDesignTokens.ButtonShape,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    hapticType: HapticFeedbackType = HapticFeedbackType.TextHandleMove,
    content: @Composable RowScope.() -> Unit
) {
    TactileToySurface(
        modifier = modifier.defaultMinSize(
            minWidth = AvatarDesignTokens.MinTouchTarget,
            minHeight = AvatarDesignTokens.MinTouchTarget
        ),
        shape = shape,
        containerColor = if (enabled) containerColor else AvatarDesignTokens.SoftSand,
        borderColor = borderColor,
        shadowColor = if (enabled) shadowColor else AvatarDesignTokens.PlumShadowSoft,
        enabled = enabled,
        hapticType = hapticType,
        role = Role.Button,
        onClick = onClick
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                modifier = Modifier
                    .defaultMinSize(
                        minWidth = AvatarDesignTokens.MinTouchTarget,
                        minHeight = AvatarDesignTokens.MinTouchTarget - AvatarDesignTokens.ToyBaseDepth
                    )
                    .padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

@Composable
fun TactileToyHoldButton(
    isHolding: Boolean,
    onHoldChanged: (Boolean) -> Unit,
    accessibilityLabel: String,
    accessibilityState: String,
    modifier: Modifier = Modifier,
    containerColor: Color = AvatarDesignTokens.PaperCream,
    holdingContainerColor: Color = AvatarDesignTokens.TangerineTint,
    shadowColor: Color = AvatarDesignTokens.PlumShadowSoft,
    contentColor: Color = AvatarDesignTokens.PlumInk,
    shape: Shape = AvatarDesignTokens.ButtonShape,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit
) {
    val haptics = LocalHapticFeedback.current

    TactileToySurface(
        modifier = modifier
            .defaultMinSize(
                minWidth = AvatarDesignTokens.MinTouchTarget,
                minHeight = AvatarDesignTokens.MinTouchTarget
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onHoldChanged(true)
                    waitForUpOrCancellation()
                    onHoldChanged(false)
                }
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = accessibilityLabel
                stateDescription = accessibilityState
                onClick(label = accessibilityLabel) {
                    onHoldChanged(!isHolding)
                    true
                }
            },
        shape = shape,
        containerColor = if (isHolding) holdingContainerColor else containerColor,
        borderColor = AvatarDesignTokens.PlumInk,
        shadowColor = shadowColor,
        pressedOverride = isHolding,
        hapticType = null,
        onClick = null
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                modifier = Modifier
                    .defaultMinSize(
                        minWidth = AvatarDesignTokens.MinTouchTarget,
                        minHeight = AvatarDesignTokens.MinTouchTarget - AvatarDesignTokens.ToyBaseDepth
                    )
                    .padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

@Composable
fun RarityStickerBadge(
    rarity: ItemRarity,
    modifier: Modifier = Modifier
) {
    val tokens = rarity.toStickerTokens()
    val pillShape = AvatarDesignTokens.PillShape

    Box(
        modifier = modifier
            .clip(pillShape)
            .background(tokens.badgeFillColor)
            .border(BorderStroke(1.6.dp, AvatarDesignTokens.PlumInk), pillShape)
            .drawBehind {
                val inset = 3.dp.toPx()
                val corner = size.height * 0.5f
                drawRoundRect(
                    color = tokens.stitchColor,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = 1.2.dp.toPx(), pathEffect = StitchDashEffect)
                )
            }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(pillShape)
                    .background(tokens.topBorderColor)
                    .border(BorderStroke(1.dp, AvatarDesignTokens.PlumInk), pillShape)
            )
            Text(
                text = tokens.label,
                color = tokens.textColor,
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp
            )
        }
    }
}
