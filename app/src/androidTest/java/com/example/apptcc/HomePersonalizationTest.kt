package com.example.apptcc

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.apptcc.ui.game.ChildAvatar
import com.example.apptcc.ui.home.*
import com.example.apptcc.ui.theme.AppTccTheme
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class HomePersonalizationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private fun shot(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        File(instrumentation.targetContext.getExternalFilesDir(null), name).outputStream().use {
            instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
    @Test fun categoriesFilterOnlyAuthorizedGames() {
        val data = JSONObject("""{
          "crianca":{"id":"child1","nome":"Ana","pontos":120,"avatar":{"personagem":"panda","cor_tema":"#BEE3F8"}},
          "categorias":[
            {"_id":"p","slug":"portugues","titulo":"Português","cor_fundo":"#BEE3F8"},
            {"_id":"m","slug":"matematica","titulo":"Matemática","cor_fundo":"#FBCFE8"},
            {"_id":"x","slug":"gerais","titulo":"Bloqueada","cor_fundo":"inválida"}],
          "secoes":[
            {"_id":"s1","categoria_id":"p","titulo":"Letras divertidas","cor_onda":"#BEE3F8","atividades":[{"slug":"letras","titulo":"Jogo das letras"}]},
            {"_id":"s2","categoria_id":"m","titulo":"Contas divertidas","cor_onda":"#FBCFE8","atividades":[{"slug":"numeros","titulo":"Jogo dos números"}]},
            {"_id":"s3","categoria_id":"x","titulo":"Não deve aparecer","atividades":[{"slug":"ausente","titulo":"Jogo ausente"}]}]}
        """)
        val state = mapHomeCatalog(data, setOf("letras", "numeros"))
        assertEquals(listOf("p", "m"), state.categories.map { it.id })
        assertEquals(2, state.sections.size)
        assertEquals("panda", state.avatar.character)
        var game = ""; var avatar = 0
        compose.activityRule.scenario.onActivity { activity ->
            activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity.setContent { AppTccTheme { AppSafeFrame {
                HomeScreen(state, {}, { game = it }, { avatar++ })
            } } }
        }
        compose.onNodeWithText("Jogos", useUnmergedTree = true).performClick()
        compose.onNodeWithText("Matemática").performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithTag("games-catalog").performScrollToNode(hasTestTag("world:s2"))
        compose.onNodeWithText("Jogo das letras").assertDoesNotExist()
        compose.onNodeWithText("Jogo dos números").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Brincar").performScrollTo().performClick()
        assertEquals("numeros", game)
        shot("categoria-matematica.png")
        compose.onNodeWithText("Português").performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithTag("games-catalog").performScrollToNode(hasTestTag("world:s1"))
        compose.onNodeWithText("Jogo dos números").assertDoesNotExist()
        compose.onNodeWithText("Jogo das letras").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Brincar").performScrollTo().performClick()
        assertEquals("letras", game)
        compose.onNodeWithText("Todos").performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithTag("games-catalog").performScrollToNode(hasTestTag("world:s2"))
        compose.onNodeWithText("Jogo dos números").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Meu avatar", useUnmergedTree = true).performClick()
        assertEquals(1, avatar)
        compose.onAllNodes(hasScrollToIndexAction())[0].performScrollToIndex(0)
        compose.onNodeWithContentDescription("Avatar: Panda").performScrollTo().performClick()
        assertEquals(2, avatar)
        assertEquals(ChildAvatar(), ChildAvatar.fromJson(JSONObject("""{"personagem":"desconhecido","cor_tema":"inválida"}""")))
    }
    @Test fun avatarCancelRetryAndReopen() {
        var saved by mutableStateOf(ChildAvatar())
        var open by mutableStateOf(false)
        var attempts = 0
        compose.activityRule.scenario.onActivity { activity -> activity.setContent { AppTccTheme { AppSafeFrame {
            Column {
                AvatarBadge(saved)
                Button(onClick = { open = true }) { Text("Personalizar avatar") }
            }
            if (open) AvatarEditor("child1", saved, { open = false }, save = {
                attempts++
                if (attempts == 1) error("Sem conexão. Tente novamente.")
                it
            }, onSaved = { saved = it; open = false })
        } } } }
        compose.onNodeWithText("Personalizar avatar").performClick()
        compose.onNodeWithText("Panda").performScrollTo().performClick()
        compose.onNodeWithText("Cancelar").performClick()
        assertEquals(0, attempts); assertEquals("astronauta", saved.character)
        compose.onNodeWithText("Personalizar avatar").performClick()
        compose.onNodeWithText("Astronauta").assertIsSelected()
        compose.onNodeWithText("Panda").performScrollTo().performClick()
        compose.onNodeWithText("Azul").performScrollTo().performClick()
        compose.onNodeWithText("Salvar avatar").performClick()
        compose.onNodeWithText("Sem conexão. Tente novamente.").performScrollTo().assertIsDisplayed()
        assertEquals("astronauta", saved.character)
        compose.onNodeWithText("Salvar avatar").performClick()
        compose.onNodeWithText("Seu avatar").assertDoesNotExist()
        assertEquals(ChildAvatar("panda", "#BEE3F8"), saved)
        assertEquals(2, attempts)
        compose.onNodeWithText("Personalizar avatar").performClick()
        compose.onNodeWithText("Panda").assertIsSelected()
        compose.onNodeWithText("Azul").performScrollTo().assertIsSelected()
        shot("avatar-personalizacao.png")
        compose.onNodeWithText("Cancelar").performClick()
    }
}
