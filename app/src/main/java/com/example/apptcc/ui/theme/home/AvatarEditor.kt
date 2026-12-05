package com.example.apptcc.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.ui.game.ChildAvatar
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.LudikoBorders
import com.example.apptcc.ui.theme.LudikoLilacBorder
import com.example.apptcc.ui.theme.LudikoLilacPrimary
import com.example.apptcc.ui.theme.LudikoLilacSurface
import com.example.apptcc.ui.theme.LudikoRadius
import com.example.apptcc.ui.theme.LudikoSurface
import com.example.apptcc.ui.theme.RoundedActionButton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun AvatarBadge(avatar: ChildAvatar, size: Dp = 48.dp) {
    Box(Modifier.size(size).background(Color(android.graphics.Color.parseColor(avatar.color)), CircleShape)
        .semantics { contentDescription = "Avatar: ${avatar.characterOption.name}" }, contentAlignment = Alignment.Center) {
        Text(avatar.characterOption.emoji, fontSize = (size.value * .57f).sp)
    }
}

@Composable
fun AvatarEditor(childId: String, initial: ChildAvatar, onDismiss: () -> Unit,
                 save: suspend (ChildAvatar) -> ChildAvatar, onSaved: (ChildAvatar) -> Unit) {
    var character by rememberSaveable(childId) { mutableStateOf(initial.character) }
    var color by rememberSaveable(childId) { mutableStateOf(initial.color) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val draft = ChildAvatar(character, color)
    AlertDialog(onDismissRequest = { if (!busy) onDismiss() }, shape = RoundedCornerShape(LudikoRadius.CardLarge), containerColor = LudikoSurface,
        title = { Text("Seu avatar", fontFamily = Baloo2FontFamily, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AvatarBadge(draft, 88.dp)
                Text("Escolha seu personagem e sua cor favorita.", fontFamily = Baloo2FontFamily, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, textAlign = TextAlign.Center)
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChildAvatar.characters.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { option ->
                                val selected = character == option.id
                                Column(Modifier.weight(1f)
                                    .background(if (selected) LudikoLilacSurface else LudikoSurface, RoundedCornerShape(LudikoRadius.Input))
                                    .border(if (selected) LudikoBorders.Tactile else LudikoBorders.Hairline,
                                    if (selected) LudikoLilacPrimary else LudikoLilacBorder, RoundedCornerShape(LudikoRadius.Input))
                                    .selectable(selected, enabled = !busy, role = Role.RadioButton, onClick = { character = option.id; error = null })
                                    .padding(vertical = 10.dp, horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(option.emoji, fontSize = 30.sp)
                                    Text(option.name, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                }
                Text("Cor do avatar", style = MaterialTheme.typography.titleSmall)
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChildAvatar.colors.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { option ->
                                val selected = color == option.hex
                                Column(Modifier.weight(1f)
                                    .background(if (selected) LudikoLilacSurface else LudikoSurface, RoundedCornerShape(LudikoRadius.Input))
                                    .border(if (selected) LudikoBorders.Tactile else LudikoBorders.Hairline,
                                    if (selected) LudikoLilacPrimary else LudikoLilacBorder, RoundedCornerShape(LudikoRadius.Input))
                                    .selectable(selected, enabled = !busy, role = Role.RadioButton, onClick = { color = option.hex; error = null })
                                    .padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(Modifier.size(24.dp).background(Color(android.graphics.Color.parseColor(option.hex)), CircleShape))
                                    Text(option.name, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { RoundedActionButton(enabled = !busy, onClick = {
            if (!busy) {
                busy = true; error = null
                scope.launch {
                    try { onSaved(save(draft)) }
                    catch (e: CancellationException) { throw e }
                    catch (e: Exception) { error = e.message ?: "Não foi possível salvar. Tente novamente." }
                    finally { busy = false }
                }
            }
        }) { Text(if (busy) "Salvando…" else "Salvar avatar") } },
        dismissButton = { RoundedActionButton(enabled = !busy, onClick = onDismiss) { Text("Cancelar") } })
}
