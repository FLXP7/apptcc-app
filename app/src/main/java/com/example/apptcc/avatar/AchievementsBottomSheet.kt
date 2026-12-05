package com.example.apptcc.avatar

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.ui.theme.Baloo2FontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementsBottomSheet(
    achievements: List<AchievementProgress>,
    pointsBalance: Int,
    onClaimReward: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AvatarDesignTokens.PaperCream,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        modifier = Modifier.testTag("achievements-bottom-sheet")
    ) {
        AchievementsSheetContent(
            achievements = achievements,
            pointsBalance = pointsBalance,
            onClaimReward = onClaimReward
        )
    }
}

@Composable
internal fun AchievementsSheetContent(
    achievements: List<AchievementProgress>,
    pointsBalance: Int,
    onClaimReward: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "claimRewardPulse")
    val claimPulseScale by pulseTransition.animateFloat(
        initialValue = 0.99f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 560, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "claimPulseScale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(AvatarDesignTokens.HoneyGoldTint)
                        .border(BorderStroke(2.dp, AvatarDesignTokens.PlumInk), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = AvatarDesignTokens.LockAmberInk,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column {
                    Text(
                        text = "Suas Conquistas",
                        color = AvatarDesignTokens.PlumInk,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp
                    )
                    Text(
                        text = "Jogue e ganhe estrelas para o seu avatar!",
                        color = AvatarDesignTokens.PlumInkMuted,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(AvatarDesignTokens.PillShape)
                    .background(AvatarDesignTokens.HoneyGoldTint)
                    .border(BorderStroke(1.8.dp, AvatarDesignTokens.PlumInk), AvatarDesignTokens.PillShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = AvatarDesignTokens.HoneyGoldShadow,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$pointsBalance",
                        color = AvatarDesignTokens.PlumInk,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = achievements,
                key = { it.id },
                contentType = { "achievement_progress_card" }
            ) { achievement ->
                AchievementProgressCard(
                    achievement = achievement,
                    claimPulseScale = claimPulseScale,
                    onClaimReward = { onClaimReward(achievement.id) }
                )
            }
        }
    }
}

@Composable
private fun AchievementProgressCard(
    achievement: AchievementProgress,
    claimPulseScale: Float,
    onClaimReward: () -> Unit
) {
    val isReadyToClaim = achievement.isClaimable
    val containerColor = when {
        isReadyToClaim -> AvatarDesignTokens.HoneyGoldTint
        achievement.isClaimed -> AvatarDesignTokens.MeadowGreenTint
        else -> AvatarDesignTokens.SoftSand
    }
    val shadowColor = when {
        isReadyToClaim -> AvatarDesignTokens.HoneyGoldShadow
        achievement.isClaimed -> AvatarDesignTokens.MeadowGreenShadow
        else -> AvatarDesignTokens.PlumShadowSoft
    }

    TactileToySurface(
        shape = AvatarDesignTokens.CardShape,
        containerColor = containerColor,
        borderColor = AvatarDesignTokens.PlumInk,
        shadowColor = shadowColor,
        baseDepth = 4.dp,
        pressedDepth = 4.dp,
        onClick = null,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("achievement-card-${achievement.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(AvatarDesignTokens.PaperCream)
                        .border(BorderStroke(1.8.dp, AvatarDesignTokens.PlumInk), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = resolveAchievementIcon(achievement.iconName),
                        contentDescription = null,
                        tint = if (achievement.isClaimed) AvatarDesignTokens.MeadowGreenInk else AvatarDesignTokens.BerryPlum,
                        modifier = Modifier.size(23.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = achievement.title,
                        color = AvatarDesignTokens.PlumInk,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    )
                    Text(
                        text = achievement.description,
                        color = AvatarDesignTokens.PlumInkMuted,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        lineHeight = 17.sp
                    )
                }

                if (achievement.isClaimed) {
                    Row(
                        modifier = Modifier
                            .clip(AvatarDesignTokens.PillShape)
                            .background(AvatarDesignTokens.PaperCream)
                            .border(BorderStroke(1.5.dp, AvatarDesignTokens.PlumInk), AvatarDesignTokens.PillShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = AvatarDesignTokens.MeadowGreenInk,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Resgatado",
                            color = AvatarDesignTokens.MeadowGreenInk,
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        )
                    }
                } else if (!isReadyToClaim) {
                    Box(
                        modifier = Modifier
                            .clip(AvatarDesignTokens.PillShape)
                            .background(AvatarDesignTokens.PaperCream)
                            .border(BorderStroke(1.5.dp, AvatarDesignTokens.PlumInk), AvatarDesignTokens.PillShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "+${achievement.rewardPoints} pts",
                            color = AvatarDesignTokens.BerryPlumInk,
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { achievement.progressFraction },
                    color = if (achievement.isRequirementSatisfied) AvatarDesignTokens.MeadowGreen else AvatarDesignTokens.BerryPlum,
                    trackColor = AvatarDesignTokens.WarmParchment,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(AvatarDesignTokens.PillShape)
                        .border(BorderStroke(1.dp, AvatarDesignTokens.PlumInk), AvatarDesignTokens.PillShape)
                )
                Text(
                    text = "${achievement.currentProgress}/${achievement.maxProgress}",
                    color = AvatarDesignTokens.PlumInk,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp
                )
            }

            if (isReadyToClaim) {
                TactileToyButton(
                    onClick = onClaimReward,
                    containerColor = AvatarDesignTokens.MeadowGreen,
                    shadowColor = AvatarDesignTokens.MeadowGreenShadow,
                    contentColor = AvatarDesignTokens.PaperCream,
                    hapticType = HapticFeedbackType.LongPress,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = claimPulseScale
                            scaleY = claimPulseScale
                        }
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Resgatar ${achievement.rewardPoints} pontos da conquista ${achievement.title}"
                            stateDescription = "Conquista concluída e pronta para resgate"
                        }
                        .testTag("claim-achievement-${achievement.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AvatarDesignTokens.HoneyGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Resgatar +${achievement.rewardPoints} Pontos!",
                        color = AvatarDesignTokens.PaperCream,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

private fun resolveAchievementIcon(iconName: String): ImageVector = when (iconName.lowercase()) {
    "menu_book", "book", "ic_badge_letters", "ic_badge_book_star" -> Icons.AutoMirrored.Rounded.MenuBook
    "calculate", "math", "ic_badge_math_bolt", "ic_badge_shapes", "ic_badge_crown_math" -> Icons.Rounded.Calculate
    "ic_badge_leaf", "ic_badge_earth_shield" -> Icons.Rounded.Eco
    "ic_badge_streak_fire" -> Icons.Rounded.LocalFireDepartment
    "ic_badge_compass" -> Icons.Rounded.Explore
    "emoji_events", "trophy", "ic_badge_trophy_gold" -> Icons.Rounded.EmojiEvents
    else -> Icons.Rounded.Star
}
