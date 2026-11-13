package com.example.apptcc

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.apptcc.ui.parents.*
import com.example.apptcc.ui.theme.AppTccTheme
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class AccountSupportTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private fun state(page: String) = ParentAreaState().apply {
        unlocked = true; pinConfigured = true; access = "fixture-access"; this.page = page
        data = JSONObject("""{"nome":"Responsável de teste","email":"teste@example.invalid","configuracoes":{"limite_tempo_minutos":120,"jogos_bloqueados":[]},"criancas":[],"jogos":[]}""")
    }
    private val ticket = SupportTicket("LUD-teste", "Problema no jogo", "A fase não avançou após responder.", true, "Obrigado pelo relato. Correção disponível.", "19/10/2026", false)
    private val repository = object : AccountSupportRepository {
        override suspend fun inbox(access: String) = SupportInbox(listOf(ticket), DEFAULT_SUPPORT_EMAIL)
        override suspend fun send(access: String, requestId: String, subject: String, message: String) = ticket.copy(subject = subject, message = message)
        override suspend fun deleteAccount(access: String, password: String, confirmation: String) = Unit
    }
    private val support = AccountSupportViewModel(repository)
    private fun show(state: ParentAreaState) {
        compose.activityRule.scenario.onActivity { it.setContent { AppTccTheme { AppSafeFrame { ParentAreaScreen({}, {}, {}, state, support) } } } }
    }
    private fun shot(name: String, node: SemanticsNodeInteraction = compose.onRoot()) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.getExternalFilesDir(null), name).outputStream().use {
            node.captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
    @Test fun supportValidatesAndShowsSavedProtocolAndHistory() {
        show(state("suporte"))
        compose.onNodeWithText("Enviar mensagem").performScrollTo().performClick()
        compose.onNodeWithText("Informe um assunto com 3 a 100 caracteres.").assertExists()
        compose.onNodeWithText("Assunto").performScrollTo().performTextInput("Problema no jogo")
        compose.onNodeWithText("Enviar mensagem").performScrollTo().performClick()
        compose.onNodeWithText("Escreva uma mensagem com 10 a 2000 caracteres.").assertExists()
        compose.onNodeWithText("Sua mensagem").performScrollTo().performTextInput("A fase não avançou após responder.")
        compose.onNodeWithText("Enviar mensagem").performScrollTo().performClick()
        compose.onNodeWithText("Solicitação registrada").performScrollTo().assertIsDisplayed()
        shot("conta-fale-conosco.png")
        compose.onNodeWithText("Respondida").performScrollTo().performClick()
        compose.onNodeWithText("Obrigado pelo relato. Correção disponível.").performScrollTo().assertIsDisplayed()
        shot("conta-solicitacao.png")
    }
    @Test fun accountDeletionRequiresExplicitConfirmationAndCanBeCancelled() {
        val state = state("excluir")
        show(state)
        compose.onAllNodesWithText("Excluir minha conta").onLast().performScrollTo().performClick()
        compose.onNodeWithText("Confirme sua senha, digite EXCLUIR e aceite a exclusão definitiva.").assertExists()
        compose.onNodeWithText("Senha atual da conta").performScrollTo().performTextInput("senha de teste")
        compose.onNodeWithText("Digite EXCLUIR").performScrollTo().performTextInput("EXCLUIR")
        compose.onNode(isToggleable()).performScrollTo().performClick()
        compose.onAllNodesWithText("Excluir minha conta").onLast().performScrollTo().performClick()
        compose.onNodeWithText("Excluir a conta inteira?").assertIsDisplayed()
        shot("conta-exclusao-confirmacao.png", compose.onNode(isDialog()))
        compose.onNodeWithText("Cancelar").performClick()
        compose.runOnIdle { assertFalse(support.state.value.confirmingDeletion); assertTrue(state.unlocked) }
        compose.onNodeWithText("Manter minha conta").performScrollTo().performClick()
        compose.onNodeWithText("Fale conosco").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertEquals("", support.state.value.password); assertEquals("", support.state.value.confirmation) }
        shot("conta-configuracoes.png")
    }
}
