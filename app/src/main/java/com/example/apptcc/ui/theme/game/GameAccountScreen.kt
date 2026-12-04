package com.example.apptcc.ui.game

import android.app.DatePickerDialog
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.apptcc.avatar.AvatarSeedLoader
import com.example.apptcc.avatar.LudikoAvatarPortraitBadge
import com.example.apptcc.avatar.resolveAvatarDrawableKeys
import com.example.apptcc.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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

private fun yearLabel(value: String) = SchoolYears.label(value)

data class ProfilesUiState(
    val authenticated: Boolean = false,
    val creating: Boolean = false,
    val name: String = "",
    val birth: String = "",
    val year: String = "",
    val email: String = "",
    val password: String = "",
    val children: List<GameChild>? = null,
    val busy: Boolean = false,
    val attempted: Boolean = false,
    val error: String? = null,
    val ready: GameChild? = null
)

class AccountProfilesViewModel(
    private val repository: AuthRepository = DefaultAuthRepository
) : ViewModel() {
    private val _state = MutableStateFlow(ProfilesUiState(authenticated = repository.isAuthenticated))
    val state: StateFlow<ProfilesUiState> = _state.asStateFlow()

    fun initialize(requiredChildId: String?) {
        val authenticated = repository.isAuthenticated
        _state.update { it.copy(authenticated = authenticated) }
        if (authenticated && _state.value.children == null && !_state.value.busy) {
            loadProfiles(requiredChildId)
        }
    }

    fun loadProfiles(requiredChildId: String?) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, error = null, authenticated = repository.isAuthenticated) }
        viewModelScope.launch {
            try {
                val list = repository.profiles()
                _state.update {
                    it.copy(
                        authenticated = true,
                        children = list,
                        creating = list.isEmpty() && requiredChildId == null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message, authenticated = repository.isAuthenticated) }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    fun onEmailChange(value: String) = _state.update { it.copy(email = value, error = null) }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }
    fun onNameChange(value: String) = _state.update { it.copy(name = value, error = null) }
    fun onBirthChange(value: String) = _state.update { it.copy(birth = registrationDigits(value, 8), error = null) }
    fun onYearChange(value: String) = _state.update { it.copy(year = value, error = null) }
    fun startCreating() = _state.update { it.copy(creating = true, attempted = false, error = null) }
    fun cancelCreating() = _state.update { it.copy(creating = false, error = null) }
    fun consumeReady() = _state.update { it.copy(ready = null) }

    fun submitLogin(requiredChildId: String?) {
        val current = _state.value
        if (current.busy) return
        if (current.email.isBlank() || current.password.isEmpty()) {
            _state.update { it.copy(error = "Informe seu e-mail e sua senha.") }
            return
        }
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val list = repository.login(current.email, current.password)
                _state.update {
                    it.copy(
                        authenticated = true,
                        children = list,
                        password = "",
                        creating = list.isEmpty() && requiredChildId == null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    fun submitCreateChild() {
        val current = _state.value
        if (current.busy) return
        _state.update { it.copy(attempted = true, error = null) }
        val date = birthDateIso(current.birth)
        if (current.name.trim().length !in 1..100 || date == null || !SchoolYears.supports(current.year)) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                val created = repository.createChild(current.name, date, current.year)
                repository.selectChild(created)
                _state.update { it.copy(ready = created) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    fun selectProfile(context: Context, selected: GameChild) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val score = repository.syncChild(context.applicationContext, selected)
                _state.update { it.copy(ready = selected.copy(score = score)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    fun logout() {
        repository.logout()
        _state.value = ProfilesUiState(authenticated = false)
    }
}

@Composable
fun GameAccountScreen(
    onReady: (GameChild) -> Unit,
    onBack: () -> Unit,
    requiredChildId: String? = null,
    onCreateAccount: (() -> Unit)? = null,
    viewModel: AccountProfilesViewModel = viewModel()
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(ui.ready) {
        ui.ready?.let {
            onReady(it)
            viewModel.consumeReady()
        }
    }
    LaunchedEffect(requiredChildId) {
        viewModel.initialize(requiredChildId)
    }
    val back = {
        if (!ui.busy) {
            if (ui.creating && !ui.children.isNullOrEmpty()) viewModel.cancelCreating() else onBack()
        }
    }
    BackHandler { back() }
    val form = ui.authenticated && ui.creating && requiredChildId == null
    AccountLayout(
        if (form) "Quem vai descobrir\no mundo com a gente?" else if (ui.authenticated) "Hora de brincar." else "Vamos guardar\nsuas conquistas.",
        if (form) "Sua conta está pronta. Agora, crie o perfil da criança para encontrar os jogos da série dela."
        else if (ui.authenticated) "Escolha um perfil para continuar de onde parou."
        else "Peça ao responsável para entrar e escolher quem vai jogar.",
        onBack = back,
        step = if (form) 3 else null,
        busy = ui.busy
    ) {
        when {
            !ui.authenticated -> LoginPromptSection(
                email = ui.email,
                password = ui.password,
                busy = ui.busy,
                error = ui.error,
                onEmailChange = viewModel::onEmailChange,
                onPasswordChange = viewModel::onPasswordChange,
                onSubmit = { viewModel.submitLogin(requiredChildId) },
                onCreateAccount = onCreateAccount
            )
            ui.children == null -> if (ui.busy) CircularProgressIndicator() else {
                AccountError(ui.error)
                AccountAction("Tentar novamente") { viewModel.loadProfiles(requiredChildId) }
            }
            form -> CreateChildSection(
                ui = ui,
                onNameChange = viewModel::onNameChange,
                onBirthChange = viewModel::onBirthChange,
                onYearChange = viewModel::onYearChange,
                onSubmit = viewModel::submitCreateChild,
                onCancel = viewModel::cancelCreating
            )
            else -> ProfilesListSection(
                children = ui.children.orEmpty(),
                requiredChildId = requiredChildId,
                busy = ui.busy,
                error = ui.error,
                onSelect = { viewModel.selectProfile(context, it) },
                onAddChild = viewModel::startCreating
            )
        }
        if (ui.authenticated) {
            RoundedActionButton(enabled = !ui.busy, onClick = viewModel::logout) {
                Text("Sair desta conta")
            }
        }
    }
}

@Composable
private fun LoginPromptSection(
    email: String,
    password: String,
    busy: Boolean,
    error: String?,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onCreateAccount: (() -> Unit)?
) {
    AccountField(email, onEmailChange, "E-mail do responsável", type = KeyboardType.Email, enabled = !busy)
    AccountField(password, onPasswordChange, "Senha", password = true, enabled = !busy)
    AccountError(error)
    AccountAction("Entrar", busy, onSubmit)
    if (onCreateAccount != null) {
        RoundedActionButton(onClick = onCreateAccount, enabled = !busy) {
            Text("Criar conta do responsável")
        }
    }
}

@Composable
private fun CreateChildSection(
    ui: ProfilesUiState,
    onNameChange: (String) -> Unit,
    onBirthChange: (String) -> Unit,
    onYearChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    AccountField(
        ui.name,
        onNameChange,
        "Nome da criança",
        enabled = !ui.busy,
        error = if (ui.attempted && ui.name.trim().length !in 1..100) "Informe o nome, com até 100 caracteres." else null
    )
    AccountField(
        ui.birth,
        onBirthChange,
        "Data de nascimento",
        type = KeyboardType.Number,
        enabled = !ui.busy,
        transformation = RegistrationDateMask,
        hint = "Dia/mês/ano · Ex.: 15/03/2018",
        error = if (ui.attempted && birthDateIso(ui.birth) == null) "Informe uma data válida, anterior ou igual a hoje." else null
    )
    RoundedActionButton(
        enabled = !ui.busy,
        onClick = {
            val calendar = Calendar.getInstance()
            birthDateIso(ui.birth)?.let { calendar.time = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(it)!! }
            DatePickerDialog(
                context,
                { _, y, m, d -> onBirthChange(String.format(Locale.ROOT, "%02d%02d%04d", d, m + 1, y)) },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).apply {
                datePicker.maxDate = System.currentTimeMillis()
                show()
            }
        }
    ) { Text("Escolher no calendário") }
    Text("Em qual série a criança está?", style = MaterialTheme.typography.titleSmall)
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = !ui.busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            Text(if (ui.year.isEmpty()) "Selecionar série escolar" else yearLabel(ui.year))
        }
        DropdownMenu(expanded, { expanded = false }) {
            SchoolYears.options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(yearLabel(option)) },
                    onClick = { onYearChange(option); expanded = false }
                )
            }
        }
    }
    if (ui.attempted && !SchoolYears.supports(ui.year)) {
        Text(SchoolYears.guidance, color = MaterialTheme.colorScheme.error)
    }
    Text("Atividades para crianças do 1º ao 5º ano do Ensino Fundamental.", style = MaterialTheme.typography.bodySmall)
    AccountError(ui.error)
    AccountAction("Salvar perfil e começar", ui.busy, onSubmit)
    if (!ui.children.isNullOrEmpty()) {
        RoundedActionButton(onClick = onCancel, enabled = !ui.busy) { Text("Voltar aos perfis") }
    }
}

@Composable
private fun ProfilesListSection(
    children: List<GameChild>,
    requiredChildId: String?,
    busy: Boolean,
    error: String?,
    onSelect: (GameChild) -> Unit,
    onAddChild: () -> Unit
) {
    val context = LocalContext.current
    val avatarCatalog = remember(context) { AvatarSeedLoader.loadBundledOrFallback(context).shopCatalog }
    val available = remember(children, requiredChildId) {
        children.filter { requiredChildId == null || it.id == requiredChildId }
    }
    if (available.isEmpty()) Text("Entre com a conta do responsável pela criança desta partida.")
    available.forEach { selected ->
        OutlinedButton(
            enabled = !busy,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
            onClick = { onSelect(selected) }
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                LudikoAvatarPortraitBadge(
                    equippedDrawableKeysOrderedByZIndex = resolveAvatarDrawableKeys(selected.equippedAvatarItems, avatarCatalog),
                    shape = CircleShape,
                    contentDescription = "Avatar de ${selected.name}",
                    modifier = Modifier.size(48.dp).border(1.5.dp, LudikoLilacBorder, CircleShape)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(selected.name, style = MaterialTheme.typography.titleMedium)
                    Text(yearLabel(selected.schoolYear))
                }
            }
        }
    }
    AccountError(error)
    if (busy) CircularProgressIndicator()
    if (requiredChildId == null) {
        RoundedActionButton(enabled = !busy, onClick = onAddChild) { Text("+ Adicionar outra criança") }
    }
}
