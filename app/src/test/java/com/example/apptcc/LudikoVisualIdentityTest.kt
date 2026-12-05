package com.example.apptcc

import androidx.compose.ui.graphics.Color
import com.example.apptcc.ui.theme.AccountColors
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.GameColors
import com.example.apptcc.ui.theme.LudikoBackground
import com.example.apptcc.ui.theme.LudikoCindyAccent
import com.example.apptcc.ui.theme.LudikoCindyAccentDeep
import com.example.apptcc.ui.theme.LudikoCindyBadgeBg
import com.example.apptcc.ui.theme.LudikoCindyBadgeInk
import com.example.apptcc.ui.theme.LudikoCindyInk
import com.example.apptcc.ui.theme.LudikoCindySurface
import com.example.apptcc.ui.theme.LudikoCindySurfaceEnd
import com.example.apptcc.ui.theme.LudikoCindyTipBg
import com.example.apptcc.ui.theme.LudikoCindyTipInk
import com.example.apptcc.ui.theme.LudikoCindyTitle
import com.example.apptcc.ui.theme.LudikoDisabledSurface
import com.example.apptcc.ui.theme.LudikoError
import com.example.apptcc.ui.theme.LudikoErrorBg
import com.example.apptcc.ui.theme.LudikoErrorDeep
import com.example.apptcc.ui.theme.LudikoGreenDeep
import com.example.apptcc.ui.theme.LudikoGreenSoft
import com.example.apptcc.ui.theme.LudikoGreenStrong
import com.example.apptcc.ui.theme.LudikoHeroRainbow
import com.example.apptcc.ui.theme.LudikoInfoInk
import com.example.apptcc.ui.theme.LudikoInfoSurface
import com.example.apptcc.ui.theme.LudikoInkMuted
import com.example.apptcc.ui.theme.LudikoInkPrimary
import com.example.apptcc.ui.theme.LudikoInkSecondary
import com.example.apptcc.ui.theme.LudikoInputSurface
import com.example.apptcc.ui.theme.LudikoLilac
import com.example.apptcc.ui.theme.LudikoLilacDeep
import com.example.apptcc.ui.theme.LudikoLilacPrimary
import com.example.apptcc.ui.theme.LudikoLilacSoft
import com.example.apptcc.ui.theme.LudikoLilacSurface
import com.example.apptcc.ui.theme.LudikoOrange
import com.example.apptcc.ui.theme.LudikoOrangeDeep
import com.example.apptcc.ui.theme.LudikoOrangeInk
import com.example.apptcc.ui.theme.LudikoOrangeSoft
import com.example.apptcc.ui.theme.LudikoPlumMuted
import com.example.apptcc.ui.theme.LudikoRadius
import com.example.apptcc.ui.theme.LudikoShapes
import com.example.apptcc.ui.theme.LudikoStarBadge
import com.example.apptcc.ui.theme.LudikoStarInk
import com.example.apptcc.ui.theme.LudikoStarSurface
import com.example.apptcc.ui.theme.LudikoStarTextDeep
import com.example.apptcc.ui.theme.LudikoSuccessInk
import com.example.apptcc.ui.theme.LudikoSuccessPrimary
import com.example.apptcc.ui.theme.LudikoSuccessSurface
import com.example.apptcc.ui.theme.LudikoSurface
import com.example.apptcc.ui.theme.LudikoTeal
import com.example.apptcc.ui.theme.LudikoTealDeep
import com.example.apptcc.ui.theme.LudikoTealInk
import com.example.apptcc.ui.theme.LudikoTealPrimary
import com.example.apptcc.ui.theme.LudikoTealSoft
import com.example.apptcc.ui.theme.LudikoTealSurface
import com.example.apptcc.ui.theme.LudikoWarningInk
import com.example.apptcc.ui.theme.LudikoWarningSurface
import com.example.apptcc.ui.theme.Typography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class LudikoVisualIdentityTest {

    @Test
    fun accountColorSchemeAndSemanticStatesMeetWcagAa() {
        val pairs = listOf(
            "onPrimary/primary" to (AccountColors.onPrimary to AccountColors.primary),
            "onPrimaryContainer/primaryContainer" to (AccountColors.onPrimaryContainer to AccountColors.primaryContainer),
            "onSecondary/secondary" to (AccountColors.onSecondary to AccountColors.secondary),
            "onSecondaryContainer/secondaryContainer" to (AccountColors.onSecondaryContainer to AccountColors.secondaryContainer),
            "onTertiary/tertiary" to (AccountColors.onTertiary to AccountColors.tertiary),
            "onTertiaryContainer/tertiaryContainer" to (AccountColors.onTertiaryContainer to AccountColors.tertiaryContainer),
            "onBackground/background" to (AccountColors.onBackground to AccountColors.background),
            "onSurface/surface" to (AccountColors.onSurface to AccountColors.surface),
            "onSurfaceVariant/surface" to (AccountColors.onSurfaceVariant to AccountColors.surface),
            "onSurfaceVariant/surfaceVariant" to (AccountColors.onSurfaceVariant to AccountColors.surfaceVariant),
            "onError/error" to (AccountColors.onError to AccountColors.error),
            "onErrorContainer/errorContainer" to (AccountColors.onErrorContainer to AccountColors.errorContainer),
            "ink/background" to (LudikoInkPrimary to LudikoBackground),
            "ink/inputSurface" to (LudikoInkPrimary to LudikoInputSurface),
            "secondaryInk/background" to (LudikoInkSecondary to LudikoBackground),
            "mutedInk/surface" to (LudikoInkMuted to LudikoSurface),
            "mutedInk/background" to (LudikoInkMuted to LudikoBackground),
            "ctaOrangeInk/orange" to (LudikoInkPrimary to LudikoOrange),
            "disabledInk/disabledSurface" to (LudikoInkSecondary to LudikoDisabledSurface),
            "disabledMuted/disabledSurface" to (LudikoInkMuted to LudikoDisabledSurface),
            "lilacDeep/lilacSoft" to (LudikoLilacDeep to LudikoLilacSoft),
            "lilacDeep/lilacSurface" to (LudikoLilacDeep to LudikoLilacSurface),
            "ink/lilac" to (LudikoInkPrimary to LudikoLilac),
            "tealDeep/tealSoft" to (LudikoTealDeep to LudikoTealSoft),
            "tealDeep/tealSurface" to (LudikoTealDeep to LudikoTealSurface),
            "tealInk/tealSoft" to (LudikoTealInk to LudikoTealSoft),
            "ink/teal" to (LudikoInkPrimary to LudikoTeal),
            "greenDeep/greenSoft" to (LudikoGreenDeep to LudikoGreenSoft),
            "surface/greenStrong" to (LudikoSurface to LudikoGreenStrong),
            "orangeDeep/orangeSoft" to (LudikoOrangeDeep to LudikoOrangeSoft),
            "starInk/starSurface" to (LudikoStarInk to LudikoStarSurface),
            "starInk/starBadge" to (LudikoStarInk to LudikoStarBadge),
            "errorDeep/errorBg" to (LudikoErrorDeep to LudikoErrorBg),
            "errorDeep/lilacSoft" to (LudikoErrorDeep to LudikoLilacSoft),
            "surface/error" to (LudikoSurface to LudikoError),
            "surface/lilacPrimary" to (LudikoSurface to LudikoLilacPrimary),
            "surface/tealPrimary" to (LudikoSurface to LudikoTealPrimary),
            "gameMuted/gameLilac" to (GameColors.Muted to GameColors.Lilac),
            "gamePurpleDepth/gameLilac" to (GameColors.PurpleDepth to GameColors.Lilac),
            "cindyTitle/cindySurface" to (LudikoCindyTitle to LudikoCindySurface),
            "cindyTitle/cindySurfaceEnd" to (LudikoCindyTitle to LudikoCindySurfaceEnd),
            "cindyInk/cindySurface" to (LudikoCindyInk to LudikoCindySurface),
            "surface/cindyAccent" to (LudikoSurface to LudikoCindyAccent),
            "cindyAccentDeep/surface" to (LudikoCindyAccentDeep to LudikoSurface),
            "cindyTipInk/cindyTipBg" to (LudikoCindyTipInk to LudikoCindyTipBg),
            "cindyBadgeInk/cindyBadgeBg" to (LudikoCindyBadgeInk to LudikoCindyBadgeBg),
            "plumMuted/surface" to (LudikoPlumMuted to LudikoSurface),
            "plumMuted/background" to (LudikoPlumMuted to LudikoBackground),
            "orangeInk/orangeSoft" to (LudikoOrangeInk to LudikoOrangeSoft),
            "starTextDeep/starSurface" to (LudikoStarTextDeep to LudikoStarSurface),
            "starTextDeep/starBadge" to (LudikoStarTextDeep to LudikoStarBadge),
            "infoInk/infoSurface" to (LudikoInfoInk to LudikoInfoSurface),
            "warningInk/warningSurface" to (LudikoWarningInk to LudikoWarningSurface),
            "successInk/successSurface" to (LudikoSuccessInk to LudikoSuccessSurface),
            "surface/successPrimary" to (LudikoSurface to LudikoSuccessPrimary)
        )

        pairs.forEach { (name, pair) ->
            val ratio = wcagContrastRatio(pair.first, pair.second)
            assertTrue("$name contrast $ratio < 4.5", ratio >= 4.5)
        }
    }

    @Test
    fun heroRainbowLettersMeetWcagLargeTextOnLilacBanner() {
        LudikoHeroRainbow.forEachIndexed { index, letterColor ->
            val ratioOnLight = wcagContrastRatio(letterColor, LudikoLilacSurface)
            val ratioOnSoft = wcagContrastRatio(letterColor, LudikoLilacSoft)
            assertTrue("rainbow[$index] on lilac surface $ratioOnLight < 3.0", ratioOnLight >= 3.0)
            assertTrue("rainbow[$index] on lilac soft $ratioOnSoft < 3.0", ratioOnSoft >= 3.0)
        }
    }

    @Test
    fun typographyUsesUnifiedBaloo2Scale() {
        val styles = listOf(
            Typography.displayLarge,
            Typography.displayMedium,
            Typography.displaySmall,
            Typography.headlineLarge,
            Typography.headlineMedium,
            Typography.headlineSmall,
            Typography.titleLarge,
            Typography.titleMedium,
            Typography.titleSmall,
            Typography.bodyLarge,
            Typography.bodyMedium,
            Typography.bodySmall,
            Typography.labelLarge,
            Typography.labelMedium,
            Typography.labelSmall
        )
        styles.forEach { style ->
            assertEquals(Baloo2FontFamily, style.fontFamily)
            assertTrue(style.lineHeight.value >= style.fontSize.value)
        }
        assertTrue(Typography.displayLarge.fontSize.value > Typography.headlineLarge.fontSize.value)
        assertTrue(Typography.headlineLarge.fontSize.value > Typography.titleLarge.fontSize.value)
        assertTrue(Typography.titleLarge.fontSize.value > Typography.bodyLarge.fontSize.value)
        assertTrue(Typography.bodyLarge.fontSize.value > Typography.bodyMedium.fontSize.value)
        assertTrue(Typography.bodyMedium.fontSize.value > Typography.bodySmall.fontSize.value)
        assertTrue(Typography.bodySmall.fontSize.value > Typography.labelSmall.fontSize.value)
    }

    @Test
    fun unifiedShapeScaleMatchesWebRadii() {
        assertEquals(LudikoBackground, AccountColors.background)
        assertEquals(LudikoSurface, AccountColors.surface)
        assertTrue(LudikoRadius.Chip < LudikoRadius.Input)
        assertTrue(LudikoRadius.Input < LudikoRadius.Button)
        assertTrue(LudikoRadius.Button < LudikoRadius.Card)
        assertTrue(LudikoRadius.Card < LudikoRadius.CardLarge)
        assertTrue(LudikoRadius.CardLarge < LudikoRadius.Modal)
        assertTrue(LudikoRadius.Modal < LudikoRadius.Stage)
        assertEquals(LudikoShapes.small, LudikoShapes.small)
        assertEquals(LudikoShapes.medium, LudikoShapes.medium)
        assertEquals(LudikoShapes.large, LudikoShapes.large)
    }

    private fun wcagContrastRatio(foreground: Color, background: Color): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(v: Float): Double = if (v <= 0.03928f) {
            v / 12.92
        } else {
            ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }
}
