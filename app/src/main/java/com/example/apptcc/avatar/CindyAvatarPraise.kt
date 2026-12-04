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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.ai.CindyActivity
import com.example.apptcc.ai.CindyAvatar
import com.example.apptcc.ai.CindyEmotion
import com.example.apptcc.ui.theme.Baloo2FontFamily
import java.io.File
import java.security.MessageDigest
import java.util.Locale

@Immutable
enum class CindyAvatarTriggerType {
    ACHIEVEMENT_CLAIMED,
    RARE_ITEM_PURCHASED
}

@Immutable
data class CindyAvatarBannerEvent(
    val eventId: Long,
    val message: String,
    val subtitle: String,
    val audioHash: String,
    val fallbackAudioHash: String,
    val emotion: CindyEmotion,
    val triggerType: CindyAvatarTriggerType
) {
    fun resolveBestLocalOrPrimaryHash(cacheDir: File?): String {
        if (cacheDir != null) {
            val primaryFile = File(cacheDir, "cindy_${audioHash}.mp3")
            if (primaryFile.exists() && primaryFile.length() > 0L) {
                return audioHash
            }
            val fallbackFile = File(cacheDir, "cindy_${fallbackAudioHash}.mp3")
            if (fallbackFile.exists() && fallbackFile.length() > 0L) {
                return fallbackAudioHash
            }
        }
        return audioHash
    }
}

object CindyAvatarPraiseCatalog {
    const val SEEDED_RENDER_VOICE_ID = "XrExE9yKIg1WjnnlVkGX"
    const val FALLBACK_DEFAULT_VOICE_ID = "cabLxBh81HurPAAJfEHo"

    private val WHITESPACE_REGEX = Regex("\\s+")
    private val HEX_DIGITS = charArrayOf(
        '0', '1', '2', '3', '4', '5', '6', '7',
        '8', '9', 'a', 'b', 'c', 'd', 'e', 'f'
    )

    private const val ACHIEVEMENT_CLAIMED_TEXT =
        "Uau, você desbloqueou uma nova conquista! Suas estrelas já estão brilhando na carteira!"
    private const val RARE_ITEM_UNLOCKED_TEXT =
        "Ficou incrível! Esse acessório raro combinou super bem com o seu avatar!"
    private const val LEGENDARY_ITEM_UNLOCKED_TEXT =
        "Inacreditável! Você conquistou um item lendário estudando e jogando! Estou muito orgulhosa de você!"

    fun normalizeTtsText(rawText: String): String =
        rawText.trim().replace(WHITESPACE_REGEX, " ").lowercase(Locale.ROOT)

    fun computeTtsAudioHash(
        rawText: String,
        voiceId: String = SEEDED_RENDER_VOICE_ID
    ): String {
        val resolvedVoice = voiceId.trim().ifEmpty { FALLBACK_DEFAULT_VOICE_ID }
        val normalized = normalizeTtsText(rawText)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$resolvedVoice:$normalized".toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (byte in digest) {
                val unsigned = byte.toInt() and 0xFF
                append(HEX_DIGITS[unsigned ushr 4])
                append(HEX_DIGITS[unsigned and 0x0F])
            }
        }
    }

    fun forAchievementClaim(
        achievement: AchievementProgress,
        eventId: Long
    ): CindyAvatarBannerEvent = CindyAvatarBannerEvent(
        eventId = eventId,
        message = ACHIEVEMENT_CLAIMED_TEXT,
        subtitle = "Conquista: ${achievement.title}",
        audioHash = computeTtsAudioHash(ACHIEVEMENT_CLAIMED_TEXT, SEEDED_RENDER_VOICE_ID),
        fallbackAudioHash = computeTtsAudioHash(ACHIEVEMENT_CLAIMED_TEXT, FALLBACK_DEFAULT_VOICE_ID),
        emotion = CindyEmotion.CELEBRATING,
        triggerType = CindyAvatarTriggerType.ACHIEVEMENT_CLAIMED
    )

    fun forItemPurchase(
        item: AvatarShopItem,
        eventId: Long
    ): CindyAvatarBannerEvent? {
        val (phrase, emotion) = when (item.rarity) {
            ItemRarity.COMUM -> return null
            ItemRarity.RARO -> RARE_ITEM_UNLOCKED_TEXT to CindyEmotion.HAPPY
            ItemRarity.EPICO -> RARE_ITEM_UNLOCKED_TEXT to CindyEmotion.EXCITED
            ItemRarity.LENDARIO -> LEGENDARY_ITEM_UNLOCKED_TEXT to CindyEmotion.CELEBRATING
        }
        return CindyAvatarBannerEvent(
            eventId = eventId,
            message = phrase,
            subtitle = "${item.rarity.displayName}: ${item.name}",
            audioHash = computeTtsAudioHash(phrase, SEEDED_RENDER_VOICE_ID),
            fallbackAudioHash = computeTtsAudioHash(phrase, FALLBACK_DEFAULT_VOICE_ID),
            emotion = emotion,
            triggerType = CindyAvatarTriggerType.RARE_ITEM_PURCHASED
        )
    }
}

@Composable
fun CindyStagePraiseBanner(
    event: CindyAvatarBannerEvent,
    activity: CindyActivity,
    onReplayAudio: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSpeaking = activity == CindyActivity.SPEAKING
    val waveTransition = rememberInfiniteTransition(label = "cindyStageBannerWave")
    val barOne by waveTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bannerWaveOne"
    )
    val barTwo by waveTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(170, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bannerWaveTwo"
    )

    TactileToySurface(
        shape = RoundedCornerShape(22.dp),
        containerColor = AvatarDesignTokens.PaperCream,
        borderColor = AvatarDesignTokens.PlumInk,
        shadowColor = if (isSpeaking) AvatarDesignTokens.MeadowGreenShadow else AvatarDesignTokens.BerryPlumShadow,
        baseDepth = 3.dp,
        pressedDepth = 1.dp,
        role = Role.Button,
        onClick = onReplayAudio,
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "Mensagem da Cindy: ${event.message}"
                stateDescription = if (isSpeaking) "Cindy falando, toque para pausar" else "Toque para ouvir a Cindy novamente"
            }
            .testTag("cindy-stage-praise-banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CindyAvatar(
                emotion = event.emotion,
                activity = activity,
                size = 42.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Cindy",
                        color = AvatarDesignTokens.BerryPlumInk,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    if (isSpeaking) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.height(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height((10f * barOne).dp)
                                    .background(AvatarDesignTokens.MeadowGreen, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height((10f * barTwo).dp)
                                    .background(AvatarDesignTokens.MeadowGreen, CircleShape)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = AvatarDesignTokens.BerryPlum,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = event.subtitle,
                        color = AvatarDesignTokens.PlumInkMuted,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = event.message,
                    color = AvatarDesignTokens.PlumInk,
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .defaultMinSize(
                        minWidth = AvatarDesignTokens.MinTouchTarget,
                        minHeight = AvatarDesignTokens.MinTouchTarget
                    )
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Fechar mensagem da Cindy"
                    }
                    .testTag("cindy-stage-banner-dismiss"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(AvatarDesignTokens.SoftSand)
                        .border(BorderStroke(1.4.dp, AvatarDesignTokens.PlumInk), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = AvatarDesignTokens.PlumInk,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
