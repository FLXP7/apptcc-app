package com.example.apptcc.ui.theme

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.apptcc.ui.game.GameApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class PasswordRecoveryViewModel : ViewModel() {
    var email by mutableStateOf("")
    var code by mutableStateOf("")
    var newPassword by mutableStateOf("")
    var confirmPassword by mutableStateOf("")
    var step by mutableStateOf(1)
    var busy by mutableStateOf(false)
    var attempted by mutableStateOf(false)
    var infoMessage by mutableStateOf<String?>(null)
    var error by mutableStateOf<String?>(null)
    var completed by mutableStateOf(false)

    val validEmail: Boolean
        get() = android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()

    fun sendCode() {
        if (busy) return
        attempted = true
        if (!validEmail) return
        busy = true
        error = null
        infoMessage = null
        viewModelScope.launch {
            try {
                infoMessage = GameApi.requestPasswordReset(email)
                attempted = false
                step = 2
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Não foi possível enviar o código. Tente novamente."
            } finally {
                busy = false
            }
        }
    }

    fun confirmReset() {
        if (busy || completed) return
        attempted = true
        if (!validEmail || !validRecoveryCode(code) || !validPassword(newPassword) || newPassword != confirmPassword) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                infoMessage = GameApi.confirmPasswordReset(email, code, newPassword)
                newPassword = ""
                confirmPassword = ""
                completed = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Não foi possível redefinir a senha. Confira o código."
            } finally {
                busy = false
            }
        }
    }

    fun goToCodeStep() {
        attempted = true
        if (!validEmail) return
        attempted = false
        error = null
        step = 2
    }

    fun backToEmailStep() {
        if (busy) return
        attempted = false
        error = null
        infoMessage = null
        step = 1
    }
}

@Composable
fun EsqueciSenhaScreen(
    onBack: () -> Unit,
    onNavigateToCreate: () -> Unit,
    onSuccessDismiss: () -> Unit
) {
    val state: PasswordRecoveryViewModel = viewModel()
    BackHandler(enabled = state.busy || state.step == 2) {
        if (!state.busy && state.step == 2) state.backToEmailStep()
    }

    val title = if (state.step == 1) "Recuperar\nsua senha" else "Digite o código\ne a nova senha"
    val subtitle = if (state.step == 1) {
        "Informe o e-mail da conta do responsável para receber um código de 6 números."
    } else {
        "Enviamos um código válido por 15 minutos para ${state.email.trim()}."
    }

    AccountLayout(
        title = title,
        subtitle = subtitle,
        onBack = { if (state.step == 2) state.backToEmailStep() else onBack() },
        busy = state.busy
    ) {
        if (state.infoMessage != null && !state.completed) {
            Surface(color = LudikoTealSurface, shape = RoundedCornerShape(12.dp)) {
                Text(
                    text = state.infoMessage.orEmpty(),
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    color = LudikoTealInk
                )
            }
        }

        if (state.step == 1) {
            AccountField(
                value = state.email,
                onChange = { state.email = it; state.error = null },
                label = "E-mail do responsável",
                type = KeyboardType.Email,
                enabled = !state.busy,
                last = true,
                error = if (state.attempted && !state.validEmail) "Informe um e-mail válido." else null,
                onDone = state::sendCode
            )
            AccountError(state.error)
            AccountAction("Enviar código por e-mail", state.busy, state::sendCode)
            RoundedActionButton(
                onClick = state::goToCodeStep,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Já tenho um código de 6 números")
            }
            RoundedActionButton(
                onClick = onNavigateToCreate,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ainda não tenho conta · Criar conta")
            }
        } else {
            AccountField(
                value = state.code,
                onChange = { state.code = it.filter(Char::isDigit).take(6); state.error = null },
                label = "Código de 6 números",
                type = KeyboardType.NumberPassword,
                enabled = !state.busy,
                hint = "Confira sua caixa de entrada e o spam.",
                error = if (state.attempted && !validRecoveryCode(state.code)) "Digite os 6 números enviados por e-mail." else null
            )
            AccountField(
                value = state.newPassword,
                onChange = { state.newPassword = it; state.error = null },
                label = "Nova senha",
                password = true,
                enabled = !state.busy,
                hint = "Pelo menos 8 caracteres.",
                error = if (state.attempted && !validPassword(state.newPassword)) "Use pelo menos 8 caracteres (até 72 bytes)." else null
            )
            AccountField(
                value = state.confirmPassword,
                onChange = { state.confirmPassword = it; state.error = null },
                label = "Confirmar nova senha",
                password = true,
                enabled = !state.busy,
                last = true,
                error = if (state.attempted && state.confirmPassword != state.newPassword) "As senhas precisam ser iguais." else null,
                onDone = state::confirmReset
            )
            AccountError(state.error)
            AccountAction("Salvar nova senha", state.busy, state::confirmReset)
            RoundedActionButton(
                onClick = state::sendCode,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Reenviar código por e-mail")
            }
            RoundedActionButton(
                onClick = state::backToEmailStep,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Trocar e-mail")
            }
        }
    }

    if (state.completed) {
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {
                TextButton(
                    onClick = {
                        state.completed = false
                        onSuccessDismiss()
                    }
                ) {
                    Text("Ir para o login")
                }
            },
            title = { Text("Senha atualizada!") },
            text = { Text(state.infoMessage ?: "Sua senha foi redefinida com sucesso. Entre com a nova senha.") },
            shape = RoundedCornerShape(LudikoRadius.Input),
            containerColor = LudikoSurface
        )
    }
}

@Preview(showBackground = true)
@Composable
fun EsqueciSenhaScreenPreview() {
    MaterialTheme {
        EsqueciSenhaScreen(
            onBack = {},
            onNavigateToCreate = {},
            onSuccessDismiss = {}
        )
    }
}