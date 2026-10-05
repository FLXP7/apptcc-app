package com.example.apptcc.ui.parents

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.apptcc.ui.game.GameApi
import com.example.apptcc.ui.theme.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.Color
import com.example.apptcc.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject

class ParentAreaState : ViewModel() {
    var page by mutableStateOf("painel")
    var password by mutableStateOf("")
    var unlocked by mutableStateOf(false)
    var busy by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var notice by mutableStateOf<String?>(null)
    var data by mutableStateOf<JSONObject?>(null)
    var dashboard by mutableStateOf<JSONObject?>(null)
    var selected by mutableStateOf("")
    var minutes by mutableStateOf("")
    var blocked by mutableStateOf<Set<String>>(emptySet())
    var childName by mutableStateOf("")
    var childYear by mutableStateOf("")
    var newPassword by mutableStateOf("")
    var confirmation by mutableStateOf("")
    fun run(action: suspend () -> Unit) {
        if (busy) return
        busy = true; error = null; notice = null
        viewModelScope.launch {
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.message ?: "Não foi possível concluir. Tente novamente." }
            finally { busy = false }
        }
    }
    suspend fun reload() {
        data = GameApi.parentData()
        val settings = data!!.getJSONObject("configuracoes")
        minutes = settings.optInt("limite_tempo_minutos", 120).toString()
        val array = settings.optJSONArray("jogos_bloqueados")
        blocked = (0 until (array?.length() ?: 0)).map { array!!.getString(it) }.toSet()
        val children = data!!.getJSONArray("criancas")
        if ((0 until children.length()).none { children.getJSONObject(it).getString("_id") == selected }) {
            selected = if (children.length() > 0) children.getJSONObject(0).getString("_id") else ""
        }
        dashboard = if (selected.isNotEmpty()) GameApi.parentDashboard(selected) else null
    }
    fun open(value: String) {
        page = value; error = null; notice = null
        data?.optJSONObject("configuracoes")?.let { settings ->
            minutes = settings.optInt("limite_tempo_minutos", 120).toString()
            val array = settings.optJSONArray("jogos_bloqueados")
            blocked = (0 until (array?.length() ?: 0)).map { array!!.getString(it) }.toSet()
        }
    }
}

@Composable
fun ParentAreaScreen(onBack: () -> Unit, onChooseChild: () -> Unit, onLogout: () -> Unit,
                     state: ParentAreaState = viewModel()) {
    val back = { if (!state.busy) { if (state.page != "painel" && state.unlocked) state.open(if (state.page in listOf("tempo", "jogos", "senha")) "config" else "painel") else onBack() } }
    BackHandler { back() }
    var yearsExpanded by remember { mutableStateOf(false) }
    val children = state.data?.optJSONArray("criancas")
    val title = if (!state.unlocked) "Área do responsável" else when(state.page) {
        "config" -> "Configurações da conta"; "tempo" -> "Tempo para brincar"; "jogos" -> "Acesso aos jogos"; "perfil" -> "Editar perfil"
        "senha" -> "Alterar senha"; else -> "Olá, ${state.data?.optString("nome")?.substringBefore(" ") ?: "responsável"}."
    }
    AccountLayout(title, if (!state.unlocked) "Confirme sua senha para acompanhar a criança e ajustar a conta."
        else "Acompanhe as conquistas e cuide da experiência de aprendizado.", back, busy = state.busy,
        compactHeader = state.unlocked,
        banner = if (state.unlocked && state.page == "config") R.drawable.avisopais else null,
        panelColor = if (state.unlocked && state.page == "config") AzulPricipal.copy(alpha = .85f) else Color.White,
        headerColor = if (state.unlocked && state.page == "painel") AzulPricipal else Color.White) {
        if (!state.unlocked) {
            AccountField(state.password, { state.password = it }, "Senha do responsável", password = true, enabled = !state.busy)
            AccountError(state.error)
            AccountAction("Acessar área do responsável", state.busy) {
                state.run { GameApi.verifyParent(state.password); state.reload(); state.unlocked = true }
            }
            if (GameApi.token == null) RoundedActionButton(onClick = onLogout) { Text("Entrar novamente") }
        } else {
            AccountError(state.error)
            state.notice?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            if (state.page == "painel") {
                Text(state.data?.optString("email").orEmpty(), style = MaterialTheme.typography.bodyMedium)
                if (children == null || children.length() == 0) {
                    Text("Sua conta ainda não tem perfis de criança.")
                    AccountAction("Adicionar criança", onClick = onChooseChild)
                } else {
                    Text("ACOMPANHANDO", style = MaterialTheme.typography.labelMedium)
                    (0 until children.length()).forEach { index ->
                        val child = children.getJSONObject(index)
                        FilterChip(selected = state.selected == child.getString("_id"), enabled = !state.busy,
                            onClick = { state.run { state.selected = child.getString("_id"); state.dashboard = null; state.dashboard = GameApi.parentDashboard(state.selected) } },
                            label = { Text(child.getString("nome") + " · " + child.getString("ano_escolar").replace("ano", "º ano")) })
                    }
                    state.dashboard?.let { panel -> ParentDashboardDesign(panel) }
                    OutlinedButton(enabled = !state.busy, onClick = {
                        val child = (0 until children.length()).map { children.getJSONObject(it) }.first { it.getString("_id") == state.selected }
                        state.childName = child.getString("nome"); state.childYear = child.getString("ano_escolar"); state.open("perfil")
                    }) { Text("Editar nome e série") }
                }
                AccountAction("Configurações da conta", state.busy) { state.open("config") }
                OutlinedButton(onClick = onChooseChild, enabled = !state.busy) { Text("Escolher criança e jogar") }
                RoundedActionButton(onClick = { state.run { state.reload() } }, enabled = !state.busy) { Text("Atualizar dados") }
            } else if (state.page == "config") {
                Text("Cuide da experiência de todas as crianças da sua conta.")
                DesignSettingsItem("Limite diário de jogos", Icons.Rounded.AccessTime, !state.busy) { state.open("tempo") }
                DesignSettingsItem("Permitir ou bloquear jogos", Icons.Rounded.Settings, !state.busy) { state.open("jogos") }
                DesignSettingsItem("Alterar minha senha", Icons.Rounded.Lock, !state.busy) { state.open("senha") }
                DesignSettingsItem("Escolher criança e jogar", Icons.Rounded.Refresh, !state.busy, onChooseChild)
                RoundedActionButton(onClick = onLogout, enabled = !state.busy) { Text("Sair da conta") }
            } else if (state.page == "tempo") {
                Text("O limite vale para cada criança desta conta. Use 0 para deixar sem limite.")
                AccountField(state.minutes, { state.minutes = it.filter(Char::isDigit).take(4) }, "Minutos por dia", type = KeyboardType.Number, enabled = !state.busy)
                Text("O tempo é contado durante os jogos. O saldo é atualizado ao encerrar cada partida. O dia renova à meia-noite de Brasília.", style = MaterialTheme.typography.bodySmall)
                AccountAction("Salvar limite", state.busy) {
                    val value = state.minutes.toIntOrNull()
                    if (value == null || value !in 0..1440) state.error = "Informe de 0 a 1440 minutos."
                    else state.run { GameApi.saveSettings(state.password, value, state.blocked); state.reload(); state.notice = "Limite salvo." }
                }
            } else if (state.page == "jogos") {
                Text("Jogos bloqueados deixam de aparecer no catálogo de todas as crianças da conta.")
                val games = state.data!!.getJSONArray("jogos")
                (0 until games.length()).forEach { index ->
                    val game = games.getJSONObject(index); val slug = game.getString("slug")
                    Row(Modifier.fillMaxWidth()) {
                        Text(game.getString("titulo") + " · " + game.getString("ano_escolar").replace("ano", "º ano"), Modifier.weight(1f))
                        Switch(checked = slug !in state.blocked, enabled = !state.busy,
                            onCheckedChange = { allow -> state.blocked = if (allow) state.blocked - slug else state.blocked + slug })
                    }
                }
                AccountAction("Salvar acesso aos jogos", state.busy) {
                    state.run { GameApi.saveSettings(state.password, state.minutes.toInt(), state.blocked); state.reload(); GameApi.availableGames.clear(); state.notice = "Permissões salvas." }
                }
            } else if (state.page == "perfil") {
                AccountField(state.childName, { state.childName = it }, "Nome da criança", enabled = !state.busy)
                Box {
                    OutlinedButton(enabled = !state.busy, onClick = { yearsExpanded = true }) { Text(state.childYear.replace("ano", "º ano")) }
                    DropdownMenu(yearsExpanded, { yearsExpanded = false }) {
                        (listOf("infantil") + (1..9).map { "${it}ano" }).forEach { year ->
                            DropdownMenuItem(text = { Text(year.replace("ano", "º ano")) }, onClick = { state.childYear = year; yearsExpanded = false })
                        }
                    }
                }
                AccountAction("Salvar perfil", state.busy) {
                    if (state.childName.trim().length !in 1..100) state.error = "Informe um nome com até 100 caracteres."
                    else state.run { GameApi.updateChild(state.password, state.selected, state.childName.trim(), state.childYear); state.reload(); state.notice = "Perfil atualizado." }
                }
            } else if (state.page == "senha") {
                AccountField(state.newPassword, { state.newPassword = it }, "Nova senha", password = true, enabled = !state.busy, hint = "Pelo menos 8 caracteres.")
                AccountField(state.confirmation, { state.confirmation = it }, "Repita a nova senha", password = true, enabled = !state.busy)
                AccountAction("Salvar nova senha", state.busy) {
                    if (!validPassword(state.newPassword)) state.error = "Use 8 ou mais caracteres. Reduza se a senha for muito longa."
                    else if (state.confirmation != state.newPassword) state.error = "As senhas precisam ser iguais."
                    else state.run { GameApi.changePassword(state.password, state.newPassword); state.password = state.newPassword; state.newPassword = ""; state.confirmation = ""; state.notice = "Senha alterada." }
                }
            }
            if (state.busy) CircularProgressIndicator(Modifier.size(24.dp))
        }
    }
}
