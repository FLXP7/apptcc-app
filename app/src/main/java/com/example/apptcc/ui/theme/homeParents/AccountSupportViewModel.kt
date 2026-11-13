package com.example.apptcc.ui.parents

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.apptcc.ui.game.GameApi
import com.example.apptcc.ui.game.ParentAccessExpired
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

const val DEFAULT_SUPPORT_EMAIL = "ludikotcc@gmail.com"

data class SupportTicket(
    val protocol: String,
    val subject: String,
    val message: String,
    val answered: Boolean,
    val answer: String,
    val date: String,
    val notified: Boolean,
)

data class SupportInbox(val tickets: List<SupportTicket>, val supportEmail: String)

interface AccountSupportRepository {
    suspend fun inbox(access: String): SupportInbox
    suspend fun send(access: String, requestId: String, subject: String, message: String): SupportTicket
    suspend fun deleteAccount(access: String, password: String, confirmation: String)
}

class GameApiAccountSupportRepository(context: Context) : AccountSupportRepository {
    private val context = context.applicationContext

    override suspend fun inbox(access: String): SupportInbox {
        val json = GameApi.supportRequests(access)
        val rows = json.optJSONArray("data")
        return SupportInbox(
            (0 until (rows?.length() ?: 0)).map { rows!!.getJSONObject(it).toTicket() },
            json.optString("email_suporte").ifBlank { DEFAULT_SUPPORT_EMAIL },
        )
    }

    override suspend fun send(access: String, requestId: String, subject: String, message: String) =
        GameApi.contactSupport(access, requestId, subject, message).toTicket()

    override suspend fun deleteAccount(access: String, password: String, confirmation: String) =
        GameApi.deleteAccount(context, access, password, confirmation)

    private fun JSONObject.toTicket() = SupportTicket(
        protocol = optString("protocolo"),
        subject = optString("assunto"),
        message = optString("mensagem"),
        answered = optString("status") == "respondida",
        answer = optString("resposta"),
        date = optString("createdAt").take(10).split("-").reversed().joinToString("/"),
        notified = optBoolean("notificacao_enviada"),
    )
}

internal fun supportValidation(subject: String, message: String): String? = when {
    subject.trim().length !in 3..100 -> "Informe um assunto com 3 a 100 caracteres."
    message.trim().length !in 10..2000 -> "Escreva uma mensagem com 10 a 2000 caracteres."
    else -> null
}

data class AccountSupportUiState(
    val subject: String = "",
    val message: String = "",
    val requestId: String = UUID.randomUUID().toString(),
    val tickets: List<SupportTicket>? = null,
    val supportEmail: String = DEFAULT_SUPPORT_EMAIL,
    val receipt: SupportTicket? = null,
    val selected: SupportTicket? = null,
    val password: String = "",
    val confirmation: String = "",
    val acknowledged: Boolean = false,
    val confirmingDeletion: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
) {
    val canRequestDeletion get() = password.isNotBlank() && confirmation == "EXCLUIR" && acknowledged
}

sealed interface AccountSupportEvent {
    data class Enter(val access: String, val page: String) : AccountSupportEvent
    data class SubjectChanged(val value: String) : AccountSupportEvent
    data class MessageChanged(val value: String) : AccountSupportEvent
    data object Send : AccountSupportEvent
    data object Refresh : AccountSupportEvent
    data class SelectTicket(val ticket: SupportTicket) : AccountSupportEvent
    data class PasswordChanged(val value: String) : AccountSupportEvent
    data class ConfirmationChanged(val value: String) : AccountSupportEvent
    data class AcknowledgedChanged(val value: Boolean) : AccountSupportEvent
    data object RequestDeletion : AccountSupportEvent
    data object DismissDeletion : AccountSupportEvent
    data object ConfirmDeletion : AccountSupportEvent
    data class ShowError(val message: String) : AccountSupportEvent
}

sealed interface AccountSupportEffect {
    data object AccountDeleted : AccountSupportEffect
    data class AccessExpired(val message: String?) : AccountSupportEffect
}

class AccountSupportViewModel(private val repository: AccountSupportRepository) : ViewModel() {
    private val _state = MutableStateFlow(AccountSupportUiState())
    val state: StateFlow<AccountSupportUiState> = _state.asStateFlow()
    private val _effects = Channel<AccountSupportEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()
    private var access = ""
    private var page = ""
    private var job: Job? = null

    fun onEvent(event: AccountSupportEvent) {
        when (event) {
            is AccountSupportEvent.Enter -> enter(event.access, event.page)
            is AccountSupportEvent.SubjectChanged -> _state.update { it.copy(subject = event.value.take(100), requestId = UUID.randomUUID().toString()) }
            is AccountSupportEvent.MessageChanged -> _state.update { it.copy(message = event.value.take(2000), requestId = UUID.randomUUID().toString()) }
            AccountSupportEvent.Send -> send()
            AccountSupportEvent.Refresh -> execute { loadInbox() }
            is AccountSupportEvent.SelectTicket -> _state.update { it.copy(selected = event.ticket) }
            is AccountSupportEvent.PasswordChanged -> _state.update { it.copy(password = event.value) }
            is AccountSupportEvent.ConfirmationChanged -> _state.update { it.copy(confirmation = event.value.take(7)) }
            is AccountSupportEvent.AcknowledgedChanged -> _state.update { it.copy(acknowledged = event.value) }
            AccountSupportEvent.RequestDeletion -> _state.update {
                if (it.canRequestDeletion) it.copy(confirmingDeletion = true, error = null)
                else it.copy(error = "Confirme sua senha, digite EXCLUIR e aceite a exclusão definitiva.")
            }
            AccountSupportEvent.DismissDeletion -> _state.update { if (it.busy) it else it.copy(confirmingDeletion = false) }
            AccountSupportEvent.ConfirmDeletion -> deleteAccount()
            is AccountSupportEvent.ShowError -> _state.update { it.copy(error = event.message) }
        }
    }

    private fun enter(access: String, page: String) {
        val previous = this.page
        this.page = page
        if (access != this.access) {
            job?.cancel()
            this.access = access
            _state.value = AccountSupportUiState()
        }
        if (access.isEmpty()) return
        if (page != previous) _state.update { it.copy(error = null, password = "", confirmation = "", acknowledged = false, confirmingDeletion = false) }
        if (page == "suporte" && (previous != "solicitacao" || _state.value.tickets == null)) execute { loadInbox() }
    }

    private fun send() {
        val current = _state.value
        val error = supportValidation(current.subject, current.message)
        if (error != null) return _state.update { it.copy(error = error) }
        execute {
            val receipt = repository.send(access, current.requestId, current.subject.trim(), current.message.trim())
            _state.update { it.copy(receipt = receipt, subject = "", message = "", requestId = UUID.randomUUID().toString()) }
            loadInbox()
        }
    }

    private fun deleteAccount() {
        val current = _state.value
        if (!current.canRequestDeletion) return
        _state.update { it.copy(confirmingDeletion = false) }
        execute {
            repository.deleteAccount(access, current.password, current.confirmation)
            _state.value = AccountSupportUiState()
            _effects.send(AccountSupportEffect.AccountDeleted)
        }
    }

    private suspend fun loadInbox() {
        val inbox = repository.inbox(access)
        _state.update { it.copy(tickets = inbox.tickets, supportEmail = inbox.supportEmail) }
    }

    private fun execute(action: suspend () -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, error = null) }
        job = viewModelScope.launch {
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (e: ParentAccessExpired) { _effects.send(AccountSupportEffect.AccessExpired(e.message)) }
            catch (e: Exception) { _state.update { it.copy(error = e.message ?: "Não foi possível concluir. Tente novamente.") } }
            finally { _state.update { it.copy(busy = false) } }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { AccountSupportViewModel(GameApiAccountSupportRepository(this[APPLICATION_KEY]!!)) }
        }
    }
}
