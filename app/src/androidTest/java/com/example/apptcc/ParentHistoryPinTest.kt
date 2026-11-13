package com.example.apptcc

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.platform.app.InstrumentationRegistry
import com.example.apptcc.ui.parents.*
import com.example.apptcc.ui.theme.AppTccTheme
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class ParentHistoryPinTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private fun show(state: ParentAreaState) {
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent { AppTccTheme { AppSafeFrame { ParentAreaScreen({}, {}, {}, state) } } }
        }
    }
    private fun shot(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.getExternalFilesDir(null), name).outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
    @Test fun pinSetupRequiresFourDigitsAndMatchingConfirmation() {
        val state = ParentAreaState().apply { pinConfigured = false }
        show(state)
        compose.onNodeWithText("Crie seu PIN de acesso").assertExists()
        compose.onNodeWithText("Novo PIN").performScrollTo().performTextInput("012")
        compose.onNodeWithText("Salvar PIN e entrar").performScrollTo().performClick()
        compose.onNodeWithText("Escolha exatamente 4 números.").assertExists()
        compose.onNodeWithText("Novo PIN").performScrollTo().performTextReplacement("0123")
        compose.onNodeWithText("Confirme o novo PIN").performScrollTo().performTextReplacement("0124")
        compose.onNodeWithText("Salvar PIN e entrar").performScrollTo().performClick()
        compose.onNodeWithText("Os PINs precisam ser iguais.").assertExists()
        compose.runOnIdle { assertEquals("0123", state.newPin) }
        compose.onNodeWithText("Crie seu PIN de acesso").performScrollTo()
        shot("pin-configurar.png")
    }
    @Test fun pinEntryAndRecoveryAreAvailableWithoutShowingTheDashboard() {
        val state = ParentAreaState().apply { pinConfigured = true }
        show(state)
        compose.onNodeWithText("PIN do responsável").assertExists()
        compose.onNodeWithText("Histórico semanal").assertDoesNotExist()
        compose.onNodeWithText("Acessar área do responsável").performScrollTo().performClick()
        compose.onNodeWithText("Digite seu PIN de 4 números.").assertExists()
        compose.onNodeWithText("PIN do responsável").performScrollTo()
        shot("pin-entrada.png")
        compose.onNodeWithText("Esqueci meu PIN").performScrollTo().performClick()
        compose.onNodeWithText("Redefinir meu PIN").assertExists()
        compose.onNodeWithText("Senha da conta").assertExists()
    }
    @Test fun weeklyDashboardShowsRealMetricsAndLocksAfterBackgrounding() {
        val state = ParentAreaState().apply {
            unlocked = true; pinConfigured = true; access = "test-access"
            data = JSONObject("""{"nome":"Responsável de teste","email":"teste@example.invalid","configuracoes":{"limite_tempo_minutos":120,"jogos_bloqueados":[]},"criancas":[{"_id":"000000000000000000000002","nome":"Bia","ano_escolar":"4ano"}],"jogos":[]}""")
            selected = "000000000000000000000002"
            dashboard = JSONObject("""{"inicio":"2026-10-12","fim":"2026-10-18","semana_atual":true,"segundos":3900,"dias_ativos":3,"partidas":5,"concluidas":3,"acertos":24,"erros":6,"aproveitamento":80,"pontos":240,"dias":[{"data":"2026-10-12","segundos":1800,"acertos":10},{"data":"2026-10-13","segundos":0,"acertos":0},{"data":"2026-10-14","segundos":1500,"acertos":8},{"data":"2026-10-15","segundos":0,"acertos":0},{"data":"2026-10-16","segundos":600,"acertos":6},{"data":"2026-10-17","segundos":0,"acertos":0},{"data":"2026-10-18","segundos":0,"acertos":0}],"progresso":[{"titulo_categoria":"Português","acertos":12,"erros":3},{"titulo_categoria":"Matemática","acertos":12,"erros":3}],"comparacao":{"segundos_anterior":2700,"partidas_anterior":4,"acertos_anterior":18,"concluidas_anterior":2,"aproveitamento_anterior":75}}""")
        }
        show(state)
        compose.onNodeWithText("Histórico semanal").assertExists()
        compose.onNodeWithText("Próxima").assertIsNotEnabled()
        compose.onNodeWithText("1 h 5 min de jogo").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("80% de acertos").assertExists()
        shot("historico-resumo.png")
        compose.onNodeWithText("O histórico inclui partidas encerradas e sincronizadas. O tempo é atribuído ao dia em que a partida foi registrada.").performScrollTo()
        compose.onNodeWithText("12/10").assertIsDisplayed()
        compose.onNodeWithText("18/10").assertIsDisplayed()
        shot("historico-tempo.png")
        compose.onNodeWithText("Variação dos acertos: +5 pontos percentuais").performScrollTo().assertIsDisplayed()
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.onNodeWithText("PIN do responsável").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Histórico semanal").assertDoesNotExist()
        compose.runOnIdle { assertEquals("", state.access); assertNull(state.dashboard) }
    }
}
