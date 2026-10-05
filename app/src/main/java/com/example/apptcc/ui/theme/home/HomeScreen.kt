package com.example.apptcc.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.apptcc.ui.game.GameAccountScreen
import com.example.apptcc.ui.game.GameApi
import kotlinx.coroutines.CancellationException

// PONTOS DE ENTRADA (ESTRUTURA DE ROTAS)
@Composable
fun HomeRoute(
    homeViewModel: HomeViewModel = viewModel(),
    onConfigClick: () -> Unit = {},
    onGameClick: (slug: String) -> Unit = {}
) {
    val state by homeViewModel.uiState.collectAsState()
    var child by remember { mutableStateOf(GameApi.child) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var editAvatar by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    LaunchedEffect(child?.id, retry) {
        child?.let {
            loading = true; error = null
            try { homeViewModel.load(context, it); child = GameApi.child }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.message ?: "Não foi possível carregar os jogos." }
            finally { loading = false }
        }
    }
    if (child == null) {
        GameAccountScreen(onReady = { GameApi.child = it; child = it }, onBack = onConfigClick)
    } else Column(Modifier.fillMaxSize()) {
        if (loading || error != null || state.sections.isEmpty()) HomeHeader(child!!.name, onConfigClick, child!!.avatar,
            onAvatarClick = { editAvatar = true }, schoolYear = child!!.schoolYear)
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        else if (error != null) Column(Modifier.padding(24.dp)) {
            Text(error!!)
            Button(onClick = { retry++ }) { Text("Tentar novamente") }
        } else if (state.sections.isEmpty()) Text("Ainda não há jogos disponíveis para esta série.", Modifier.padding(24.dp))
        else HomeScreen(uiState = state, onConfigClick = onConfigClick, onGameClick = onGameClick,
            onAvatarClick = { editAvatar = true }, schoolYear = child!!.schoolYear)
    }
    if (editAvatar && child != null) {
        val active = child!!
        AvatarEditor(active.id, active.avatar, onDismiss = { editAvatar = false },
            save = { GameApi.saveAvatar(active.id, it) }, onSaved = { saved ->
                child = child?.copy(avatar = saved)
                homeViewModel.setAvatar(saved)
                editAvatar = false
            })
    }
}


