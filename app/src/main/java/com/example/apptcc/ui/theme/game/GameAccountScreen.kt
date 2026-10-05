package com.example.apptcc.ui.game

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.apptcc.ui.theme.*
import com.example.apptcc.ui.home.AvatarBadge
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

fun birthDateIso(input: String): String? {
    val value = if (input.matches(Regex("[0-9]{8}")))
        "${input.take(2)}/${input.substring(2, 4)}/${input.takeLast(4)}" else input
    if (!Regex("[0-9]{2}/[0-9]{2}/[0-9]{4}").matches(value)) return null
    return try {
        val format = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).apply { isLenient = false }
        val date = format.parse(value) ?: return null
        if (format.format(date) != value || date.after(java.util.Date()) || value.takeLast(4).toInt() < 1900) null
        else SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(date)
    } catch (_: Exception) { null }
}

private fun yearLabel(value: String) = if (value == "infantil") "Educação infantil" else value.replace("ano", "º ano")

class AccountProfilesViewModel : ViewModel() {
    val creating = mutableStateOf(false)
    val name = mutableStateOf("")
    val birth = mutableStateOf("")
    val year = mutableStateOf("")
    val expanded = mutableStateOf(false)
    val email = mutableStateOf("")
    val password = mutableStateOf("")
    val children = mutableStateOf<List<GameChild>?>(null)
    val busy = mutableStateOf(false)
    val attempted = mutableStateOf(false)
    val error = mutableStateOf<String?>(null)
    val ready = mutableStateOf<GameChild?>(null)
}

@Composable
fun GameAccountScreen(onReady: (GameChild) -> Unit, onBack: () -> Unit, requiredChildId: String? = null,
                      onCreateAccount: (() -> Unit)? = null) {
    val state: AccountProfilesViewModel = viewModel()
    var creating by state.creating
    var name by state.name
    var birth by state.birth
    var year by state.year
    var expanded by state.expanded
    var email by state.email
    var password by state.password
    var children by state.children
    var busy by state.busy
    var attempted by state.attempted
    var error by state.error
    val scope = state.viewModelScope
    val context = LocalContext.current
    val applicationContext = context.applicationContext
    LaunchedEffect(state.ready.value) { state.ready.value?.let { onReady(it); state.ready.value = null } }
    val back = { if (!busy) { if (creating && !children.isNullOrEmpty()) creating = false else onBack() } }
    BackHandler { back() }
    suspend fun loadProfiles() {
        busy = true; error = null
        try { children = GameApi.profiles(); if (children!!.isEmpty() && requiredChildId == null) creating = true }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = e.message }
        finally { busy = false }
    }
    LaunchedEffect(Unit) { if (GameApi.token != null && children == null && !busy) scope.launch { loadProfiles() } }
    val authenticated = GameApi.token != null
    val form = authenticated && creating && requiredChildId == null
    AccountLayout(if (form) "Quem vai descobrir\no mundo com a gente?" else if (authenticated) "Hora de brincar." else "Vamos guardar\nsuas conquistas.",
        if (form) "Sua conta está pronta. Agora, crie o perfil da criança para encontrar os jogos da série dela."
        else if (authenticated) "Escolha um perfil para continuar de onde parou."
        else "Peça ao responsável para entrar e escolher quem vai jogar.", onBack = back, step = if (form) 3 else null, busy = busy) {
        if (!authenticated) {
            AccountField(email, { email = it }, "E-mail do responsável", type = KeyboardType.Email, enabled = !busy)
            AccountField(password, { password = it }, "Senha", password = true, enabled = !busy)
            AccountError(error)
            AccountAction("Entrar", busy) {
                if (email.isBlank() || password.isEmpty()) { error = "Informe seu e-mail e sua senha." }
                else scope.launch {
                    busy = true; error = null
                    try { children = GameApi.login(email, password); password = ""; creating = children!!.isEmpty() && requiredChildId == null }
                    catch (e: CancellationException) { throw e }
                    catch (e: Exception) { error = e.message }
                    finally { busy = false }
                }
            }
            if (onCreateAccount != null) RoundedActionButton(onClick = onCreateAccount, enabled = !busy) { Text("Criar conta do responsável") }
        } else if (children == null) {
            if (busy) CircularProgressIndicator() else {
                AccountError(error)
                AccountAction("Tentar novamente") { scope.launch { loadProfiles() } }
            }
        } else if (form) {
            AccountField(name, { name = it }, "Nome da criança", enabled = !busy,
                error = if (attempted && name.trim().length !in 1..100) "Informe o nome, com até 100 caracteres." else null)
            AccountField(birth, { birth = registrationDigits(it, 8) }, "Data de nascimento", type = KeyboardType.Number, enabled = !busy,
                transformation = RegistrationDateMask,
                hint = "Dia/mês/ano · Ex.: 15/03/2018", error = if (attempted && birthDateIso(birth) == null) "Informe uma data válida, anterior ou igual a hoje." else null)
            RoundedActionButton(enabled = !busy, onClick = {
                val calendar = Calendar.getInstance()
                birthDateIso(birth)?.let { calendar.time = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(it)!! }
                DatePickerDialog(context, { _, y, m, d -> birth = String.format(Locale.ROOT, "%02d%02d%04d", d, m + 1, y) },
                    calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).apply {
                    datePicker.maxDate = System.currentTimeMillis()
                    show()
                }
            }) { Text("Escolher no calendário") }
            Text("Em qual série a criança está?", style = MaterialTheme.typography.titleSmall)
            Box {
                OutlinedButton(onClick = { expanded = true }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(if (year.isEmpty()) "Selecionar série escolar" else yearLabel(year))
                }
                DropdownMenu(expanded, { expanded = false }) {
                    (listOf("infantil") + (1..9).map { "${it}ano" }).forEach { option ->
                        DropdownMenuItem(text = { Text(yearLabel(option)) }, onClick = { year = option; expanded = false })
                    }
                }
            }
            if (attempted && year.isEmpty()) Text("Selecione a série escolar.", color = MaterialTheme.colorScheme.error)
            Text("A série ajuda a mostrar atividades adequadas ao momento de aprendizado.", style = MaterialTheme.typography.bodySmall)
            AccountError(error)
            AccountAction("Salvar perfil e começar", busy) {
                attempted = true
                val date = birthDateIso(birth)
                if (name.trim().length in 1..100 && date != null && year.isNotEmpty()) scope.launch {
                    busy = true; error = null
                    try { val created = GameApi.createChild(name, date, year); GameApi.child = created; state.ready.value = created }
                    catch (e: CancellationException) { throw e }
                    catch (e: Exception) { error = e.message }
                    finally { busy = false }
                }
            }
            if (!children.isNullOrEmpty()) RoundedActionButton(onClick = { creating = false }, enabled = !busy) { Text("Voltar aos perfis") }
        } else {
            val available = children!!.filter { requiredChildId == null || it.id == requiredChildId }
            if (available.isEmpty()) Text("Entre com a conta do responsável pela criança desta partida.")
            available.forEach { selected ->
                OutlinedButton(enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp), onClick = {
                    scope.launch {
                        busy = true; error = null
                        try { val score = GameApi.sync(applicationContext, selected); state.ready.value = selected.copy(score = score) }
                        catch (e: CancellationException) { throw e }
                        catch (e: Exception) { error = e.message }
                        finally { busy = false }
                    }
                }) { Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    AvatarBadge(selected.avatar)
                    Spacer(Modifier.width(12.dp))
                    Column { Text(selected.name, style = MaterialTheme.typography.titleMedium); Text(yearLabel(selected.schoolYear)) }
                } }
            }
            AccountError(error)
            if (busy) CircularProgressIndicator()
            if (requiredChildId == null) RoundedActionButton(enabled = !busy, onClick = { creating = true; attempted = false; error = null }) { Text("+ Adicionar outra criança") }
        }
        if (authenticated) RoundedActionButton(enabled = !busy, onClick = {
            GameApi.logout(); children = null; creating = false; password = ""; error = null; attempted = false
        }) { Text("Sair desta conta") }
    }
}
