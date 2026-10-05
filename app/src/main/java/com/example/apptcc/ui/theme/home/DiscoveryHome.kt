package com.example.apptcc.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.R
import com.example.apptcc.ui.theme.ComicNeeFontFamily
import com.example.apptcc.ui.theme.GameClayButton
import com.example.apptcc.ui.theme.GameColors

@Composable
fun HomeScreen(uiState: HomeUiState, onConfigClick: () -> Unit,
               onGameClick: (String) -> Unit = {}, onAvatarClick: () -> Unit = {}, schoolYear: String = "") {
    var tab by rememberSaveable(uiState.childId) { mutableStateOf("inicio") }
    var selected by rememberSaveable(uiState.childId) { mutableStateOf<String?>(null) }
    var showScore by rememberSaveable(uiState.childId) { mutableStateOf(false) }
    val savedPages = rememberSaveableStateHolder()
    BackHandler(tab == "jogos") { tab = "inicio" }
    Scaffold(containerColor = Color.White, contentWindowInsets = WindowInsets(0), bottomBar = {
        Column(Modifier.fillMaxWidth().background(Color.White)) {
            HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = Color(0xFFECE3F3))
            Row(Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AdventureNavItem("Início", Icons.Rounded.Home, tab == "inicio", Modifier.weight(1f)) { tab = "inicio" }
                AdventureNavItem("Jogos", Icons.Rounded.SportsEsports, tab == "jogos", Modifier.weight(1f)) { tab = "jogos" }
                AdventureNavItem("Meu avatar", Icons.Rounded.Face, false, Modifier.weight(1f), onAvatarClick)
            }
        }
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            savedPages.SaveableStateProvider("${uiState.childId}/$tab") {
                if (tab == "inicio") DiscoveryHome(uiState, schoolYear, onConfigClick, onAvatarClick,
                    onGameClick, { showScore = true }, { selected = it; tab = "jogos" })
                else GamesCatalogScreen(uiState, onConfigClick, onGameClick, onAvatarClick, selected, schoolYear) { selected = it }
            }
        }
    }
    if (showScore) AlertDialog(onDismissRequest = { showScore = false },
        icon = { Icon(Icons.Rounded.AutoAwesome, null, tint = GameColors.AdultBlue) },
        title = { Text("Suas descobertas", fontFamily = ComicNeeFontFamily, fontWeight = FontWeight.Bold) },
        text = { Text("Você acumulou ${uiState.score} pontos nas brincadeiras. Explore os jogos e continue aprendendo no seu ritmo.") },
        confirmButton = { TextButton(onClick = { showScore = false }) { Text("Continuar") } })
}

@Composable
private fun AdventureNavItem(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier, action: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(20.dp))
        .background(if (selected) GameColors.LilacSurface else Color.Transparent)
        .selectable(selected, role = Role.Tab, onClick = action).padding(horizontal = 4.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, tint = if (selected) Color(0xFF78548B) else GameColors.Muted, modifier = Modifier.size(23.dp))
        Text(label, color = if (selected) Color(0xFF78548B) else GameColors.Muted,
            fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
private fun DiscoveryHome(state: HomeUiState, year: String, onConfig: () -> Unit, onAvatar: () -> Unit,
                          onGame: (String) -> Unit, onScore: () -> Unit, explore: (String?) -> Unit) {
    val category = state.categories.firstOrNull { it.title.contains("portug", ignoreCase = true) } ?: state.categories.firstOrNull()
    val section = state.sections.firstOrNull { it.categoryId == category?.id && it.cards.any { c -> c.enabled && c.slug != null } }
    val featured = section?.cards?.firstOrNull { it.enabled && it.slug != null }
    LazyColumn(Modifier.fillMaxSize().testTag("discovery-home"),
        contentPadding = PaddingValues(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { HomeHeader(state.childName, onConfig, state.avatar, onAvatar, year) }
        item { DiscoveryWelcome(state.childName) }
        item { DiscoveryScore(state.score, onScore) }
        item {
            Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                AdventureTitle("Vamos brincar", Modifier.weight(1f))
                Text("No seu ritmo", color = GameColors.Muted, fontSize = 11.sp)
            }
        }
        if (featured != null) item { FeaturedDiscovery(category!!, section, featured) { featured.slug?.let(onGame) } }
        items(state.categories.filter { it.id != category?.id }.chunked(2)) { pair ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { item -> CategoryShortcut(item, Modifier.weight(1f)) { explore(item.id) } }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item { GameClayButton("Ver todos os jogos", { explore(null) }, Modifier.padding(horizontal = 20.dp), showPlay = true) }
    }
}

@Composable
private fun DiscoveryWelcome(name: String) {
    val narration = rememberHomeNarration()
    Surface(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), color = GameColors.Lilac, shape = RoundedCornerShape(26.dp)) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(color = Color.White, shape = RoundedCornerShape(12.dp)) {
                    Text("VAMOS APRENDER!", Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        color = GameColors.AdultBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
                }
                Text("Mais uma\ndescoberta!", color = GameColors.Ink, fontFamily = ComicNeeFontFamily,
                    fontSize = 29.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
                Button(onClick = { narration.toggle("Olá, $name! Vamos aprender? Escolha uma brincadeira e descubra algo novo no seu ritmo.") },
                    enabled = narration.ready, shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = GameColors.AdultBlue),
                    contentPadding = PaddingValues(horizontal = 15.dp, vertical = 12.dp)) {
                    Icon(if (narration.speaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (narration.speaking) "Parar" else "Ouvir", fontWeight = FontWeight.Bold)
                }
                narration.error?.let { Text(it, fontSize = 12.sp, color = GameColors.Ink) }
            }
            Image(painterResource(R.drawable.aluno_icon), null, Modifier.width(94.dp).height(145.dp))
        }
    }
}

@Composable
private fun DiscoveryScore(score: Int, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
        color = Color(0xFFFFF7DF), shape = RoundedCornerShape(22.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(color = GameColors.Solar, shape = RoundedCornerShape(15.dp)) {
                Icon(Icons.Rounded.AutoAwesome, null, Modifier.padding(10.dp).size(23.dp), tint = Color(0xFF785700))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("$score pontos acumulados", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = GameColors.Ink)
                Text("Cada descoberta conta", fontSize = 12.sp, color = Color(0xFF785700))
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = GameColors.Muted, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
private fun FeaturedDiscovery(category: CategoryItemUi, section: ActivitySectionUi, game: ActivityCardUi, play: () -> Unit) {
    Card(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, Color(0xFFD8E9EF)), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)) {
        AdventureScene(category.title, game.emoji, Modifier.fillMaxWidth().height(125.dp))
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(section.title.uppercase(), color = GameColors.Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = .9.sp)
            AdventureTitle(category.title)
            Text(categoryDescription(category.title), fontSize = 13.sp, color = GameColors.Muted)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.PlayCircle, null, tint = GameColors.AdultBlue, modifier = Modifier.size(24.dp))
                Text(game.title, color = GameColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.AutoAwesome, null, tint = GameColors.AdultBlue, modifier = Modifier.size(17.dp))
            }
            GameClayButton("Brincar", play, showPlay = true)
        }
    }
}

@Composable
private fun CategoryShortcut(item: CategoryItemUi, modifier: Modifier, explore: () -> Unit) {
    Surface(onClick = explore, modifier = modifier, color = categoryTint(item.title), shape = RoundedCornerShape(23.dp)) {
        Column(Modifier.padding(16.dp).heightIn(min = 78.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(item.icon, null, tint = categoryInk(item.title), modifier = Modifier.size(32.dp))
            Text(item.title, color = GameColors.Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun AdventureTitle(text: String, modifier: Modifier = Modifier, size: Int = 24) {
    Text(text, modifier, color = GameColors.Ink, fontFamily = ComicNeeFontFamily,
        fontSize = size.sp, lineHeight = (size + 5).sp, fontWeight = FontWeight.Bold)
}

private fun categoryDescription(title: String) = when {
    title.contains("portug", true) -> "Uma brincadeira com sons e primeiras letras."
    title.contains("matem", true) -> "Números e pequenas descobertas para brincar."
    else -> "Um mundo de curiosidades para explorar."
}
private fun categoryTint(title: String) = when {
    title.contains("matem", true) -> Color(0xFFF0F8E9)
    title.contains("portug", true) -> Color(0xFFE6F3F8)
    else -> Color(0xFFFFEAE3)
}
private fun categoryInk(title: String) = when {
    title.contains("matem", true) -> Color(0xFF49773D)
    title.contains("portug", true) -> GameColors.AdultBlue
    else -> Color(0xFFAA5948)
}
