package com.example.apptcc.ui.theme

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.apptcc.ui.game.AuthRepository
import com.example.apptcc.ui.game.DefaultAuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val busy: Boolean = false,
    val attempted: Boolean = false,
    val complete: Boolean = false,
    val error: String? = null
) {
    val emailError: String?
        get() = if (attempted && !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) "Confira seu e-mail." else null
    val passwordError: String?
        get() = if (attempted && password.isEmpty()) "Informe sua senha." else null
}

class AccountLoginViewModel(
    private val repository: AuthRepository = DefaultAuthRepository
) : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmailChange(value: String) {
        _state.update { it.copy(email = value, error = null) }
    }

    fun onPasswordChange(value: String) {
        _state.update { it.copy(password = value, error = null) }
    }

    fun submit() {
        val current = _state.value
        if (current.busy || current.complete) return
        _state.update { it.copy(attempted = true, error = null) }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(current.email.trim()).matches() || current.password.isEmpty()) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                repository.login(current.email, current.password)
                _state.update { it.copy(password = "", complete = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "Não foi possível entrar. Tente novamente.") }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }
}

@Composable
fun LoginResponsavelScreen(
    onBack: () -> Unit,
    onNavigateToCreate: () -> Unit,
    onNavigateToEsqueciSenha: () -> Unit,
    onLoginClick: () -> Unit,
    viewModel: AccountLoginViewModel = viewModel()
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    BackHandler(enabled = ui.busy) {}
    LaunchedEffect(ui.complete) { if (ui.complete) onLoginClick() }
    AccountLayout(
        "Que bom ter\nvocê de volta.",
        "Entre com a conta do responsável. Depois, escolha quem vai jogar.",
        onBack,
        busy = ui.busy
    ) {
        AccountField(
            ui.email,
            viewModel::onEmailChange,
            "Seu e-mail",
            type = KeyboardType.Email,
            enabled = !ui.busy,
            error = ui.emailError
        )
        AccountField(
            ui.password,
            viewModel::onPasswordChange,
            "Senha",
            password = true,
            enabled = !ui.busy,
            error = ui.passwordError,
            last = true,
            onDone = viewModel::submit
        )
        AccountError(ui.error)
        AccountAction("Entrar", ui.busy, viewModel::submit)
        RoundedActionButton(onClick = onNavigateToEsqueciSenha, enabled = !ui.busy, modifier = Modifier.fillMaxWidth()) {
            Text("Esqueci minha senha")
        }
        RoundedActionButton(onClick = onNavigateToCreate, enabled = !ui.busy, modifier = Modifier.fillMaxWidth()) {
            Text("Ainda não tenho conta · Criar conta")
        }
    }
}
