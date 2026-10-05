package com.example.apptcc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
    val nav = rememberNavController()
    val logout = { GameApi.logout(); nav.navigate("welcome") { popUpTo(0) { inclusive = true } } }
    AppSafeFrame {
        NavHost(navController = nav, startDestination = "welcome") {
            composable("welcome") {
                KidsScreen(onEntrarClick = { nav.navigate("loginR") }, onComecarClick = { nav.navigate("criarR") })
            }
            composable("loginR") {
                LoginResponsavelScreen(onBack = { nav.popBackStack() }, onNavigateToCreate = { nav.navigate("criarR") },
                    onNavigateToEsqueciSenha = {}, onLoginClick = { nav.navigate("escolher_area") { popUpTo("welcome") } })
            }
            composable("criarR") {
                CriarResponsavelScreen(onBack = { nav.popBackStack() }, onNavigateToLogin = { nav.navigate("loginR") },
                    onStartClick = { nav.navigate("aluno_route") { popUpTo("welcome") } })
            }
            composable("escolher_area") {
                AccountLayout("Como quer continuar?", "Escolha o espaço que deseja acessar.", onBack = { nav.popBackStack() }) {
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
                GameWebViewScreen(entry.arguments?.getString("slug") ?: return@composable,
                    onBack = { nav.popBackStack() }, onGameFinished = { name, score -> model.setPlayerScore(name, score); nav.popBackStack() })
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
