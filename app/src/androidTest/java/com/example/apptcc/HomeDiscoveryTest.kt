package com.example.apptcc

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.espresso.Espresso.closeSoftKeyboard
import com.example.apptcc.ui.game.ChildAvatar
import com.example.apptcc.ui.home.*
import com.example.apptcc.ui.theme.AppTccTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.Before
import java.io.File

class HomeDiscoveryTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Before fun keepScreenAwake() {
        compose.activityRule.scenario.onActivity {
            it.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
    private val state = HomeUiState("Bia", 120, listOf(
        CategoryItemUi("Português", Icons.Rounded.MenuBook, Color(0xFFBDE0EB), "p"),
        CategoryItemUi("Matemática", Icons.Rounded.Calculate, Color(0xFFCBE6B4), "m"),
        CategoryItemUi("Conhecimentos gerais", Icons.Rounded.Public, Color(0xFFFADDD0), "g")
    ), listOf(
        ActivitySectionUi("Trilha de letras e sons", Color(0xFFBDE0EB), listOf(
            ActivityCardUi("Trem das Sílabas", "Vamos aprender!", "🚂", Color.White, "trem"),
            ActivityCardUi("Pescaria da Letra", "Vamos aprender!", "🎣", Color.White, "pesca")), "p", "letras"),
        ActivitySectionUi("Números divertidos", Color(0xFFCBE6B4), listOf(
            ActivityCardUi("Jardim dos Números", "Vamos aprender!", "🌻", Color.White, "jardim")), "m", "numeros"),
        ActivitySectionUi("Nosso mundo", Color(0xFFFADDD0), listOf(
            ActivityCardUi("Som dos Animais", "Vamos aprender!", "🐾", Color.White, "animais")), "g", "mundo")
    ), ChildAvatar("gato", "#E9D5FF"), "design-fixture")
    private fun shot(name: String) {
        compose.waitForIdle()
        compose.waitUntil(5_000) { compose.activity.hasWindowFocus() }
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.uiAutomation.waitForIdle(500, 5000)
        File(instrumentation.targetContext.getExternalFilesDir(null), name).outputStream().use {
            instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
    @Test fun discoveryNavigationUsesRealScoreAndAuthorizedGames() {
        var opened = ""; var avatar = 0; var settings = 0
        compose.activityRule.scenario.onActivity { activity ->
            activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity.setContent { AppTccTheme { AppSafeFrame {
                HomeScreen(state, { settings++ }, { opened = it }, { avatar++ }, "1ano")
            } } }
        }
        compose.onNodeWithText("Olá, Bia!").assertIsDisplayed()
        compose.onNodeWithText("120 pontos acumulados").performScrollTo().performClick()
        compose.onNodeWithText("Suas descobertas").assertIsDisplayed()
        compose.onNodeWithText("Continuar").performClick()
        shot("inicio-preservado.png")
        compose.onNodeWithText("Brincar").performScrollTo().performClick()
        assertEquals("trem", opened)
        compose.onNodeWithTag("discovery-home").performScrollToIndex(5)
        compose.onNodeWithText("Matemática").performScrollTo().performClick()
        compose.onNodeWithTag("games-catalog").performScrollToNode(hasTestTag("world:numeros"))
        compose.onNodeWithText("Jardim dos Números").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Trem das Sílabas").assertDoesNotExist()
        compose.onNodeWithText("Brincar").performScrollTo().performClick()
        assertEquals("jardim", opened)
        shot("jogos-matematica.png")
        compose.onNodeWithText("Meu avatar", useUnmergedTree = true).performClick()
        assertEquals(1, avatar)
        compose.onAllNodes(hasScrollToIndexAction())[0].performScrollToIndex(0)
        compose.onNodeWithContentDescription("Área dos pais e configurações").performClick()
        assertEquals(1, settings)
        compose.onNodeWithText("Início", useUnmergedTree = true).performClick()
        compose.onNodeWithTag("discovery-home").assertExists()
    }
    @Test fun catalogSearchAndTabStateSurviveReturnHome() {
        compose.activityRule.scenario.onActivity { it.setContent { AppTccTheme { AppSafeFrame { HomeScreen(state, {}) } } } }
        compose.onNodeWithText("Jogos", useUnmergedTree = true).performClick()
        shot("jogos-topo.png")
        compose.onNode(hasSetTextAction()).performTextInput("Pescaria")
        closeSoftKeyboard()
        compose.waitForIdle()
        compose.onNodeWithTag("games-catalog").performScrollToNode(hasTestTag("world:letras"))
        compose.onNodeWithText("Pescaria da Letra").assertIsDisplayed()
        compose.onNodeWithText("Trem das Sílabas").assertDoesNotExist()
        compose.onNodeWithText("Início", useUnmergedTree = true).performClick()
        compose.onNodeWithText("Jogos", useUnmergedTree = true).performClick()
        compose.onNodeWithTag("games-catalog").performScrollToIndex(2)
        compose.onNode(hasSetTextAction()).assertTextEquals("Pescaria")
        compose.onNode(hasSetTextAction()).performTextReplacement("sem correspondência")
        compose.onNodeWithTag("games-catalog").performScrollToIndex(4)
        compose.onNodeWithText("Mostrar todos os jogos").performScrollTo().performClick()
        compose.onNodeWithTag("games-catalog").performScrollToIndex(2)
        compose.onNode(hasSetTextAction()).assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("")))
        compose.onNodeWithTag("games-catalog").performScrollToNode(hasTestTag("world:letras"))
        compose.onNodeWithText("Trem das Sílabas").performScrollTo().assertIsDisplayed()
    }
    @Test fun narrowScreenWithLargeFontKeepsNavigationAndPlayReachable() {
        compose.activityRule.scenario.onActivity { activity -> activity.setContent {
            val density = LocalDensity.current.density
            AppTccTheme { AppSafeFrame { Box(Modifier.width(320.dp).fillMaxHeight()) {
                CompositionLocalProvider(LocalDensity provides Density(density, 1.5f)) { HomeScreen(state, {}) }
            } } }
        } }
        compose.onNodeWithTag("discovery-home").performScrollToIndex(4)
        compose.onNodeWithText("Brincar").performScrollTo().assertIsDisplayed()
        shot("inicio-fonte150.png")
        compose.onNodeWithText("Jogos", useUnmergedTree = true).performClick()
        compose.onNodeWithTag("games-catalog").performScrollToNode(hasTestTag("world:letras"))
        compose.onNodeWithTag("play:trem", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Meu avatar", useUnmergedTree = true).assertIsDisplayed()
        shot("jogos-fonte150.png")
    }

    @Test fun carouselSwipeAndArrowsKeepPositionAndOpenCorrectAdventure() {
        var opened = ""
        compose.activityRule.scenario.onActivity { it.setContent {
            AppTccTheme { AppSafeFrame { HomeScreen(state, {}, { slug -> opened = slug }) } }
        } }
        compose.onNodeWithText("Jogos", useUnmergedTree = true).performClick()
        compose.onNodeWithTag("games-catalog").performScrollToNode(hasTestTag("world:letras"))
        compose.onNodeWithTag("play:trem", useUnmergedTree = true).performScrollTo().performClick()
        assertEquals("trem", opened)
        shot("jogos-portugues.png")
        compose.onNodeWithTag("carousel:letras").performTouchInput { swipeLeft() }
        compose.onNodeWithTag("position:letras").assertTextEquals("Aventura 2 de 2")
        compose.onNodeWithTag("play:pesca", useUnmergedTree = true).performScrollTo().performClick()
        assertEquals("pesca", opened)
        shot("jogos-pescaria.png")
        compose.onNodeWithText("Início", useUnmergedTree = true).performClick()
        compose.onNodeWithText("Jogos", useUnmergedTree = true).performClick()
        compose.onNodeWithTag("position:letras").assertTextEquals("Aventura 2 de 2")
        compose.onNodeWithContentDescription("Aventura anterior em Trilha de letras e sons").performScrollTo().performClick()
        compose.onNodeWithTag("position:letras").assertTextEquals("Aventura 1 de 2")
        compose.onNodeWithContentDescription("Aventura anterior em Trilha de letras e sons").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Próxima aventura em Trilha de letras e sons").performClick()
        compose.onNodeWithTag("position:letras").assertTextEquals("Aventura 2 de 2")
        compose.onNodeWithContentDescription("Próxima aventura em Trilha de letras e sons").assertIsNotEnabled()
        compose.onNodeWithTag("games-catalog").performScrollToIndex(2)
        compose.onNode(hasSetTextAction()).performTextInput("Trem")
        closeSoftKeyboard()
        compose.onNodeWithTag("games-catalog").performScrollToNode(hasTestTag("world:letras"))
        compose.onNodeWithTag("position:letras").assertTextEquals("Aventura 1 de 1")
        compose.onNodeWithTag("play:trem", useUnmergedTree = true).performScrollTo().performClick()
        assertEquals("trem", opened)
    }

    @Test fun unavailableAdventureCannotLaunchAndDoesNotCountAsPlayable() {
        var opened = ""
        val fixture = state.copy(sections = listOf(state.sections[0].copy(cards = listOf(
            ActivityCardUi("Aventura futura", "", "🧭", Color.White, "futuro", enabled = false)))))
        compose.activityRule.scenario.onActivity { it.setContent {
            AppTccTheme { AppSafeFrame { HomeScreen(fixture, {}, { slug -> opened = slug }) } }
        } }
        compose.onNodeWithText("Jogos", useUnmergedTree = true).performClick()
        compose.onNodeWithText("0 aventuras").assertIsDisplayed()
        compose.onNodeWithTag("games-catalog").performScrollToNode(hasTestTag("world:letras"))
        compose.onNodeWithTag("adventure:futuro").assertIsNotEnabled().performTouchInput { click() }
        compose.onAllNodesWithText("Em breve").filter(hasClickAction())[0].assertIsNotEnabled().performTouchInput { click() }
        assertEquals("", opened)
    }
}
