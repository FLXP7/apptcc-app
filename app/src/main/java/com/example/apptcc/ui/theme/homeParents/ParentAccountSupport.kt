package com.example.apptcc.ui.parents

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.apptcc.ui.theme.*

@Composable
fun ParentAccountSupport(
    page: String,
    ui: AccountSupportUiState,
    name: String,
    email: String,
    onEvent: (AccountSupportEvent) -> Unit,
    onNavigate: (String) -> Unit,
) {
    val context = LocalContext.current
    val sendEmail: (SupportTicket?) -> Unit = { ticket ->
        val subject = ticket?.let { "${it.protocol} · ${it.subject}" } ?: "Contato Ludiko"
        val uri = Uri.parse("mailto:${ui.supportEmail}?subject=${Uri.encode(subject)}&body=${Uri.encode(ticket?.message.orEmpty())}")
        try { context.startActivity(Intent(Intent.ACTION_SENDTO, uri)) }
        catch (_: ActivityNotFoundException) { onEvent(AccountSupportEvent.ShowError("Nenhum aplicativo de e-mail disponível. Escreva para ${ui.supportEmail}.")) }
    }
    AccountError(ui.error)
    when (page) {
        "suporte" -> {
            ParentProfileCard(name, email)
            Text("Dúvidas, sugestões ou algum jogo com problema? Conte para a equipe Ludiko.")
            Text("Não envie senhas, PIN, CPF ou dados pessoais das crianças.", style = MaterialTheme.typography.bodySmall)
            ui.receipt?.let { SupportReceiptCard(it) { sendEmail(it) } }
            SupportTicketForm(ui.subject, ui.message, ui.busy, onEvent)
            HorizontalDivider()
            SupportTicketList(ui.tickets, ui.busy, { onEvent(AccountSupportEvent.Refresh) }) {
                onEvent(AccountSupportEvent.SelectTicket(it)); onNavigate("solicitacao")
            }
            Text("Contato: ${ui.supportEmail}", style = MaterialTheme.typography.bodySmall)
        }
        "solicitacao" -> ui.selected?.let { SupportTicketDetail(it, ui.busy) { sendEmail(it) } }
        "excluir" -> {
            ParentProfileCard(name, email)
            DeleteAccountSection(ui, onEvent) { onNavigate("config") }
        }
    }
}

@Composable
fun ParentProfileCard(name: String, email: String) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium)
            Text(email, style = MaterialTheme.typography.bodyMedium)
            Text("Responderemos pelo e-mail da sua conta.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun SupportReceiptCard(receipt: SupportTicket, onForward: () -> Unit) {
    Surface(color = IdentidadeVerdeSuave, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Solicitação registrada", style = MaterialTheme.typography.titleMedium)
            Text(receipt.protocol, style = MaterialTheme.typography.bodySmall)
            if (!receipt.notified) {
                Text("Sua mensagem está salva. A notificação por e-mail ainda não foi confirmada; você também pode encaminhá-la à equipe.")
                RoundedActionButton(onClick = onForward) { Text("Encaminhar por e-mail") }
            }
        }
    }
}

@Composable
fun SupportTicketForm(subject: String, message: String, busy: Boolean, onEvent: (AccountSupportEvent) -> Unit) {
    AccountField(subject, { onEvent(AccountSupportEvent.SubjectChanged(it)) }, "Assunto", enabled = !busy, hint = "De 3 a 100 caracteres.")
    OutlinedTextField(value = message, onValueChange = { onEvent(AccountSupportEvent.MessageChanged(it)) },
        label = { Text("Sua mensagem") }, modifier = Modifier.fillMaxWidth(), minLines = 4, maxLines = 8,
        enabled = !busy, shape = RoundedCornerShape(16.dp), supportingText = { Text("${message.length}/2000 caracteres") })
    AccountAction("Enviar mensagem", busy) { onEvent(AccountSupportEvent.Send) }
}

@Composable
fun SupportTicketList(tickets: List<SupportTicket>?, busy: Boolean, onRefresh: () -> Unit, onSelect: (SupportTicket) -> Unit) {
    Text("Minhas solicitações", style = MaterialTheme.typography.titleMedium)
    RoundedActionButton(onClick = onRefresh, enabled = !busy) { Text("Atualizar solicitações") }
    when {
        tickets == null -> Unit
        tickets.isEmpty() -> Text("Você ainda não enviou solicitações.")
        else -> {
            Text("Até 50 solicitações mais recentes.", style = MaterialTheme.typography.bodySmall)
            tickets.forEach { ticket ->
                RoundedActionButton(onClick = { onSelect(ticket) }, enabled = !busy) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Text(ticket.subject, style = MaterialTheme.typography.titleSmall)
                        Text(if (ticket.answered) "Respondida" else "Registrada", style = MaterialTheme.typography.bodySmall)
                        Text(ticket.date, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun SupportTicketDetail(ticket: SupportTicket, busy: Boolean, onEmail: () -> Unit) {
    Text(ticket.subject, style = MaterialTheme.typography.titleLarge)
    Text(ticket.protocol, style = MaterialTheme.typography.bodySmall)
    Text(ticket.message)
    HorizontalDivider()
    Text(if (ticket.answered) "Respondida" else "Solicitação registrada")
    Text(ticket.answer.ifBlank { "A equipe pode responder pelo e-mail da sua conta." })
    RoundedActionButton(onClick = onEmail, enabled = !busy) { Text("Continuar por e-mail") }
}

@Composable
fun DeleteAccountSection(ui: AccountSupportUiState, onEvent: (AccountSupportEvent) -> Unit, onKeep: () -> Unit) {
    Text("Esta ação é definitiva", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.error)
    Text("Serão excluídos sua conta, todos os perfis de criança, pontos, partidas, histórico, configurações e solicitações de suporte salvas no aplicativo.")
    Text("Mensagens já enviadas por e-mail não são apagadas das caixas de correio. Para apagar apenas um perfil, não exclua a conta inteira.", style = MaterialTheme.typography.bodySmall)
    AccountField(ui.password, { onEvent(AccountSupportEvent.PasswordChanged(it)) }, "Senha atual da conta", password = true, enabled = !ui.busy)
    AccountField(ui.confirmation, { onEvent(AccountSupportEvent.ConfirmationChanged(it)) }, "Digite EXCLUIR", enabled = !ui.busy)
    Row(Modifier.fillMaxWidth()) {
        Checkbox(checked = ui.acknowledged, onCheckedChange = { onEvent(AccountSupportEvent.AcknowledgedChanged(it)) }, enabled = !ui.busy)
        Text("Entendo que perderei os dados de todas as crianças e que não poderei desfazer a exclusão.", Modifier.weight(1f))
    }
    Button(onClick = { onEvent(AccountSupportEvent.RequestDeletion) }, enabled = !ui.busy, shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Excluir minha conta") }
    RoundedActionButton(onClick = onKeep, enabled = !ui.busy) { Text("Manter minha conta") }
    if (ui.confirmingDeletion) AlertDialog(onDismissRequest = { onEvent(AccountSupportEvent.DismissDeletion) },
        title = { Text("Excluir a conta inteira?") },
        text = { Text("Todos os perfis e o progresso das crianças serão removidos. Essa ação não poderá ser desfeita.") },
        confirmButton = { TextButton(enabled = !ui.busy, onClick = { onEvent(AccountSupportEvent.ConfirmDeletion) }) {
            Text("Excluir definitivamente", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { onEvent(AccountSupportEvent.DismissDeletion) }, enabled = !ui.busy) { Text("Cancelar") } })
}
