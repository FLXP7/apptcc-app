package com.example.apptcc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.apptcc.ui.game.*
import com.example.apptcc.ui.home.*
import com.example.apptcc.ui.parents.ParentAreaScreen
import com.example.apptcc.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GameApi.init(applicationContext)
        GameApi.warmupHealth()
        setContent { AppTccTheme { AppNavigation() } }
    }
}

@Composable
fun AppSafeFrame(content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) { content() }
    }
}

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    SideEffect { GameApi.init(context) }
    val nav = rememberNavController()
    var restoring by remember { mutableStateOf(GameApi.token == null && GameApi.hasRefreshToken()) }
    var startRoute by remember { mutableStateOf(if (GameApi.token != null) "escolher_area" else "welcome") }
    LaunchedEffect(Unit) {
        GameApi.warmupHealth()
        if (restoring) {
            if (GameApi.restoreSession()) startRoute = "escolher_area"
            restoring = false
        }
    }
    LaunchedEffect(nav) {
        GameApi.logoutEvents.collect {
            if (!restoring) nav.navigate("loginR") { popUpTo(0) { inclusive = true } }
        }
    }
    val logout = { GameApi.logout(); nav.navigate("welcome") { popUpTo(0) { inclusive = true } } }
    AppSafeFrame {
        if (restoring) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            NavHost(navController = nav, startDestination = startRoute) {
                composable("welcome") {
                    KidsScreen(onEntrarClick = { nav.navigate("loginR") }, onComecarClick = { nav.navigate("criarR") })
                }
                composable("loginR") {
                    LoginResponsavelScreen(onBack = { if (!nav.popBackStack()) nav.navigate("welcome") }, onNavigateToCreate = { nav.navigate("criarR") },
                        onNavigateToEsqueciSenha = { nav.navigate("esqueci_senha") }, onLoginClick = { nav.navigate("escolher_area") { popUpTo("welcome") } })
                }
                composable("esqueci_senha") {
                    EsqueciSenhaScreen(onBack = { nav.popBackStack() }, onNavigateToCreate = { nav.navigate("criarR") },
                        onSuccessDismiss = { nav.popBackStack("loginR", inclusive = false) })
                }
                composable("criarR") {
                    CriarResponsavelScreen(onBack = { nav.popBackStack() }, onNavigateToLogin = { nav.navigate("loginR") },
                        onStartClick = { nav.navigate("aluno_route") { popUpTo("welcome") } })
                }
                composable("escolher_area") {
                    AccountLayout("Como quer continuar?", "Escolha o espaço que deseja acessar.", onBack = { if (!nav.popBackStack()) logout() }) {
                        AccountAction("Escolher criança e jogar", onClick = { nav.navigate("aluno_route") })
                        AccountAction("Área do responsável", onClick = { nav.navigate("home_responsavel") })
                    }
                }
                composable("aluno_route") {
                    GameAccountScreen(onBack = { if (!nav.popBackStack()) nav.navigate("welcome") },
                        onCreateAccount = { nav.navigate("criarR") }, onReady = { child ->
                            GameApi.child = child
                            nav.navigate("home_aluno") { popUpTo(0) { inclusive = true } }
                        })
                }
                composable("home_aluno") {
                    val model: HomeViewModel = viewModel()
                    HomeRoute(model, onConfigClick = { nav.navigate("config_perfil") }, onGameClick = { nav.navigate("game/$it") })
                }
                composable("game/{slug}", arguments = listOf(navArgument("slug") { type = NavType.StringType })) { entry ->
                    val model: HomeViewModel = viewModel(viewModelStoreOwner = nav.getBackStackEntry("home_aluno"))
                    GameWebViewScreen(
                        gameSlug = entry.arguments?.getString("slug") ?: return@composable,
                        onBack = { nav.popBackStack() },
                        onGameFinished = { name, score -> model.setPlayerScore(name, score); nav.popBackStack() },
                        onNavigateToAvatarWithHighlight = { achievementId, previewItemId ->
                            model.openAvatarWithHighlight(achievementId, previewItemId)
                            nav.popBackStack("home_aluno", inclusive = false)
                        }
                    )
                }
                composable("config_perfil") {
                    ChildSettingsScreen(onBack = { nav.popBackStack() }, onChoose = { nav.navigate("aluno_route") },
                        onParent = { nav.navigate("home_responsavel") }, onLogout = logout)
                }
                composable("home_responsavel") {
                    ParentAreaScreen(onBack = { if (!nav.popBackStack()) nav.navigate("welcome") },
                        onChooseChild = { nav.navigate("aluno_route") }, onLogout = logout)
                }
            }
        }
    }
}
