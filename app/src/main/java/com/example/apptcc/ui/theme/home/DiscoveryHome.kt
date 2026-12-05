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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.apptcc.R
import com.example.apptcc.ai.CindyActivity
import com.example.apptcc.ai.CindyCompanionCard
import com.example.apptcc.ai.CindyUiState
import com.example.apptcc.ai.CindyVoiceState
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.GameClayButton
import com.example.apptcc.ui.theme.GameColors
import com.example.apptcc.ui.theme.LudikoBackground
import com.example.apptcc.ui.theme.LudikoBorders
import com.example.apptcc.ui.theme.LudikoElevation
import com.example.apptcc.ui.theme.LudikoErrorDeep
import com.example.apptcc.ui.theme.LudikoGreenBorder
import com.example.apptcc.ui.theme.LudikoGreenDeep
import com.example.apptcc.ui.theme.LudikoGreenSoft
import com.example.apptcc.ui.theme.LudikoLilacBorder
import com.example.apptcc.ui.theme.LudikoLilacDeep
import com.example.apptcc.ui.theme.LudikoLilacSoft
import com.example.apptcc.ui.theme.LudikoRadius
import com.example.apptcc.ui.theme.LudikoSurface
import com.example.apptcc.ui.theme.LudikoTealBorder
import com.example.apptcc.ui.theme.LudikoTealDeep
import com.example.apptcc.ui.theme.LudikoTealSoft

@Composable
fun HomeScreen(uiState: HomeUiState, onConfigClick: () -> Unit,
               onGameClick: (String) -> Unit = {}, onAvatarClick: () -> Unit = {}, schoolYear: String = "",
               welcomeVoiceState: CindyVoiceState = CindyVoiceState.Idle,
               onToggleWelcomeVoice: (String) -> Unit = {},
               onStopWelcomeVoice: () -> Unit = {},
               onAskCindy: () -> Unit = {},
               cindyState: CindyUiState = CindyUiState.Idle,
               avatarDrawableKeys: List<String> = emptyList()) {
    var tab by rememberSaveable(uiState.childId) { mutableStateOf("inicio") }
    var selected by rememberSaveable(uiState.childId) { mutableStateOf<String?>(null) }
    var showScore by rememberSaveable(uiState.childId) { mutableStateOf(false) }
    val savedPages = rememberSaveableStateHolder()
    BackHandler(tab == "jogos") { tab = "inicio" }
    Scaffold(containerColor = LudikoBackground, contentWindowInsets = WindowInsets(0), bottomBar = {
        Column(Modifier.fillMaxWidth().background(LudikoSurface)) {
            HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = LudikoLilacBorder)
            Row(Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AdventureNavItem("Início", Icons.Rounded.Home, tab == "inicio", Modifier.weight(1f)) { tab = "inicio" }
                AdventureNavItem("Jogos", Icons.Rounded.SportsEsports, tab == "jogos", Modifier.weight(1f)) {
                    onStopWelcomeVoice()
                    tab = "jogos"
                }
                AdventureNavItem("Meu avatar", Icons.Rounded.Face, false, Modifier.weight(1f)) {
                    onStopWelcomeVoice()
                    onAvatarClick()
                }
            }
        }
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            savedPages.SaveableStateProvider("${uiState.childId}/$tab") {
                if (tab == "inicio") DiscoveryHome(uiState, schoolYear, onConfigClick, onAvatarClick,
                    onGameClick, { showScore = true }, { onStopWelcomeVoice(); selected = it; tab = "jogos" },
                    welcomeVoiceState, onToggleWelcomeVoice, onStopWelcomeVoice, onAskCindy, cindyState, avatarDrawableKeys)
                else GamesCatalogScreen(uiState, onConfigClick, onGameClick, onAvatarClick, selected, schoolYear, avatarDrawableKeys) { selected = it }
            }
        }
    }
    if (showScore) AlertDialog(onDismissRequest = { showScore = false },
        icon = { Icon(Icons.Rounded.AutoAwesome, null, tint = GameColors.Green) },
        title = { Text("Suas descobertas", fontFamily = Baloo2FontFamily, fontWeight = FontWeight.Bold) },
        text = { Text("Você acumulou ${uiState.score} pontos nas brincadeiras. Explore os jogos e continue aprendendo no seu ritmo.", fontFamily = Baloo2FontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp) },
        confirmButton = { TextButton(onClick = { showScore = false }) { Text("Continuar", fontFamily = Baloo2FontFamily, fontWeight = FontWeight.Bold) } })
}

@Composable
private fun AdventureNavItem(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier, action: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(LudikoRadius.Card))
        .background(if (selected) GameColors.LilacSurface else Color.Transparent)
        .selectable(selected, role = Role.Tab, onClick = action).padding(horizontal = 4.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, tint = if (selected) GameColors.Purple else GameColors.Muted, modifier = Modifier.size(24.dp))
        Text(label, color = if (selected) GameColors.PurpleDepth else GameColors.Muted,
            fontFamily = Baloo2FontFamily, fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
private fun DiscoveryHome(state: HomeUiState, year: String, onConfig: () -> Unit, onAvatar: () -> Unit,
                          onGame: (String) -> Unit, onScore: () -> Unit, explore: (String?) -> Unit,
                          welcomeVoiceState: CindyVoiceState, onToggleWelcomeVoice: (String) -> Unit,
                          onStopWelcomeVoice: () -> Unit, onAskCindy: () -> Unit,
                          cindyState: CindyUiState = CindyUiState.Idle,
                          avatarDrawableKeys: List<String> = emptyList()) {
    val category = state.categories.firstOrNull { it.title.contains("portug", ignoreCase = true) } ?: state.categories.firstOrNull()
    val section = state.sections.firstOrNull { it.categoryId == category?.id && it.cards.any { c -> c.enabled && c.slug != null } }
    val featured = section?.cards?.firstOrNull { it.enabled && it.slug != null }
    LazyColumn(Modifier.fillMaxSize().testTag("discovery-home"),
        contentPadding = PaddingValues(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { HomeHeader(state.childName, onConfig, state.avatar, onAvatar, year, avatarDrawableKeys) }
        item {
            DiscoveryWelcome(
                name = state.childName,
                voiceState = welcomeVoiceState,
                onToggleVoice = onToggleWelcomeVoice,
                onStopVoice = onStopWelcomeVoice
            )
        }
        item { DiscoveryScore(state.score, onScore) }
        item {
            CindyCompanionCard(
                onAsk = onAskCindy,
                modifier = Modifier.padding(horizontal = 20.dp),
                enabled = cindyState !is CindyUiState.Thinking,
                activity = when {
                    cindyState is CindyUiState.Thinking -> CindyActivity.THINKING
                    welcomeVoiceState is CindyVoiceState.Playing -> CindyActivity.SPEAKING
                    else -> CindyActivity.IDLE
                }
            )
        }
        item {
            Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                AdventureTitle("Vamos brincar", Modifier.weight(1f))
                Text("No seu ritmo", color = GameColors.Muted, fontFamily = Baloo2FontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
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
private fun DiscoveryWelcome(
    name: String,
    voiceState: CindyVoiceState,
    onToggleVoice: (String) -> Unit,
    onStopVoice: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                onStopVoice()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onStopVoice()
        }
    }

    val welcomeText = "Olá, $name! Vamos aprender? Escolha uma brincadeira e descubra algo novo no seu ritmo."
    val isLoading = voiceState is CindyVoiceState.Loading
    val isPlaying = voiceState is CindyVoiceState.Playing

    Surface(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), color = GameColors.Lilac, shape = RoundedCornerShape(LudikoRadius.CardLarge)) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(color = LudikoSurface, shape = RoundedCornerShape(LudikoRadius.Chip)) {
                    Text("VAMOS APRENDER!", Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        color = GameColors.PurpleDepth, fontFamily = Baloo2FontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
                }
                Text("Mais uma\ndescoberta!", color = GameColors.Ink, fontFamily = Baloo2FontFamily,
                    fontSize = 29.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold)
                Button(
                    onClick = { onToggleVoice(welcomeText) },
                    shape = RoundedCornerShape(LudikoRadius.Button),
                    colors = ButtonDefaults.buttonColors(containerColor = LudikoSurface, contentColor = GameColors.PurpleDepth),
                    contentPadding = PaddingValues(horizontal = 15.dp, vertical = 12.dp)
                ) {
                    when {
                        isLoading -> {
                            CircularProgressIndicator(
                                color = GameColors.PurpleDepth,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Voz...", fontFamily = Baloo2FontFamily, fontWeight = FontWeight.Bold)
                        }
                        isPlaying -> {
                            Icon(Icons.Rounded.Stop, "Parar boas-vindas", Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Parar", fontFamily = Baloo2FontFamily, fontWeight = FontWeight.Bold)
                        }
                        else -> {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Ouvir boas-vindas", Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ouvir", fontFamily = Baloo2FontFamily, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (voiceState is CindyVoiceState.Error) {
                    Text(voiceState.message, fontFamily = Baloo2FontFamily, fontSize = 12.sp, color = LudikoErrorDeep)
                }
            }
            Image(painterResource(R.drawable.aluno_icon), null, Modifier.width(94.dp).height(145.dp))
        }
    }
}

@Composable
private fun DiscoveryScore(score: Int, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
        color = LudikoGreenSoft, border = BorderStroke(LudikoBorders.Hairline, LudikoGreenBorder), shape = RoundedCornerShape(LudikoRadius.CardComfort)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(color = LudikoSurface, shape = RoundedCornerShape(LudikoRadius.Input)) {
                Icon(Icons.Rounded.AutoAwesome, null, Modifier.padding(10.dp).size(24.dp), tint = GameColors.GreenDepth)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("$score pontos acumulados", fontFamily = Baloo2FontFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = GameColors.Ink)
                Text("Cada descoberta conta", fontFamily = Baloo2FontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = GameColors.GreenDepth)
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = GameColors.GreenDepth, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun FeaturedDiscovery(category: CategoryItemUi, section: ActivitySectionUi, game: ActivityCardUi, play: () -> Unit) {
    Card(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), shape = RoundedCornerShape(LudikoRadius.CardLarge),
        border = BorderStroke(LudikoBorders.Hairline, LudikoTealBorder), elevation = CardDefaults.cardElevation(defaultElevation = LudikoElevation.Card),
        colors = CardDefaults.cardColors(containerColor = LudikoSurface)) {
        AdventureScene(category.title, game.emoji, Modifier.fillMaxWidth().height(125.dp))
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(section.title.uppercase(), color = GameColors.BlueDepth, fontFamily = Baloo2FontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = .9.sp)
            AdventureTitle(category.title)
            Text(categoryDescription(category.title), fontFamily = Baloo2FontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = GameColors.Muted)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.PlayCircle, null, tint = GameColors.BlueAccent, modifier = Modifier.size(24.dp))
                Text(game.title, color = GameColors.Ink, fontFamily = Baloo2FontFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.AutoAwesome, null, tint = GameColors.Purple, modifier = Modifier.size(18.dp))
            }
            GameClayButton("Brincar", play, showPlay = true)
        }
    }
}

@Composable
private fun CategoryShortcut(item: CategoryItemUi, modifier: Modifier, explore: () -> Unit) {
    Surface(onClick = explore, modifier = modifier, color = categoryTint(item.title), shape = RoundedCornerShape(LudikoRadius.CardComfort)) {
        Column(Modifier.padding(16.dp).heightIn(min = 78.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(item.icon, null, tint = categoryInk(item.title), modifier = Modifier.size(28.dp))
            Text(item.title, color = GameColors.Ink, fontFamily = Baloo2FontFamily, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun AdventureTitle(text: String, modifier: Modifier = Modifier, size: Int = 24) {
    Text(text, modifier, color = GameColors.Ink, fontFamily = Baloo2FontFamily,
        fontSize = size.sp, lineHeight = (size + 5).sp, fontWeight = FontWeight.Bold)
}

private fun categoryDescription(title: String) = when {
    title.contains("portug", true) -> "Uma brincadeira com sons e primeiras letras."
    title.contains("matem", true) -> "Números e pequenas descobertas para brincar."
    else -> "Um mundo de curiosidades para explorar."
}
private fun categoryTint(title: String) = when {
    title.contains("matem", true) -> LudikoTealSoft
    title.contains("portug", true) -> LudikoLilacSoft
    else -> LudikoGreenSoft
}
private fun categoryInk(title: String) = when {
    title.contains("matem", true) -> LudikoTealDeep
    title.contains("portug", true) -> LudikoLilacDeep
    else -> LudikoGreenDeep
}

internal fun extractHomeTipTopics(state: HomeUiState): List<String> {
    val categoryById = state.categories.associate { it.id to it.title.trim() }
    val gameTopics = state.sections.flatMap { section ->
        val categoryLabel = categoryById[section.categoryId]
            ?.takeIf { it.isNotEmpty() }
            ?: section.title.trim()
        section.cards
            .asSequence()
            .filter { it.enabled && !it.slug.isNullOrBlank() && it.title.isNotBlank() }
            .map { card ->
                val gameTitle = card.title.trim()
                if (categoryLabel.isNotEmpty()) "$categoryLabel: $gameTitle" else gameTitle
            }
            .toList()
    }
    val categoryTopics = state.categories
        .asSequence()
        .map { it.title.trim() }
        .filter { it.isNotEmpty() }
        .toList()
    return (gameTopics + categoryTopics).distinct()
}
