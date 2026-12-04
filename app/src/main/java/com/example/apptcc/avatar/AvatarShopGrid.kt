package com.example.apptcc.avatar

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.ui.theme.Baloo2FontFamily

private val StickerArtFrameShape = RoundedCornerShape(15.dp)
private val StickerLabelShape = RoundedCornerShape(12.dp)
private val StickerStitchEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

@Composable
fun AvatarShopGrid(
    items: List<AvatarShopItem>,
    unlockedItemIds: Set<String>,
    equippedItemIdForCategory: String?,
    previewItemIdForCategory: String?,
    satisfiedAchievementIds: Set<String>,
    onItemClick: (AvatarShopItem) -> Unit,
    modifier: Modifier = Modifier,
    rarityVisualStyles: Map<ItemRarity, RarityVisualStyle> = defaultRarityVisualStyles(),
    achievementsById: Map<String, AchievementProgress> = emptyMap()
) {
    if (items.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Novos itens mágicos chegarão em breve!",
                color = AvatarDesignTokens.PlumInkMuted,
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier
            .fillMaxSize()
            .testTag("avatar-shop-grid"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(
            items = items,
            key = { it.id },
            contentType = { "wardrobe_sticker_card" }
        ) { item ->
            val isOwned = item.id in unlockedItemIds
            val isEquipped = equippedItemIdForCategory == item.id && previewItemIdForCategory == null
            val isPreviewing = previewItemIdForCategory == item.id
            val isAchievementLocked = !isOwned &&
                !item.requiredAchievementId.isNullOrBlank() &&
                item.requiredAchievementId !in satisfiedAchievementIds
            val requiredAchievementTitle = item.requiredAchievementId
                ?.let { achievementsById[it]?.title }

            WardrobeItemCard(
                item = item,
                isOwned = isOwned,
                isEquipped = isEquipped,
                isPreviewing = isPreviewing,
                isAchievementLocked = isAchievementLocked,
                requiredAchievementTitle = requiredAchievementTitle,
                rarityStyle = rarityVisualStyles[item.rarity],
                onClick = { onItemClick(item) }
            )
        }
    }
}

@Composable
fun AvatarItemCard(
    item: AvatarShopItem,
    isOwned: Boolean,
    isEquipped: Boolean,
    isPreviewing: Boolean,
    isAchievementLocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rarityStyle: RarityVisualStyle? = null
) {
    WardrobeItemCard(
        item = item,
        isOwned = isOwned,
        isEquipped = isEquipped,
        isPreviewing = isPreviewing,
        isAchievementLocked = isAchievementLocked,
        requiredAchievementTitle = null,
        onClick = onClick,
        modifier = modifier,
        rarityStyle = rarityStyle
    )
}

@Composable
fun WardrobeItemCard(
    item: AvatarShopItem,
    isOwned: Boolean,
    isEquipped: Boolean,
    isPreviewing: Boolean,
    isAchievementLocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    requiredAchievementTitle: String? = null,
    rarityStyle: RarityVisualStyle? = null
) {
    val stickerTokens = item.rarity.toStickerTokens()
    val activeHighlight = isEquipped || isPreviewing
    val multiplier = rarityStyle?.visualHighlightMultiplier ?: item.rarity.visualHighlightMultiplier
    val targetScale = if (activeHighlight) {
        (1.0f + (multiplier - 1.0f) * 0.16f).coerceAtMost(1.04f)
    } else {
        1.0f
    }
    val cardScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "wardrobeCardScale"
    )

    val bottomShadowColor = when {
        isEquipped -> AvatarDesignTokens.MeadowGreenShadow
        isPreviewing -> AvatarDesignTokens.TangerineShadow
        else -> stickerTokens.bottomShadowColor
    }
    val cardContainerColor = when {
        isEquipped -> AvatarDesignTokens.MeadowGreenTint
        isPreviewing -> AvatarDesignTokens.TangerineTint
        else -> stickerTokens.backgroundColor
    }
    val stitchColor = when {
        isEquipped -> AvatarDesignTokens.MeadowGreen
        isPreviewing -> AvatarDesignTokens.TangerineToy
        else -> stickerTokens.stitchColor
    }

    val accessibilityState = when {
        isEquipped -> "Equipado"
        isPreviewing -> "Experimentando no provador"
        isAchievementLocked -> if (!requiredAchievementTitle.isNullOrBlank()) {
            "Bloqueado pela conquista $requiredAchievementTitle"
        } else {
            "Bloqueado por conquista especial"
        }
        isOwned -> "No armário"
        item.priceInPoints == 0 -> "Disponível gratuitamente"
        else -> "Disponível por ${item.priceInPoints} estrelas"
    }

    TactileToySurface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(
                minWidth = AvatarDesignTokens.MinTouchTarget,
                minHeight = AvatarDesignTokens.MinTouchTarget
            )
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .semantics(mergeDescendants = true) {
                contentDescription = "${item.name}, item ${item.rarity.displayName}"
                stateDescription = accessibilityState
            }
            .testTag("shop-item-${item.id}"),
        shape = AvatarDesignTokens.CardShape,
        containerColor = cardContainerColor,
        borderColor = AvatarDesignTokens.PlumInk,
        shadowColor = bottomShadowColor,
        baseDepth = AvatarDesignTokens.ToyBaseDepth,
        pressedDepth = AvatarDesignTokens.ToyPressedDepth,
        role = Role.Button,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val inset = 4.dp.toPx()
                    val corner = 18.dp.toPx()
                    drawRoundRect(
                        color = stitchColor.copy(alpha = 0.55f),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = CornerRadius(corner, corner),
                        style = Stroke(width = 1.2.dp.toPx(), pathEffect = StickerStitchEffect)
                    )
                }
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .clip(StickerArtFrameShape)
                    .background(AvatarDesignTokens.PaperCream)
                    .border(BorderStroke(1.5.dp, AvatarDesignTokens.PlumInk), StickerArtFrameShape)
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                AvatarItemThumbnail(
                    item = item,
                    modifier = Modifier.size(54.dp)
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(2.dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(stickerTokens.topBorderColor)
                        .border(BorderStroke(1.2.dp, AvatarDesignTokens.PlumInk), CircleShape)
                )

                if (isAchievementLocked) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(21.dp)
                            .clip(CircleShape)
                            .background(AvatarDesignTokens.LockAmberBg)
                            .border(BorderStroke(1.3.dp, AvatarDesignTokens.PlumInk), CircleShape)
                            .testTag("item-lock-${item.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = AvatarDesignTokens.LockAmberInk,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                } else if (isPreviewing) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(21.dp)
                            .clip(CircleShape)
                            .background(AvatarDesignTokens.TangerineTint)
                            .border(BorderStroke(1.3.dp, AvatarDesignTokens.PlumInk), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = AvatarDesignTokens.TangerineInk,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Text(
                text = item.name,
                color = AvatarDesignTokens.PlumInk,
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.5.sp,
                lineHeight = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            WardrobeBottomStatusTag(
                isEquipped = isEquipped,
                isOwned = isOwned,
                isPreviewing = isPreviewing,
                isAchievementLocked = isAchievementLocked,
                requiredAchievementTitle = requiredAchievementTitle,
                priceInPoints = item.priceInPoints
            )
        }
    }
}

@Composable
private fun WardrobeBottomStatusTag(
    isEquipped: Boolean,
    isOwned: Boolean,
    isPreviewing: Boolean,
    isAchievementLocked: Boolean,
    requiredAchievementTitle: String?,
    priceInPoints: Int
) {
    when {
        isEquipped -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(StickerLabelShape)
                    .background(AvatarDesignTokens.MeadowGreenTint)
                    .border(BorderStroke(1.4.dp, AvatarDesignTokens.PlumInk), StickerLabelShape)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = AvatarDesignTokens.MeadowGreenInk,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "Equipado",
                    color = AvatarDesignTokens.MeadowGreenInk,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }

        isOwned -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(StickerLabelShape)
                    .background(AvatarDesignTokens.BerryPlumTint)
                    .border(BorderStroke(1.4.dp, AvatarDesignTokens.PlumInk), StickerLabelShape)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No Armário",
                    color = AvatarDesignTokens.BerryPlumInk,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        isAchievementLocked -> {
            val lockLabel = requiredAchievementTitle
                ?.substringBefore(" ")
                ?.takeIf { it.length in 3..9 }
                ?.let { "Meta: $it" }
                ?: "Conquista"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(StickerLabelShape)
                    .background(AvatarDesignTokens.LockAmberBg)
                    .border(BorderStroke(1.4.dp, AvatarDesignTokens.PlumInk), StickerLabelShape)
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = AvatarDesignTokens.LockAmberInk,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = lockLabel,
                    color = AvatarDesignTokens.LockAmberInk,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        else -> {
            val pillBg = if (isPreviewing) {
                AvatarDesignTokens.TangerineTint
            } else {
                AvatarDesignTokens.HoneyGoldTint
            }
            val pillInk = if (isPreviewing) {
                AvatarDesignTokens.TangerineInk
            } else {
                AvatarDesignTokens.LockAmberInk
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(StickerLabelShape)
                    .background(pillBg)
                    .border(BorderStroke(1.4.dp, AvatarDesignTokens.PlumInk), StickerLabelShape)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = AvatarDesignTokens.HoneyGoldShadow,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (priceInPoints == 0) "Grátis" else "$priceInPoints",
                    color = pillInk,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }
    }
}
