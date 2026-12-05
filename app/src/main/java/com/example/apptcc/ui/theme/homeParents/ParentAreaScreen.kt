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
import com.example.apptcc.ui.game.ParentAccessExpired
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.example.apptcc.ui.game.GameApi
import com.example.apptcc.ui.game.SchoolYears
import com.example.apptcc.ui.theme.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.Color
import com.example.apptcc.R
import com.example.apptcc.ai.ParentInsightsViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject

class ParentAreaState : ViewModel() {
    var page by mutableStateOf("painel")
    var pin by mutableStateOf("")
    var newPin by mutableStateOf("")
    var pinConfirmation by mutableStateOf("")
    var pinConfigured by mutableStateOf<Boolean?>(null)
    var resetPin by mutableStateOf(false)
    var access by mutableStateOf("")
    var weeksAgo by mutableIntStateOf(0)
    private var work: Job? = null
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
        work = viewModelScope.launch {
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (e: ParentAccessExpired) { clearAccess(); error = e.message }
            catch (e: Exception) { error = e.message ?: "Não foi possível concluir. Tente novamente." }
            finally { busy = false }
        }
    }
    fun clearAccess() {
        unlocked = false; access = ""; pin = ""; newPin = ""; pinConfirmation = ""; password = ""
        newPassword = ""; confirmation = ""; data = null; dashboard = null; page = "painel"; resetPin = false
    }
    fun lock() { work?.cancel(); clearAccess(); busy = false }
    suspend fun unlock(grant: String) {
        access = grant; pin = ""; password = ""; newPin = ""; pinConfirmation = ""; resetPin = false
        pinConfigured = true; weeksAgo = 0; reload(); unlocked = true
    }
    suspend fun loadWeek(offset: Int = weeksAgo) {
        dashboard = null
        val panel = GameApi.parentDashboard(selected, access, offset)
        weeksAgo = offset; dashboard = panel
    }
    suspend fun reload() {
        data = GameApi.parentData(access)
        val settings = data!!.getJSONObject("configuracoes")
        minutes = settings.optInt("limite_tempo_minutos", 120).toString()
        val array = settings.optJSONArray("jogos_bloqueados")
        blocked = (0 until (array?.length() ?: 0)).map { array!!.getString(it) }.toSet()
        val children = data!!.getJSONArray("criancas")
        if ((0 until children.length()).none { children.getJSONObject(it).getString("_id") == selected }) {
            selected = if (children.length() > 0) children.getJSONObject(0).getString("_id") else ""
        }
        dashboard = if (selected.isNotEmpty()) GameApi.parentDashboard(selected, access, weeksAgo) else null
    }
    fun open(value: String) {
        page = value; error = null; notice = null
        pin = ""; newPin = ""; pinConfirmation = ""; password = ""; newPassword = ""; confirmation = ""
        data?.optJSONObject("configuracoes")?.let { settings ->
            minutes = settings.optInt("limite_tempo_minutos", 120).toString()
            val array = settings.optJSONArray("jogos_bloqueados")
            blocked = (0 until (array?.length() ?: 0)).map { array!!.getString(it) }.toSet()
        }
    }
}

@Composable
fun ParentAreaScreen(onBack: () -> Unit, onChooseChild: () -> Unit, onLogout: () -> Unit,
                     state: ParentAreaState = viewModel(),
                     support: AccountSupportViewModel = viewModel(factory = AccountSupportViewModel.Factory),
                     insights: ParentInsightsViewModel = viewModel()) {
    val context = LocalContext.current
    val supportUi by support.state.collectAsStateWithLifecycle()
    val insightsUi by insights.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.access, state.page) { support.onEvent(AccountSupportEvent.Enter(state.access, state.page)) }
    LaunchedEffect(state.unlocked, state.selected, state.weeksAgo) {
        insights.syncContext(state.unlocked, state.selected, state.weeksAgo)
    }
    LaunchedEffect(support) {
        support.effects.collect { effect ->
            when (effect) {
                AccountSupportEffect.AccountDeleted -> {
                    state.clearAccess()
                    insights.syncContext(false, null, 0)
                    Toast.makeText(context, "Conta excluída.", Toast.LENGTH_LONG).show()
                    onLogout()
                }
                is AccountSupportEffect.AccessExpired -> {
                    state.clearAccess()
                    insights.syncContext(false, null, 0)
                    state.error = effect.message
                }
            }
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, state) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                state.lock()
                insights.syncContext(false, null, 0)
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            state.lock()
            insights.syncContext(false, null, 0)
        }
    }
    LaunchedEffect(Unit) {
        if (!state.unlocked && state.pinConfigured == null) state.run { state.pinConfigured = GameApi.parentPinConfigured() }
    }
    LaunchedEffect(state.unlocked) { if (state.unlocked) { delay(15 * 60 * 1000L); state.lock() } }
    val back = { if (!state.busy) { if (state.page != "painel" && state.unlocked) state.open(when (state.page) { "solicitacao" -> "suporte"; "tempo", "jogos", "senha", "pin", "suporte", "excluir" -> "config"; else -> "painel" }) else if (state.resetPin) { state.resetPin = false; state.password = ""; state.newPin = ""; state.pinConfirmation = "" } else { state.lock(); onBack() } } }
    BackHandler { back() }
    var yearsExpanded by remember { mutableStateOf(false) }
    val children = state.data?.optJSONArray("criancas")
    val title = if (!state.unlocked) "Área do responsável" else when(state.page) {
        "config" -> "Configurações da conta"; "tempo" -> "Tempo para brincar"; "jogos" -> "Acesso aos jogos"; "perfil" -> "Editar perfil"
        "senha" -> "Alterar senha"; "pin" -> "Alterar PIN"; "suporte" -> "Fale conosco"; "solicitacao" -> "Sua solicitação"; "excluir" -> "Excluir minha conta"; else -> "Olá, ${state.data?.optString("nome")?.substringBefore(" ") ?: "responsável"}."
    }
    AccountLayout(title, if (!state.unlocked) "Use seu PIN de 4 números para acompanhar a criança e ajustar a conta."
        else "Acompanhe as conquistas e cuide da experiência de aprendizado.", back, busy = state.busy || supportUi.busy,
        compactHeader = state.unlocked,
        banner = if (state.unlocked && state.page == "config") R.drawable.avisopais else null,
        panelColor = if (state.unlocked && state.page == "config") AzulPricipal.copy(alpha = .85f) else LudikoSurface,
        headerColor = if (state.unlocked && state.page == "painel") AzulPricipal else LudikoSurface) {
        if (!state.unlocked) {
            ParentPinGate(state, onLogout)
        } else {
            AccountError(state.error)
            state.notice?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            if (state.page == "painel") {
                Text(state.data?.optString("email").orEmpty(), style = MaterialTheme.typography.bodyMedium)
                if (children == null || children.length() == 0) {
                    Text("Sua conta ainda não tem perfis de criança.")
                    AccountAction("Adicionar criança", onClick = { state.lock(); onChooseChild() })
                } else {
                    Text("ACOMPANHANDO", style = MaterialTheme.typography.labelMedium)
                    (0 until children.length()).forEach { index ->
                        val child = children.getJSONObject(index)
                        FilterChip(selected = state.selected == child.getString("_id"), enabled = !state.busy,
                            onClick = { state.run { state.selected = child.getString("_id"); state.weeksAgo = 0; state.loadWeek() } },
                            label = { Text(child.getString("nome") + " · " + SchoolYears.label(child.getString("ano_escolar"))) })
                    }
                    Text("Histórico semanal", style = MaterialTheme.typography.titleLarge)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(enabled = !state.busy && state.weeksAgo < 520, modifier = Modifier.weight(1f),
                            onClick = { state.run { state.loadWeek(state.weeksAgo + 1) } }) { Text("Anterior") }
                        OutlinedButton(enabled = !state.busy && state.weeksAgo > 0, modifier = Modifier.weight(1f),
                            onClick = { state.run { state.loadWeek(state.weeksAgo - 1) } }) { Text("Próxima") }
                    }
                    if (state.weeksAgo > 0) RoundedActionButton(enabled = !state.busy,
                        onClick = { state.run { state.loadWeek(0) } }) { Text("Voltar à semana atual") }
                    val selectedChild = (0 until children.length()).map { children.getJSONObject(it) }
                        .firstOrNull { it.getString("_id") == state.selected }
                    state.dashboard?.let { panel ->
                        ParentDashboardDesign(panel)
                        if (selectedChild != null) {
                            CindyParentInsightsSection(
                                childId = state.selected,
                                childName = selectedChild.optString("nome", "Criança"),
                                schoolYear = selectedChild.optString("ano_escolar"),
                                weeksAgo = state.weeksAgo,
                                panel = panel,
                                uiState = insightsUi,
                                enabled = !state.busy,
                                onGenerate = { request -> insights.requestInsights(GameApi.token, request, state.weeksAgo) },
                                onRetry = insights::retry
                            )
                        }
                    }
                    OutlinedButton(enabled = !state.busy && selectedChild != null, onClick = {
                        selectedChild?.let { child ->
                            state.childName = child.getString("nome"); state.childYear = child.getString("ano_escolar"); state.open("perfil")
                        }
                    }) { Text("Editar nome e série") }
                }
                AccountAction("Configurações da conta", state.busy) { state.open("config") }
                OutlinedButton(onClick = { state.lock(); onChooseChild() }, enabled = !state.busy) { Text("Escolher criança e jogar") }
                RoundedActionButton(onClick = { state.run { state.reload() } }, enabled = !state.busy) { Text("Atualizar dados") }
            } else if (state.page == "config") {
                Text("Cuide da experiência de todas as crianças da sua conta.")
                DesignSettingsItem("Limite diário de jogos", Icons.Rounded.AccessTime, !state.busy) { state.open("tempo") }
                DesignSettingsItem("Permitir ou bloquear jogos", Icons.Rounded.Settings, !state.busy) { state.open("jogos") }
                DesignSettingsItem("Alterar PIN de acesso", Icons.Rounded.Pin, !state.busy) { state.open("pin") }
                DesignSettingsItem("Alterar minha senha", Icons.Rounded.Lock, !state.busy) { state.open("senha") }
                DesignSettingsItem("Fale conosco", Icons.Rounded.ChatBubbleOutline, !state.busy) { state.open("suporte") }
                DesignSettingsItem("Escolher criança e jogar", Icons.Rounded.Refresh, !state.busy) { state.lock(); onChooseChild() }
                RoundedActionButton(onClick = { state.lock(); onLogout() }, enabled = !state.busy) { Text("Sair da conta") }
                DesignSettingsItem("Excluir minha conta", Icons.Rounded.DeleteOutline, !state.busy) { state.open("excluir") }
            } else if (state.page in listOf("suporte", "solicitacao", "excluir")) {
                ParentAccountSupport(state.page, supportUi, state.data?.optString("nome").orEmpty(), state.data?.optString("email").orEmpty(), support::onEvent, state::open)
            } else if (state.page == "tempo") {
                Text("O limite vale para cada criança desta conta. Use 0 para deixar sem limite.")
                AccountField(state.minutes, { state.minutes = it.filter(Char::isDigit).take(4) }, "Minutos por dia", type = KeyboardType.Number, enabled = !state.busy)
                Text("O tempo é contado durante os jogos. O saldo é atualizado ao encerrar cada partida. O dia renova à meia-noite de Brasília.", style = MaterialTheme.typography.bodySmall)
                AccountAction("Salvar limite", state.busy) {
                    val value = state.minutes.toIntOrNull()
                    if (value == null || value !in 0..1440) state.error = "Informe de 0 a 1440 minutos."
                    else state.run { GameApi.saveSettings(state.access, value, state.blocked); state.reload(); state.notice = "Limite salvo." }
                }
            } else if (state.page == "jogos") {
                Text("Jogos bloqueados deixam de aparecer no catálogo de todas as crianças da conta.")
                val games = state.data!!.getJSONArray("jogos")
                (0 until games.length()).forEach { index ->
                    val game = games.getJSONObject(index)
                    if (!SchoolYears.supports(game.getString("ano_escolar"))) return@forEach
                    val slug = game.getString("slug")
                    Row(Modifier.fillMaxWidth()) {
                        Text(game.getString("titulo") + " · " + game.getString("ano_escolar").replace("ano", "º ano"), Modifier.weight(1f))
                        Switch(checked = slug !in state.blocked, enabled = !state.busy,
                            onCheckedChange = { allow -> state.blocked = if (allow) state.blocked - slug else state.blocked + slug })
                    }
                }
                AccountAction("Salvar acesso aos jogos", state.busy) {
                    state.run { GameApi.saveSettings(state.access, state.minutes.toInt(), state.blocked); state.reload(); GameApi.availableGames.clear(); state.notice = "Permissões salvas." }
                }
            } else if (state.page == "perfil") {
                AccountField(state.childName, { state.childName = it }, "Nome da criança", enabled = !state.busy)
                Box {
                    OutlinedButton(enabled = !state.busy, onClick = { yearsExpanded = true }) { Text(SchoolYears.label(state.childYear)) }
                    DropdownMenu(yearsExpanded, { yearsExpanded = false }) {
                        SchoolYears.options.forEach { year ->
                            DropdownMenuItem(text = { Text(year.replace("ano", "º ano")) }, onClick = { state.childYear = year; yearsExpanded = false })
                        }
                    }
                }
                AccountAction("Salvar perfil", state.busy) {
                    if (state.childName.trim().length !in 1..100) state.error = "Informe um nome com até 100 caracteres."
                    else if (!SchoolYears.supports(state.childYear)) state.error = SchoolYears.guidance
                    else state.run { GameApi.updateChild(state.access, state.selected, state.childName.trim(), state.childYear); state.reload(); state.notice = "Perfil atualizado." }
                }
            } else if (state.page == "pin") {
                PinField(state.pin, { state.pin = it }, "PIN atual", !state.busy)
                PinField(state.newPin, { state.newPin = it }, "Novo PIN", !state.busy)
                PinField(state.pinConfirmation, { state.pinConfirmation = it }, "Confirme o novo PIN", !state.busy)
                AccountAction("Salvar PIN", state.busy) {
                    if (!validParentPin(state.pin) || !validParentPin(state.newPin)) state.error = "Use exatamente 4 números em cada PIN."
                    else if (state.newPin != state.pinConfirmation) state.error = "Os PINs precisam ser iguais."
                    else state.run {
                        state.access = GameApi.configureParentPin(state.newPin, state.pinConfirmation, currentPin = state.pin)
                        state.pin = ""; state.newPin = ""; state.pinConfirmation = ""; state.notice = "PIN atualizado."
                    }
                }
            } else if (state.page == "senha") {
                AccountField(state.password, { state.password = it }, "Senha atual da conta", password = true, enabled = !state.busy)
                AccountField(state.newPassword, { state.newPassword = it }, "Nova senha", password = true, enabled = !state.busy, hint = "Pelo menos 8 caracteres.")
                AccountField(state.confirmation, { state.confirmation = it }, "Repita a nova senha", password = true, enabled = !state.busy)
                AccountAction("Salvar nova senha", state.busy) {
                    if (!validPassword(state.newPassword)) state.error = "Use 8 ou mais caracteres. Reduza se a senha for muito longa."
                    else if (state.confirmation != state.newPassword) state.error = "As senhas precisam ser iguais."
                    else state.run { GameApi.changePassword(state.password, state.newPassword); state.password = ""; state.newPassword = ""; state.confirmation = ""; state.notice = "Senha alterada." }
                }
            }
            if (state.busy) CircularProgressIndicator(Modifier.size(24.dp))
        }
    }
}
