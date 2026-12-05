package com.example.apptcc.avatar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.LudikoDisabledSurface
import com.example.apptcc.ui.theme.LudikoInkPrimary
import com.example.apptcc.ui.theme.LudikoInkSecondary
import com.example.apptcc.ui.theme.LudikoLilac
import com.example.apptcc.ui.theme.LudikoLilacDeep
import com.example.apptcc.ui.theme.LudikoLilacPrimary
import com.example.apptcc.ui.theme.LudikoLilacSurface
import com.example.apptcc.ui.theme.LudikoOrangeDeep
import com.example.apptcc.ui.theme.LudikoStarBadge
import com.example.apptcc.ui.theme.LudikoStarBorder
import com.example.apptcc.ui.theme.LudikoStarGold
import com.example.apptcc.ui.theme.LudikoStarInk
import com.example.apptcc.ui.theme.LudikoStarSurface
import com.example.apptcc.ui.theme.LudikoTealDeep
import com.example.apptcc.ui.theme.LudikoTealPrimary
import com.example.apptcc.ui.theme.LudikoTealSurface

private val OverlayEnterTransition = fadeIn(tween(250)) + scaleIn(
    animationSpec = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow
    )
)

private val AchievementBannerEnterTransition = slideInVertically(
    initialOffsetY = { it / 2 },
    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
)

private val PointsCounterAnimationSpec = tween<Int>(
    durationMillis = 900,
    easing = FastOutSlowInEasing
)

private val OverlayCardShape = RoundedCornerShape(32.dp)
private val PointsBadgeShape = RoundedCornerShape(20.dp)
private val AchievementBannerShape = RoundedCornerShape(22.dp)
private val UnlockedItemChipShape = RoundedCornerShape(12.dp)
private val ActionButtonShape = RoundedCornerShape(18.dp)

private val PointsBadgeGradient = Brush.horizontalGradient(
    colors = listOf(LudikoStarSurface, LudikoStarBadge)
)

private val OverlayBackdropColor = LudikoInkPrimary.copy(alpha = 0.6f)
private val OverlayCardBackgroundColor = LudikoStarSurface
private val OverlayCardBorderColor = LudikoStarBorder
private val StarEarnedColor = LudikoStarBorder
private val StarEarnedTextColor = LudikoInkPrimary
private val StarEmptyColor = LudikoDisabledSurface
private val StarEmptyTextColor = LudikoInkSecondary
private val TitleTextColor = LudikoInkPrimary
private val PointsBadgeTextColor = LudikoStarInk
private val AchievementBannerBackgroundColor = LudikoLilacSurface
private val AchievementBannerBorderColor = LudikoLilac
private val AchievementPrimaryColor = LudikoLilacPrimary
private val AchievementTitleColor = LudikoInkPrimary
private val AchievementRewardColor = LudikoLilacDeep
private val UnlockedChipBackgroundColor = LudikoTealSurface
private val UnlockedChipTextColor = LudikoTealDeep
private val ShopButtonColor = LudikoTealPrimary
private val SecondaryTextColor = LudikoInkSecondary
private val BreakdownPointsColor = LudikoOrangeDeep
private val BreakdownStarColor = LudikoStarGold

@Immutable
data class UnlockedAchievementBannerModel(
    val achievementId: String,
    val title: String,
    val rewardPoints: Int,
    val unlocksItemId: String?,
    val unlocksItemLabel: String?
)

@Immutable
data class PostMatchSummaryModel(
    val isVisible: Boolean,
    val starsEarnedInMatch: Int,
    val baseRewardPoints: Int = 15,
    val threeStarsBonusPoints: Int = 0,
    val dailyStreakBonusPoints: Int = 0,
    val unlockedAchievements: List<UnlockedAchievementBannerModel> = emptyList()
) {
    val totalMatchPoints: Int
        get() = baseRewardPoints + threeStarsBonusPoints + dailyStreakBonusPoints
}

@Composable
fun PostMatchAchievementOverlay(
    rewardState: PostMatchRewardUiState,
    onContinuePlayingClick: () -> Unit,
    onNavigateToAvatarWithHighlight: (achievementId: String?, previewItemId: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = remember(rewardState) { rewardState.toSummaryModel() }
    PostMatchAchievementOverlay(
        summary = summary,
        onPlayAgainClick = onContinuePlayingClick,
        onGoToAvatarClick = onNavigateToAvatarWithHighlight,
        modifier = modifier
    )
}

@Composable
fun PostMatchAchievementOverlay(
    summary: PostMatchSummaryModel,
    onPlayAgainClick: () -> Unit,
    onGoToAvatarClick: (achievementId: String?, itemHintId: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = summary.isVisible,
        enter = OverlayEnterTransition,
        modifier = modifier
            .fillMaxSize()
            .testTag("post-match-achievement-overlay")
    ) {
        val firstUnlocked = summary.unlockedAchievements.firstOrNull()
        val onPrimaryAvatarClick = remember(onGoToAvatarClick, firstUnlocked) {
            if (firstUnlocked != null) {
                {
                    onGoToAvatarClick(
                        firstUnlocked.achievementId,
                        firstUnlocked.unlocksItemId
                    )
                }
            } else {
                {
                    onGoToAvatarClick(null, null)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OverlayBackdropColor)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = OverlayCardShape,
                colors = CardDefaults.cardColors(containerColor = OverlayCardBackgroundColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 3.dp,
                        color = OverlayCardBorderColor,
                        shape = OverlayCardShape
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MatchStarsRow(starsEarnedInMatch = summary.starsEarnedInMatch)

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Missão Concluída!",
                        fontFamily = Baloo2FontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TitleTextColor
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    MatchPointsBadge(targetPoints = summary.totalMatchPoints)

                    Spacer(modifier = Modifier.height(14.dp))

                    RewardBreakdownRow(
                        label = "Partida concluída",
                        points = summary.baseRewardPoints
                    )
                    if (summary.threeStarsBonusPoints > 0) {
                        RewardBreakdownRow(
                            label = "Bónus de 3 Estrelas!",
                            points = summary.threeStarsBonusPoints
                        )
                    }
                    if (summary.dailyStreakBonusPoints > 0) {
                        RewardBreakdownRow(
                            label = "Ofensiva Diária Ativa!",
                            points = summary.dailyStreakBonusPoints
                        )
                    }

                    if (firstUnlocked != null) {
                        Spacer(modifier = Modifier.height(18.dp))

                        UnlockedAchievementBanner(achievement = firstUnlocked)

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = onPrimaryAvatarClick,
                            shape = ActionButtonShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AchievementPrimaryColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("post-match-claim-in-avatar-button")
                        ) {
                            Text(
                                text = "Resgatar e Ver no Avatar",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = AvatarDesignTokens.PaperCream
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                    } else {
                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = onPrimaryAvatarClick,
                            shape = ActionButtonShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShopButtonColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("post-match-open-shop-button")
                        ) {
                            Text(
                                text = "Ir para a Loja do Avatar",
                                fontFamily = Baloo2FontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = AvatarDesignTokens.PaperCream
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    OutlinedButton(
                        onClick = onPlayAgainClick,
                        shape = ActionButtonShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("post-match-continue-playing-button")
                    ) {
                        Text(
                            text = "Continuar a Jogar",
                            fontFamily = Baloo2FontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SecondaryTextColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchStarsRow(starsEarnedInMatch: Int) {
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (index in 0 until 3) {
            val isEarned = index < starsEarnedInMatch
            Box(
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .size(if (index == 1) 56.dp else 44.dp)
                    .clip(CircleShape)
                    .background(if (isEarned) StarEarnedColor else StarEmptyColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "★",
                    fontSize = if (index == 1) 30.sp else 22.sp,
                    color = if (isEarned) StarEarnedTextColor else StarEmptyTextColor
                )
            }
        }
    }
}

@Composable
private fun MatchPointsBadge(targetPoints: Int) {
    Box(
        modifier = Modifier
            .clip(PointsBadgeShape)
            .background(PointsBadgeGradient)
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        AnimatedMatchPointsText(targetPoints = targetPoints)
    }
}

@Composable
private fun AnimatedMatchPointsText(targetPoints: Int) {
    val animatedTotalPoints by animateIntAsState(
        targetValue = targetPoints,
        animationSpec = PointsCounterAnimationSpec,
        label = "match_points_counter"
    )
    Text(
        text = "+$animatedTotalPoints Estrelas de Conquista",
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = PointsBadgeTextColor
    )
}

@Composable
private fun UnlockedAchievementBanner(
    achievement: UnlockedAchievementBannerModel
) {
    val visibilityState = remember(achievement.achievementId) {
        MutableTransitionState(false).apply {
            targetState = true
        }
    }
    AnimatedVisibility(
        visibleState = visibilityState,
        enter = AchievementBannerEnterTransition
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AchievementBannerShape)
                .background(AchievementBannerBackgroundColor)
                .border(
                    width = 2.dp,
                    color = AchievementBannerBorderColor,
                    shape = AchievementBannerShape
                )
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "NOVA CONQUISTA DESBLOQUEADA!",
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AchievementPrimaryColor
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = achievement.title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AchievementTitleColor,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Prémio pronto para resgate: +${achievement.rewardPoints} Estrelas",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = AchievementRewardColor
            )
            if (achievement.unlocksItemLabel != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(UnlockedItemChipShape)
                        .background(UnlockedChipBackgroundColor)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Liberou na Loja: ${achievement.unlocksItemLabel}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = UnlockedChipTextColor
                    )
                }
            }
        }
    }
}

@Composable
private fun RewardBreakdownRow(
    label: String,
    points: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = SecondaryTextColor
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "+$points",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = BreakdownPointsColor
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "★",
                fontSize = 14.sp,
                color = BreakdownStarColor
            )
        }
    }
}
