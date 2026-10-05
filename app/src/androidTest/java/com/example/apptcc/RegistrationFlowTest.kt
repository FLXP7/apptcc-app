package com.example.apptcc

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import com.example.apptcc.ui.game.GameApi
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.fail

class RegistrationFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun screenshot(name: String) {
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), name)
        file.outputStream().use { compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun deviceReachesRegistrationApiWithoutCreatingAnAccount() = runBlocking {
        try {
            GameApi.register("", "", "", "")
            fail("A API deve recusar um cadastro vazio.")
        } catch (e: Exception) {
            assertEquals("Confira os campos indicados.", e.message)
        }
    }

    @Test fun registrationValidatesAndPreservesDetailsWhenGoingBack() {
        screenshot("cadastro-inicio.png")
        compose.onNodeWithText("Criar minha conta").performScrollTo().performClick()
        screenshot("cadastro-etapa1.png")
        compose.onNodeWithText("Continuar").performScrollTo().performClick()
        compose.onNodeWithText("Confira os 11 números do CPF.").assertExists()
        compose.onNodeWithText("Seu nome").performScrollTo().performTextInput("Pessoa Teste")
        compose.onNodeWithText("Seu e-mail").performScrollTo().performTextInput("teste@example.invalid")
        compose.onNodeWithText("CPF do responsável").performScrollTo().performTextInput("52998224725")
        compose.onNodeWithText("Continuar").performScrollTo().performClick()
        compose.onNodeWithText("Crie sua senha.").assertExists()
        screenshot("cadastro-etapa2.png")
        compose.onNodeWithText("Senha", substring = false).performScrollTo().performTextInput("uma senha longa")
        compose.onNodeWithText("Repita a senha").performScrollTo().performTextInput("outra senha longa")
        compose.onNodeWithText("Criar conta e continuar").performScrollTo().performClick()
        compose.onNodeWithText("As senhas precisam ser iguais.").assertExists()
        compose.onNodeWithContentDescription("Voltar").performScrollTo().performClick()
        compose.onNodeWithText("Pessoa Teste").assertExists()
        compose.onNodeWithText("teste@example.invalid").assertExists()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Pessoa Teste").assertExists()
    }
}
