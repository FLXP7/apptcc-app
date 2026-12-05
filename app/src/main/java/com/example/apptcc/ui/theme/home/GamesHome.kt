package com.example.apptcc.ui.home

import com.example.apptcc.ui.game.SchoolYears
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.R
import com.example.apptcc.avatar.LudikoAvatarPortraitBadge
import com.example.apptcc.ui.game.ChildAvatar
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.GameClayButton
import com.example.apptcc.ui.theme.GameColors
import com.example.apptcc.ui.theme.LudikoBackground
import com.example.apptcc.ui.theme.LudikoBorders
import com.example.apptcc.ui.theme.LudikoDisabledSurface
import com.example.apptcc.ui.theme.LudikoElevation
import com.example.apptcc.ui.theme.LudikoGreenDeep
import com.example.apptcc.ui.theme.LudikoGreenSoft
import com.example.apptcc.ui.theme.LudikoHeroRainbow
import com.example.apptcc.ui.theme.LudikoLilacBorder
import com.example.apptcc.ui.theme.LudikoLilacSurface
import com.example.apptcc.ui.theme.LudikoRadius
import com.example.apptcc.ui.theme.LudikoSurface
import com.example.apptcc.ui.theme.LudikoTealSurface
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@Composable
fun GamesCatalogScreen(uiState: HomeUiState, onConfigClick: () -> Unit,
                       onGameClick: (String) -> Unit = {}, onAvatarClick: () -> Unit = {},
                       selectedCategory: String? = null, schoolYear: String = "",
                       avatarDrawableKeys: List<String> = emptyList(),
                       onCategoryChange: (String?) -> Unit = {}) {
    val categoryId = selectedCategory?.takeIf { id -> uiState.categories.any { it.id == id } }
    val sections = uiState.sections.filter { categoryId == null || it.categoryId == categoryId }
    var query by rememberSaveable(uiState.childId) { mutableStateOf("") }
    val filtered = sections.map { it.copy(cards = it.cards.filter { card ->
        query.isBlank() || card.title.contains(query.trim(), ignoreCase = true)
    }) }.filter { it.cards.isNotEmpty() }

    LazyColumn(Modifier.fillMaxSize().background(LudikoBackground).testTag("games-catalog"),
        state = rememberLazyListState(), contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item(key = "player") { HomeHeader(uiState.childName, onConfigClick, uiState.avatar, onAvatarClick, schoolYear, avatarDrawableKeys) }
        item(key = "welcome") { GamesWelcome(uiState) }
        item(key = "search") {
            OutlinedTextField(query, { query = it }, Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
                singleLine = true, shape = RoundedCornerShape(LudikoRadius.Card),
                placeholder = { Text("Encontrar uma brincadeira", fontFamily = Baloo2FontFamily) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = GameColors.Purple) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = LudikoSurface,
                    unfocusedContainerColor = LudikoSurface,
                    focusedBorderColor = GameColors.Purple,
                    unfocusedBorderColor = LudikoLilacBorder),
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                    Icon(Icons.Rounded.Close, "Limpar busca", tint = GameColors.PurpleDepth)
                } })
        }
        item(key = "categories") { GamesCategories(uiState.categories, categoryId, onCategoryChange) }
        if (filtered.isEmpty()) item(key = "empty") {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(Icons.Rounded.TravelExplore, null, Modifier.size(48.dp), tint = GameColors.Purple)
                AdventureTitle("Vamos explorar outro caminho?", size = 23)
                Text("Nenhuma brincadeira encontrada. Tente outro nome ou escolha um mundo.", color = GameColors.Muted, fontFamily = Baloo2FontFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                GameClayButton("Mostrar todos os jogos", { query = ""; onCategoryChange(null) })
            }
        }
        items(filtered, key = { "world:${it.id}" }) { section ->
            val category = uiState.categories.firstOrNull { it.id == section.categoryId }
            val number = uiState.sections.indexOfFirst { it.id == section.id } + 1
            GamesWorld(section, category, number, onGameClick)
        }
    }
}

@Composable
fun HomeHeader(name: String, onConfigClick: () -> Unit, avatar: ChildAvatar = ChildAvatar(),
               onAvatarClick: () -> Unit = {}, schoolYear: String = "",
               avatarDrawableKeys: List<String> = emptyList()) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(onClick = onAvatarClick, shape = RoundedCornerShape(LudikoRadius.Card), color = GameColors.Lilac,
            border = BorderStroke(LudikoBorders.Standard, LudikoLilacBorder),
            modifier = Modifier.size(58.dp)) {
            LudikoAvatarPortraitBadge(
                equippedDrawableKeysOrderedByZIndex = avatarDrawableKeys,
                shape = RoundedCornerShape(LudikoRadius.Card),
                contentDescription = "Avatar: ${avatar.characterOption.name}",
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(Modifier.weight(1f)) {
            val year = if (schoolYear.isBlank()) "" else SchoolYears.label(schoolYear).uppercase()
            Text(if (year.isBlank()) "SUA AVENTURA" else "$year · SUA AVENTURA", color = GameColors.PurpleDepth,
                fontFamily = Baloo2FontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = .5.sp)
            Text("Olá, $name!", color = GameColors.Ink, fontFamily = Baloo2FontFamily,
                fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold)
        }
        Surface(onClick = onConfigClick, modifier = Modifier.size(50.dp), shape = RoundedCornerShape(LudikoRadius.Button),
            color = LudikoTealSurface, shadowElevation = LudikoElevation.Subtle) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Lock, "Área dos pais e configurações", tint = GameColors.BlueDepth, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun GamesWelcome(state: HomeUiState) {
    val transition = rememberInfiniteTransition(label = "mascote")
    val floating by transition.animateFloat(-3f, 3f,
        infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "flutuação")
    val available = state.sections.sumOf { section -> section.cards.count { it.enabled && it.slug != null } }
    Box(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(LudikoRadius.Hero))
        .background(Brush.verticalGradient(listOf(GameColors.LilacSurface, GameColors.Lilac)))) {
        GamesWelcomeDecoration(Modifier.matchParentSize())
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("PRÓXIMA PARADA: DIVERSÃO", color = GameColors.PurpleDepth, fontFamily = Baloo2FontFamily, fontSize = 10.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = .6.sp)
                    Text(buildAnnotatedString {
                        "Ludiko!".forEachIndexed { index, letter -> withStyle(SpanStyle(color = LudikoHeroRainbow[index])) { append(letter) } }
                    }, fontFamily = Baloo2FontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 37.sp, lineHeight = 40.sp)
                    Text("Escolha seu mundo\ne embarque na aventura.", fontFamily = Baloo2FontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 20.sp, color = GameColors.Ink)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(painterResource(R.drawable.aluno_icon), null,
                        Modifier.width(74.dp).height(107.dp).offset(y = floating.dp))
                    Box(Modifier.width(48.dp).height(6.dp).clip(CircleShape).background(GameColors.PurpleDepth.copy(alpha = .14f)))
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdventureStat("${state.score} pontos", Icons.Rounded.AutoAwesome, LudikoGreenSoft, LudikoGreenDeep)
                AdventureStat(if (available == 1) "1 aventura" else "$available aventuras",
                    Icons.Rounded.SportsEsports, LudikoSurface.copy(alpha = .94f), GameColors.PurpleDepth)
            }
        }
    }
}

@Composable
private fun AdventureStat(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, ink: Color) {
    Row(Modifier.background(color, RoundedCornerShape(LudikoRadius.Compact)).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, null, Modifier.size(18.dp), tint = ink)
        Text(text, color = ink, fontFamily = Baloo2FontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GamesCategories(categories: List<CategoryItemUi>, selected: String?, select: (String?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AdventureTitle("Escolha um mundo", Modifier.weight(1f), 23)
            Icon(Icons.Rounded.Explore, null, Modifier.size(22.dp), tint = GameColors.Purple)
        }
        LazyRow(Modifier.selectableGroup(), contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(listOf(CategoryItemUi("Todos", Icons.Rounded.Apps, GameColors.Lilac, "")) + categories, key = { it.id }) { category ->
                val active = selected.orEmpty() == category.id
                val palette = gameWorldPalette(category.title)
                Box(Modifier.padding(bottom = LudikoElevation.ToyDepth).background(if (active) palette.depth else LudikoLilacBorder, RoundedCornerShape(LudikoRadius.Card))) {
                    Row(Modifier.clip(RoundedCornerShape(LudikoRadius.Card))
                        .background(if (active) palette.tint else LudikoSurface)
                        .border(LudikoBorders.Hairline, if (active) palette.depth else LudikoLilacBorder, RoundedCornerShape(LudikoRadius.Card))
                        .selectable(active, role = Role.Tab, onClick = { select(category.id.ifEmpty { null }) })
                        .heightIn(min = 54.dp).padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(category.icon, null, tint = palette.ink, modifier = Modifier.size(24.dp))
                        Text(category.title, color = GameColors.Ink, fontFamily = Baloo2FontFamily, fontSize = 15.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                        if (active) Icon(Icons.Rounded.CheckCircle, null, tint = palette.ink, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun GamesWorld(section: ActivitySectionUi, category: CategoryItemUi?, number: Int, onGameClick: (String) -> Unit) {
    val palette = gameWorldPalette(category?.title ?: section.title)
    val pager = rememberPagerState(pageCount = { section.cards.size })
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth().testTag("world:${section.id}"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(46.dp).background(palette.tint, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                Icon(category?.icon ?: Icons.Rounded.Explore, null, Modifier.size(24.dp), tint = palette.ink)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("MUNDO ${number.toString().padStart(2, '0')}", color = palette.ink, fontFamily = Baloo2FontFamily, fontSize = 10.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                AdventureTitle(section.title, size = 22)
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val pageWidth = maxWidth - 52.dp
            GameWorldIsland(palette, Modifier.matchParentSize())
            Column {
                HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().testTag("carousel:${section.id}"),
                    pageSize = PageSize.Fixed(pageWidth), contentPadding = PaddingValues(start = 20.dp, end = 32.dp),
                    pageSpacing = 14.dp, verticalAlignment = Alignment.Top) { page ->
                    val offset = ((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(-1f, 1f)
                    Box(Modifier.padding(top = 6.dp, bottom = 12.dp).graphicsLayer {
                        rotationZ = offset * -2.5f
                        translationY = offset.absoluteValue * 5.dp.toPx()
                        val scale = 1f - offset.absoluteValue * .035f
                        scaleX = scale; scaleY = scale
                    }) {
                        GamesAdventureCard(section.cards[page], page + 1, palette, onGameClick)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                        enabled = pager.currentPage > 0 && !pager.isScrollInProgress,
                        modifier = Modifier.background(LudikoSurface.copy(alpha = .85f), CircleShape)) {
                        Icon(Icons.Rounded.ChevronLeft, "Aventura anterior em ${section.title}", tint = palette.ink)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Aventura ${pager.currentPage + 1} de ${section.cards.size}", color = palette.ink,
                            fontFamily = Baloo2FontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("position:${section.id}"))
                        if (section.cards.size in 2..7) Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            repeat(section.cards.size) { index ->
                                Box(Modifier.size(width = if (index == pager.currentPage) 18.dp else 6.dp, height = 6.dp)
                                    .background(if (index == pager.currentPage) palette.ink else palette.depth.copy(alpha = .45f), CircleShape))
                            }
                        }
                    }
                    IconButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                        enabled = pager.currentPage < section.cards.lastIndex && !pager.isScrollInProgress,
                        modifier = Modifier.background(LudikoSurface.copy(alpha = .85f), CircleShape)) {
                        Icon(Icons.Rounded.ChevronRight, "Próxima aventura em ${section.title}", tint = palette.ink)
                    }
                }
                Text(if (section.cards.size > 1) "Deslize os cartões para explorar" else "Uma nova descoberta espera por você",
                    Modifier.align(Alignment.CenterHorizontally).padding(horizontal = 20.dp, vertical = 12.dp),
                    color = palette.ink, fontFamily = Baloo2FontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun GamesAdventureCard(card: ActivityCardUi, number: Int, palette: GameWorldPalette, onGameClick: (String) -> Unit) {
    val available = card.enabled && card.slug != null
    val play = { if (available) onGameClick(requireNotNull(card.slug)); Unit }
    Card(onClick = play, enabled = available, modifier = Modifier.fillMaxWidth().testTag("adventure:${card.slug ?: card.title}"),
        shape = RoundedCornerShape(LudikoRadius.CardLarge), border = BorderStroke(LudikoBorders.Hairline, palette.tint),
        colors = CardDefaults.cardColors(containerColor = LudikoSurface, contentColor = GameColors.Ink,
            disabledContainerColor = LudikoDisabledSurface, disabledContentColor = GameColors.Muted),
        elevation = CardDefaults.cardElevation(defaultElevation = LudikoElevation.Raised)) {
        Box {
            GameAdventureArtwork(card, palette, Modifier.fillMaxWidth().height(150.dp))
            Surface(Modifier.padding(12.dp), shape = RoundedCornerShape(LudikoRadius.Chip), color = LudikoSurface.copy(alpha = .94f)) {
                Text("AVENTURA ${number.toString().padStart(2, '0')}", Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    color = palette.ink, fontFamily = Baloo2FontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = .6.sp)
            }
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AdventureTitle(card.title, size = 24)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(if (available) Icons.Rounded.AutoAwesome else Icons.Rounded.Lock, null, Modifier.size(18.dp), tint = palette.ink)
                Text(if (available) gameAdventureCaption(card.title) else "Em breve", color = GameColors.Muted,
                    fontFamily = Baloo2FontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                    modifier = Modifier.weight(1f))
            }
            GameClayButton(if (available) "Brincar" else "Em breve", play,
                Modifier.testTag("play:${card.slug ?: card.title}"),
                enabled = available, showPlay = available)
        }
    }
}


