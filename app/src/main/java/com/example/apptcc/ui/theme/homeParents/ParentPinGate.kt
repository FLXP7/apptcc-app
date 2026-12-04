package com.example.apptcc.ui.parents

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.apptcc.ui.game.GameApi
import com.example.apptcc.ui.theme.*

fun validParentPin(value: String) = value.matches(Regex("[0-9]{4}"))

@Composable
fun PinField(value: String, onChange: (String) -> Unit, label: String, enabled: Boolean) {
    OutlinedTextField(value, { onChange(it.filter { c -> c in '0'..'9' }.take(4)) },
        label = { Text(label, fontFamily = Baloo2FontFamily) },
        supportingText = { Text("4 números", fontFamily = Baloo2FontFamily) }, singleLine = true,
        enabled = enabled, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = LudikoInputSurface,
            unfocusedContainerColor = LudikoInputSurface,
            unfocusedBorderColor = LudikoTealBorder,
            focusedBorderColor = IdentidadeAzul,
            focusedLabelColor = IdentidadeAzulForte,
            unfocusedLabelColor = Gray,
            cursorColor = IdentidadeAzul
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        visualTransformation = PasswordVisualTransformation())
}

@Composable
fun ParentPinGate(state: ParentAreaState, onLogout: () -> Unit) {
    if (state.pinConfigured == null) {
        if (state.busy) CircularProgressIndicator() else AccountAction("Tentar novamente") {
            state.run { state.pinConfigured = GameApi.parentPinConfigured() }
        }
    } else if (state.pinConfigured == false || state.resetPin) {
        Text(if (state.resetPin) "Redefinir meu PIN" else "Crie seu PIN de acesso", style = MaterialTheme.typography.titleLarge)
        Text("Confirme a senha da conta e escolha 4 números. Nas próximas visitas, você usará apenas o PIN.")
        AccountField(state.password, { state.password = it }, "Senha da conta", password = true, enabled = !state.busy)
        PinField(state.newPin, { state.newPin = it }, "Novo PIN", !state.busy)
        PinField(state.pinConfirmation, { state.pinConfirmation = it }, "Confirme o novo PIN", !state.busy)
        AccountAction("Salvar PIN e entrar", state.busy) {
            if (!validParentPin(state.newPin)) state.error = "Escolha exatamente 4 números."
            else if (state.newPin != state.pinConfirmation) state.error = "Os PINs precisam ser iguais."
            else if (state.password.isEmpty()) state.error = "Informe a senha da conta."
            else state.run { state.unlock(GameApi.configureParentPin(state.newPin, state.pinConfirmation, password = state.password)) }
        }
        Text("Esqueceu a senha da conta? Volte à tela de entrada e use a recuperação por e-mail.", style = MaterialTheme.typography.bodySmall)
    } else {
        PinField(state.pin, { state.pin = it }, "PIN do responsável", !state.busy)
        AccountAction("Acessar área do responsável", state.busy) {
            if (!validParentPin(state.pin)) state.error = "Digite seu PIN de 4 números."
            else state.run {
                val entered = state.pin; state.pin = ""
                state.unlock(GameApi.verifyParent(entered))
            }
        }
        RoundedActionButton(enabled = !state.busy, onClick = {
            state.resetPin = true; state.pin = ""; state.error = null
        }) { Text("Esqueci meu PIN") }
    }
    AccountError(state.error)
    if (GameApi.token == null) RoundedActionButton(onClick = { state.lock(); onLogout() }) { Text("Entrar novamente") }
}
