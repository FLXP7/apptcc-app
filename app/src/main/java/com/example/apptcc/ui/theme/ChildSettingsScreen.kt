package com.example.apptcc.ui.theme

import com.example.apptcc.ui.game.SchoolYears
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import com.example.apptcc.avatar.AvatarSeedLoader
import com.example.apptcc.avatar.LudikoAvatarPortraitBadge
import com.example.apptcc.avatar.resolveAvatarDrawableKeys
import com.example.apptcc.ui.game.GameApi

@Composable
fun ChildSettingsScreen(onBack: () -> Unit, onChoose: () -> Unit, onParent: () -> Unit, onLogout: () -> Unit) {
    val context = LocalContext.current
    val avatarCatalog = remember(context) { AvatarSeedLoader.loadBundledOrFallback(context).shopCatalog }
    var confirmLogout by remember { mutableStateOf(false) }
    var showCredits by remember { mutableStateOf(false) }
    AccountLayout("Configurações", "Seu perfil e os cuidados com a sua conta.", onBack,
        compactHeader = true, panelColor = RoxoPrincipal.copy(alpha = .65f)) {
        val child = GameApi.child
        child?.let {
            LudikoAvatarPortraitBadge(
                equippedDrawableKeysOrderedByZIndex = resolveAvatarDrawableKeys(it.equippedAvatarItems, avatarCatalog),
                shape = CircleShape,
                contentDescription = "Avatar de ${it.name}",
                modifier = Modifier.size(64.dp).border(2.dp, LudikoLilacBorder, CircleShape)
            )
        }
        Text(child?.name ?: "Escolha um perfil", style = MaterialTheme.typography.titleLarge)
        child?.let { Text(SchoolYears.label(it.schoolYear)) }
        DesignSettingsItem("Trocar ou adicionar criança", Icons.Rounded.Refresh, onClick = onChoose)
        DesignSettingsItem("Área do responsável", Icons.Rounded.Lock, onClick = onParent)
        Text("Nome, série, acesso aos jogos e limite de tempo são ajustados pelo responsável, com a senha da conta.", style = MaterialTheme.typography.bodyMedium)
        HorizontalDivider()
        Text("Sobre o Ludiko", style = MaterialTheme.typography.titleMedium)
        Text("Versão ${com.example.apptcc.BuildConfig.VERSION_NAME}")
        DesignSettingsItem("Créditos dos áudios", Icons.Rounded.MusicNote, onClick = { showCredits = true })
        Text("As conquistas são sincronizadas com a conta ao terminar ou sair de uma partida.", style = MaterialTheme.typography.bodySmall)
        RoundedActionButton(onClick = { confirmLogout = true }) { Text("Sair da conta") }
    }
    if (showCredits) {
        val uri = LocalUriHandler.current
        val credits = remember { JSONArray(context.assets.open("jogos/1ano/g3/audio/credits.json").bufferedReader().use { it.readText() }) }
        AlertDialog(onDismissRequest = { showCredits = false }, title = { Text("Gravações dos animais") },
            text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (index in 0 until credits.length()) {
                    val item = credits.getJSONObject(index)
                    Text("${item.getString("animal")} · ${item.getString("author")}", style = MaterialTheme.typography.titleSmall)
                    Text(item.getString("changes"), style = MaterialTheme.typography.bodySmall)
                    RoundedActionButton(onClick = { uri.openUri(item.getString("source")) }) { Text("Gravação original") }
                    RoundedActionButton(onClick = { uri.openUri(item.getString("licenseUrl")) }) { Text(item.getString("license")) }
                    HorizontalDivider()
                }
            } }, confirmButton = { RoundedActionButton(onClick = { showCredits = false }) { Text("Fechar") } })
    }
    if (confirmLogout) AlertDialog(onDismissRequest = { confirmLogout = false }, title = { Text("Sair da conta?") },
        text = { Text("Você precisará entrar novamente para jogar. Resultados pendentes continuam guardados neste aparelho.") },
        confirmButton = { RoundedActionButton(onClick = onLogout) { Text("Sair") } },
        dismissButton = { RoundedActionButton(onClick = { confirmLogout = false }) { Text("Cancelar") } })
}
