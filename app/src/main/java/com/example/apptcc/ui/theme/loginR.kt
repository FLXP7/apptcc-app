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

class AccountLoginViewModel : ViewModel() {
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var busy by mutableStateOf(false)
    var attempted by mutableStateOf(false)
    var complete by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    fun submit() {
        if (busy || complete) return
        attempted = true
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() || password.isEmpty()) return
        busy = true; error = null
        viewModelScope.launch {
            try { GameApi.login(email, password); password = ""; complete = true }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.message ?: "Não foi possível entrar. Tente novamente." }
            finally { busy = false }
        }
    }
}

@Composable
fun LoginResponsavelScreen(onBack: () -> Unit, onNavigateToCreate: () -> Unit,
                           onNavigateToEsqueciSenha: () -> Unit, onLoginClick: () -> Unit) {
    val state: AccountLoginViewModel = viewModel()
    BackHandler(enabled = state.busy) {}
    LaunchedEffect(state.complete) { if (state.complete) onLoginClick() }
    AccountLayout("Que bom ter\nvocê de volta.", "Entre com a conta do responsável. Depois, escolha quem vai jogar.", onBack, busy = state.busy) {
        AccountField(state.email, { state.email = it }, "Seu e-mail", type = KeyboardType.Email, enabled = !state.busy,
            error = if (state.attempted && !android.util.Patterns.EMAIL_ADDRESS.matcher(state.email.trim()).matches()) "Confira seu e-mail." else null)
        AccountField(state.password, { state.password = it }, "Senha", password = true, enabled = !state.busy,
            error = if (state.attempted && state.password.isEmpty()) "Informe sua senha." else null, last = true, onDone = state::submit)
        AccountError(state.error)
        AccountAction("Entrar", state.busy, state::submit)
        RoundedActionButton(onClick = onNavigateToCreate, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text("Ainda não tenho conta · Criar conta") }
    }
}
