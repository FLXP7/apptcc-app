package com.example.apptcc.avatar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.apptcc.ai.CindyActivity
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.LudikoInkPrimary
import com.example.apptcc.ui.theme.LudikoLilacPrimary
import com.example.apptcc.ui.theme.LudikoOrange
import com.example.apptcc.ui.theme.LudikoRose
import com.example.apptcc.ui.theme.LudikoSage
import com.example.apptcc.ui.theme.LudikoStarBorder
import com.example.apptcc.ui.theme.LudikoTealHover
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private val StageInnerWindowShape = RoundedCornerShape(27.dp)
private val FittingDockShape = RoundedCornerShape(22.dp)
private val CelebrationCardShape = RoundedCornerShape(28.dp)

@Immutable
data class PreviewPurchaseActionState(
    val previewItem: AvatarShopItem,
    val isRequirementSatisfied: Boolean,
    val canAfford: Boolean,
    val missingPoints: Int
) {
    val canBuyNow: Boolean
        get() = isRequirementSatisfied && canAfford
}

@Composable
fun AvatarStageSection(
    equippedDrawableKeysOrderedByZIndex: List<String>,
    outfitSignature: String,
    isInFittingRoomMode: Boolean,
    previewPurchaseState: PreviewPurchaseActionState?,
    feedbackMessage: String?,
    purchaseCelebrationItem: AvatarShopItem?,
    onClearPreview: () -> Unit,
    onBuyPreviewItem: (AvatarShopItem) -> Unit,
    onOpenAchievementsFromStage: (AvatarShopItem) -> Unit,
    onConsumeCelebration: () -> Unit,
    modifier: Modifier = Modifier,
    cindyBannerEvent: CindyAvatarBannerEvent? = null,
    cindyActivity: CindyActivity = CindyActivity.IDLE,
    onReplayCindyBanner: () -> Unit = {},
    onDismissCindyBanner: () -> Unit = {},
    focusedItem: AvatarShopItem? = null,
    isComparingOriginal: Boolean = false,
    onCompareOriginalChange: (Boolean) -> Unit = {}
) {
    val changePopScale = remember { Animatable(1f) }
    LaunchedEffect(outfitSignature) {
        if (outfitSignature.isNotEmpty()) {
            changePopScale.snapTo(0.95f)
            changePopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    val stageShadowColor = if (isInFittingRoomMode) {
        AvatarDesignTokens.TangerineShadow
    } else {
        AvatarDesignTokens.PlumShadowSoft
    }

    val stageFrameFill = if (isInFittingRoomMode) {
        AvatarDesignTokens.TangerineTint
    } else {
        AvatarDesignTokens.PaperCream
    }

    TactileToySurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .testTag("avatar-stage-card"),
        shape = AvatarDesignTokens.StageShape,
        containerColor = stageFrameFill,
        borderColor = AvatarDesignTokens.PlumInk,
        shadowColor = stageShadowColor,
        borderWidth = AvatarDesignTokens.StageBorderWidth,
        baseDepth = 5.dp,
        pressedDepth = 5.dp,
        onClick = null
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp)
                .clip(StageInnerWindowShape)
                .border(BorderStroke(1.8.dp, AvatarDesignTokens.PlumInk), StageInnerWindowShape)
        ) {
            LudikoLayeredAvatarStage(
                equippedDrawableKeysOrderedByZIndex = equippedDrawableKeysOrderedByZIndex,
                interactive = !isComparingOriginal,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(0f)
                    .graphicsLayer {
                        scaleX = changePopScale.value
                        scaleY = changePopScale.value
                    }
                    .testTag("ludiko-layered-avatar-stage")
            )

            if (cindyBannerEvent == null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 10.dp, top = 10.dp)
                        .zIndex(8f)
                ) {
                    when {
                        isComparingOriginal -> {
                            Box(
                                modifier = Modifier
                                    .clip(AvatarDesignTokens.PillShape)
                                    .background(AvatarDesignTokens.PaperCream)
                                    .border(BorderStroke(1.8.dp, AvatarDesignTokens.PlumInk), AvatarDesignTokens.PillShape)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .testTag("stage-comparing-original-badge")
                            ) {
                                Text(
                                    text = "Visual atual",
                                    color = AvatarDesignTokens.PlumInk,
                                    fontFamily = Baloo2FontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        !feedbackMessage.isNullOrBlank() &&
                            purchaseCelebrationItem == null &&
                            !isInFittingRoomMode -> {
                            Box(
                                modifier = Modifier
                                    .clip(AvatarDesignTokens.PillShape)
                                    .background(AvatarDesignTokens.PaperCream)
                                    .border(BorderStroke(1.8.dp, AvatarDesignTokens.PlumInk), AvatarDesignTokens.PillShape)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = feedbackMessage,
                                    color = AvatarDesignTokens.PlumInk,
                                    fontFamily = Baloo2FontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        focusedItem != null -> {
                            RarityStickerBadge(
                                rarity = focusedItem.rarity,
                                modifier = Modifier
                                    .testTag("stage-rarity-badge")
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = "Item em foco: ${focusedItem.name}, raridade ${focusedItem.rarity.displayName}"
                                    }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isInFittingRoomMode && cindyBannerEvent == null,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f),
                exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.9f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 6.dp, top = 4.dp)
                    .zIndex(8f)
            ) {
                FittingRoomFloatingChip(onClearPreview = onClearPreview)
            }

            AnimatedVisibility(
                visible = cindyBannerEvent != null,
                enter = slideInVertically { -it } + fadeIn(tween(220)) + scaleIn(initialScale = 0.94f),
                exit = slideOutVertically { -it } + fadeOut(tween(160)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .zIndex(24f)
            ) {
                if (cindyBannerEvent != null) {
                    CindyStagePraiseBanner(
                        event = cindyBannerEvent,
                        activity = cindyActivity,
                        onReplayAudio = onReplayCindyBanner,
                        onDismiss = onDismissCindyBanner
                    )
                }
            }

            AnimatedVisibility(
                visible = isInFittingRoomMode && previewPurchaseState != null,
                enter = slideInVertically { it } + fadeIn(tween(200)),
                exit = slideOutVertically { it } + fadeOut(tween(150)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .zIndex(9f)
            ) {
                if (previewPurchaseState != null) {
                    StageDynamicPurchaseBar(
                        actionState = previewPurchaseState,
                        isComparingOriginal = isComparingOriginal,
                        onCompareOriginalChange = onCompareOriginalChange,
                        onBuy = { onBuyPreviewItem(previewPurchaseState.previewItem) },
                        onOpenAchievements = {
                            onOpenAchievementsFromStage(previewPurchaseState.previewItem)
                        }
                    )
                }
            }

            if (purchaseCelebrationItem != null) {
                PurchaseCelebrationOverlay(
                    item = purchaseCelebrationItem,
                    onConsume = onConsumeCelebration,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(20f)
                )
            }
        }
    }
}

@Composable
private fun FittingRoomFloatingChip(
    onClearPreview: () -> Unit
) {
    Box(
        modifier = Modifier
            .defaultMinSize(
                minWidth = AvatarDesignTokens.MinTouchTarget,
                minHeight = AvatarDesignTokens.MinTouchTarget
            )
            .clickable(role = Role.Button, onClick = onClearPreview)
            .semantics(mergeDescendants = true) {
                contentDescription = "Limpar Modo Provador e voltar ao visual equipado"
                stateDescription = "Modo Provador ativo"
            }
            .testTag("fitting-room-chip"),
        contentAlignment = Alignment.Center
    ) {
        TactileToySurface(
            shape = AvatarDesignTokens.PillShape,
            containerColor = AvatarDesignTokens.PaperCream,
            borderColor = AvatarDesignTokens.PlumInk,
            shadowColor = AvatarDesignTokens.TangerineShadow,
            baseDepth = 3.dp,
            pressedDepth = 1.dp,
            onClick = null
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Modo Provador",
                    color = AvatarDesignTokens.TangerineInk,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp
                )
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(AvatarDesignTokens.TangerineTint)
                        .border(BorderStroke(1.2.dp, AvatarDesignTokens.PlumInk), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = null,
                        tint = AvatarDesignTokens.TangerineInk,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StageDynamicPurchaseBar(
    actionState: PreviewPurchaseActionState,
    isComparingOriginal: Boolean,
    onCompareOriginalChange: (Boolean) -> Unit,
    onBuy: () -> Unit,
    onOpenAchievements: () -> Unit
) {
    val item = actionState.previewItem

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FittingDockShape)
            .background(AvatarDesignTokens.PaperCream.copy(alpha = 0.94f))
            .border(BorderStroke(2.dp, AvatarDesignTokens.PlumInk), FittingDockShape)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TactileToyHoldButton(
            isHolding = isComparingOriginal,
            onHoldChanged = onCompareOriginalChange,
            accessibilityLabel = "Ver Original",
            accessibilityState = if (isComparingOriginal) {
                "Mostrando visual atual equipado"
            } else {
                "Segure para comparar com a roupa atual"
            },
            containerColor = AvatarDesignTokens.SoftSand,
            holdingContainerColor = AvatarDesignTokens.TangerineTint,
            shadowColor = AvatarDesignTokens.PlumShadowSoft,
            contentColor = AvatarDesignTokens.PlumInk,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            modifier = Modifier.testTag("stage-compare-original-button")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = null,
                    tint = if (isComparingOriginal) AvatarDesignTokens.TangerineInk else AvatarDesignTokens.PlumInk,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Ver Original",
                    color = AvatarDesignTokens.PlumInk,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }

        if (actionState.canBuyNow) {
            TactileToyButton(
                onClick = onBuy,
                containerColor = AvatarDesignTokens.MeadowGreen,
                shadowColor = AvatarDesignTokens.MeadowGreenShadow,
                contentColor = AvatarDesignTokens.PaperCream,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                hapticType = HapticFeedbackType.LongPress,
                modifier = Modifier
                    .weight(1f)
                    .testTag("stage-buy-button")
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Comprar ${item.name} por ${item.priceInPoints} pontos"
                        stateDescription = "Disponível por ${item.priceInPoints} estrelas"
                    }
            ) {
                Icon(
                    imageVector = Icons.Rounded.ShoppingBag,
                    contentDescription = null,
                    tint = AvatarDesignTokens.PaperCream,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Comprar por ${item.priceInPoints} pontos",
                    color = AvatarDesignTokens.PaperCream,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            val labelText = if (actionState.missingPoints > 0) {
                "Faltam ${actionState.missingPoints} pontos! Toque para ver Conquistas"
            } else {
                "Conquista especial! Toque para ver Conquistas"
            }
            TactileToyButton(
                onClick = onOpenAchievements,
                containerColor = AvatarDesignTokens.HoneyGoldTint,
                shadowColor = AvatarDesignTokens.HoneyGoldShadow,
                contentColor = AvatarDesignTokens.LockAmberInk,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("stage-missing-points-button")
                    .semantics(mergeDescendants = true) {
                        contentDescription = labelText
                        stateDescription = if (actionState.missingPoints > 0) {
                            "Faltam ${actionState.missingPoints} estrelas"
                        } else {
                            "Bloqueado por conquista especial"
                        }
                    }
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = AvatarDesignTokens.LockAmberInk,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = labelText,
                    color = AvatarDesignTokens.LockAmberInk,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PurchaseCelebrationOverlay(
    item: AvatarShopItem,
    onConsume: () -> Unit,
    modifier: Modifier = Modifier
) {
    val burstProgress = remember(item.id) { Animatable(0f) }
    LaunchedEffect(item.id) {
        burstProgress.snapTo(0f)
        burstProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1200, easing = LinearEasing)
        )
        delay(1200)
        onConsume()
    }

    val confettiColors = remember {
        listOf(
            LudikoStarBorder,
            LudikoLilacPrimary,
            LudikoSage,
            LudikoTealHover,
            LudikoRose,
            LudikoOrange
        )
    }
    val rarityTokens = item.rarity.toStickerTokens()

    Box(
        modifier = modifier
            .background(LudikoInkPrimary.copy(alpha = 0.65f))
            .clickable(role = Role.Button, onClick = onConsume)
            .semantics(mergeDescendants = true) {
                contentDescription = "Novo item conquistado: ${item.name}, raridade ${item.rarity.displayName}. Toque para continuar."
            }
            .testTag("purchase-celebration-overlay"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val progress = burstProgress.value
            val origin = Offset(size.width * 0.5f, size.height * 0.48f)
            val maxRadius = minOf(size.width, size.height) * 0.56f
            for (index in 0 until 24) {
                val angleRad = Math.toRadians((index * 15.0) + (progress * 35.0))
                val distance = maxRadius * (0.18f + 0.82f * progress)
                val x = origin.x + (cos(angleRad) * distance).toFloat()
                val y = origin.y + (sin(angleRad) * distance).toFloat() + (progress * progress * 28f)
                val particleColor = confettiColors[index % confettiColors.size]
                    .copy(alpha = (1f - progress * 0.55f).coerceIn(0f, 1f))
                drawCircle(
                    color = particleColor,
                    radius = if (index % 2 == 0) 9f else 6f,
                    center = Offset(x, y)
                )
            }
        }

        TactileToySurface(
            shape = CelebrationCardShape,
            containerColor = AvatarDesignTokens.PaperCream,
            borderColor = AvatarDesignTokens.PlumInk,
            shadowColor = rarityTokens.bottomShadowColor,
            baseDepth = 5.dp,
            pressedDepth = 5.dp,
            onClick = null,
            modifier = Modifier.padding(horizontal = 26.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AvatarDesignTokens.HoneyGoldShadow,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Novo item conquistado!",
                        color = AvatarDesignTokens.PlumInk,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(rarityTokens.backgroundColor)
                        .border(BorderStroke(2.dp, AvatarDesignTokens.PlumInk), RoundedCornerShape(18.dp))
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AvatarItemThumbnail(item = item)
                }

                Text(
                    text = item.name,
                    color = AvatarDesignTokens.PlumInk,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center
                )

                RarityStickerBadge(rarity = item.rarity)
            }
        }
    }
}
