package com.example.apptcc.avatar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.ui.theme.Baloo2FontFamily

@Composable
fun AvatarTopBar(
    pointsBalance: Int,
    hasUnclaimedAchievements: Boolean,
    unclaimedCount: Int,
    onOpenAchievements: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
) {
    val animatedPoints by animateIntAsState(
        targetValue = pointsBalance,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "avatarPointsBalance"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onBack != null) {
                TactileToyButton(
                    onClick = onBack,
                    shape = CircleShape,
                    containerColor = AvatarDesignTokens.SoftSand,
                    shadowColor = AvatarDesignTokens.PlumShadowSoft,
                    contentColor = AvatarDesignTokens.PlumInk,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .size(AvatarDesignTokens.MinTouchTarget)
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Voltar"
                            stateDescription = "Sair do camarim do avatar"
                        }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = AvatarDesignTokens.PlumInk,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            TactileToySurface(
                shape = AvatarDesignTokens.PillShape,
                containerColor = AvatarDesignTokens.HoneyGoldTint,
                borderColor = AvatarDesignTokens.PlumInk,
                shadowColor = AvatarDesignTokens.HoneyGoldShadow,
                baseDepth = 3.dp,
                pressedDepth = 3.dp,
                onClick = null,
                modifier = Modifier
                    .testTag("avatar-points-pill")
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Saldo de pontos de conquista: $pointsBalance estrelas"
                        stateDescription = "$pointsBalance estrelas disponíveis"
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stars,
                        contentDescription = null,
                        tint = AvatarDesignTokens.HoneyGoldShadow,
                        modifier = Modifier.size(22.dp)
                    )
                    AnimatedContent(
                        targetState = animatedPoints,
                        transitionSpec = {
                            if (targetState >= initialState) {
                                (slideInVertically { height -> height } + fadeIn()) togetherWith
                                    (slideOutVertically { height -> -height } + fadeOut())
                            } else {
                                (slideInVertically { height -> -height } + fadeIn()) togetherWith
                                    (slideOutVertically { height -> height } + fadeOut())
                            }
                        },
                        label = "pointsCounterSlide"
                    ) { value ->
                        Text(
                            text = "$value",
                            color = AvatarDesignTokens.PlumInk,
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp
                        )
                    }
                    Text(
                        text = "pts",
                        color = AvatarDesignTokens.LockAmberInk,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Box(contentAlignment = Alignment.TopEnd) {
            TactileToyButton(
                onClick = onOpenAchievements,
                shape = AvatarDesignTokens.PillShape,
                containerColor = AvatarDesignTokens.BerryPlum,
                shadowColor = AvatarDesignTokens.BerryPlumShadow,
                contentColor = AvatarDesignTokens.PaperCream,
                contentPadding = PaddingValues(horizontal = 15.dp, vertical = 8.dp),
                modifier = Modifier
                    .testTag("avatar-achievements-button")
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Abrir painel de Conquistas"
                        stateDescription = if (hasUnclaimedAchievements) {
                            "$unclaimedCount conquistas prontas para resgate"
                        } else {
                            "Ver progresso das conquistas"
                        }
                    }
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = AvatarDesignTokens.HoneyGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Conquistas",
                    color = AvatarDesignTokens.PaperCream,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            }

            if (hasUnclaimedAchievements) {
                Box(
                    modifier = Modifier
                        .offset(x = 4.dp, y = (-3).dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(AvatarDesignTokens.CoralAlert)
                        .border(BorderStroke(1.8.dp, AvatarDesignTokens.PlumInk), CircleShape)
                        .testTag("achievements-red-badge")
                        .semantics {
                            contentDescription = "$unclaimedCount conquistas prontas para resgate"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (unclaimedCount > 9) "9+" else "$unclaimedCount",
                        color = AvatarDesignTokens.PaperCream,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
