package com.example.apptcc.ui.theme

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.apptcc.ui.game.GameApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class RegistrationViewModel : ViewModel() {
    var name by mutableStateOf("")
    var email by mutableStateOf("")
    var cpf by mutableStateOf("")
    var password by mutableStateOf("")
    var confirmation by mutableStateOf("")
    var step by mutableStateOf(1)
    var attempted by mutableStateOf(false)
    var busy by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var complete by mutableStateOf(false)
    fun nameError() = if (name.trim().length !in 2..100) "Informe seu nome, com 2 a 100 caracteres." else null
    fun emailError() = if (email.trim().length > 254 || !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) "Informe um e-mail válido." else null
    fun cpfError() = if (!validCpf(cpf)) "Confira os 11 números do CPF." else null
    fun passwordError() = if (!validPassword(password)) "Use 8 ou mais caracteres. Se a senha for muito longa, reduza o tamanho." else null
    fun confirmationError() = if (confirmation != password || confirmation.isEmpty()) "As senhas precisam ser iguais." else null
    fun submit() {
        if (busy || complete) return
        attempted = true
        error = null
        if (step == 1) {
            if (nameError() == null && emailError() == null && cpfError() == null) { step = 2; attempted = false }
            return
        }
        if (passwordError() != null || confirmationError() != null) return
        busy = true
        viewModelScope.launch {
            try {
                GameApi.register(name.trim(), email.trim(), cpf, password)
                password = ""; confirmation = ""; complete = true
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.message ?: "Não foi possível criar sua conta. Tente novamente." }
            finally { busy = false }
        }
    }
}

@Composable
fun CriarResponsavelScreen(onBack: () -> Unit, onNavigateToLogin: () -> Unit, onStartClick: () -> Unit) {
    val state: RegistrationViewModel = viewModel()
    val back = { if (!state.busy) { if (state.step == 2) { state.step = 1; state.attempted = false; state.error = null } else onBack() } }
    BackHandler { back() }
    LaunchedEffect(state.complete) { if (state.complete) onStartClick() }
    AccountLayout(if (state.step == 1) "Uma nova aventura\ncomeça com você." else "Crie sua senha.",
        if (state.step == 1) "Primeiro, a conta do responsável. Depois, vamos preparar o perfil de quem vai brincar." else
            "Você usará ${state.email.trim()} para entrar. Escolha uma senha fácil de lembrar e difícil de adivinhar.",
        onBack = back, step = state.step, busy = state.busy) {
        Text(if (state.step == 1) "DADOS DO RESPONSÁVEL" else "ACESSO À SUA CONTA", style = MaterialTheme.typography.labelMedium)
        if (state.step == 1) {
            AccountField(state.name, { state.name = it }, "Seu nome", error = if (state.attempted) state.nameError() else null)
            AccountField(state.email, { state.email = it }, "Seu e-mail", type = KeyboardType.Email,
                error = if (state.attempted) state.emailError() else null, hint = "Use um e-mail ao qual você tenha acesso.")
            AccountField(state.cpf, { state.cpf = registrationDigits(it, 11) }, "CPF do responsável",
                type = KeyboardType.Number, error = if (state.attempted) state.cpfError() else null,
                hint = "000.000.000-00 · Digite apenas os números.", transformation = RegistrationCpfMask,
                last = true, onDone = state::submit)
        } else {
            AccountField(state.password, { state.password = it }, "Senha", password = true, enabled = !state.busy,
                error = if (state.attempted) state.passwordError() else null, hint = "Pelo menos 8 caracteres. Você pode usar uma frase.")
            AccountField(state.confirmation, { state.confirmation = it }, "Repita a senha", password = true,
                enabled = !state.busy, error = if (state.attempted) state.confirmationError() else null,
                last = true, onDone = state::submit)
        }
        AccountError(state.error)
        AccountAction(if (state.step == 1) "Continuar" else "Criar conta e continuar", state.busy, state::submit)
        RoundedActionButton(onClick = onNavigateToLogin, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
            Text("Já tenho uma conta · Entrar")
        }
    }
}
