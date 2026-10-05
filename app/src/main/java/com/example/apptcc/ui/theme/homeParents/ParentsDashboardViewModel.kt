package com.example.apptcc.ui.parents

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Modelos de dados para estruturar as estatísticas da criança
data class PerformanceTopicUi(val title: String, val progress: Float, val color: Color)
data class DailyUsageUi(val dayLetter: String, val minutes: Int, val color: Color)
data class MostAccessedUi(val gameTitle: String, val accessCount: Int, val emojiPlaceholder: String)

// Estado de dados da tela do painel dos pais
data class ParentsDashboardUiState(
    val parentName: String,
    val childName: String,
    val dailyCorrectAnswers: Int,
    val performanceTopics: List<PerformanceTopicUi>,
    val weeklyUsage: List<DailyUsageUi>,
    val mostAccessedGame: MostAccessedUi
)

// Gerencia os dados e o estado do painel dos pais
class ParentsDashboardViewModel : ViewModel() {

    // Estado interno com as informações reais simuladas
    private val _uiState = MutableStateFlow(
        ParentsDashboardUiState(
            parentName = "Ana",
            childName = "Clara",
            dailyCorrectAnswers = 20,

            // Dados de progresso por matéria
            performanceTopics = listOf(
                PerformanceTopicUi("Português", 0.70f, Color(0xFFCBE6B4)),
                PerformanceTopicUi("Matemática", 0.45f, Color(0xFFFBCFE8)),
                PerformanceTopicUi("Memória", 0.85f, Color(0xFFD8B4E2)),
                PerformanceTopicUi("Escrita", 0.60f, Color(0xFFBEE3F8))
            ),

            // Registro de minutos de uso em cada dia da semana
            weeklyUsage = listOf(
                DailyUsageUi("D", 45, Color(0xFFFF6B6B)),
                DailyUsageUi("S", 120, Color(0xFFFF9233)),
                DailyUsageUi("T", 60, Color(0xFFFFE066)),
                DailyUsageUi("Q", 180, Color(0xFFA8E6CF)),
                DailyUsageUi("Q", 210, Color(0xFF4D3DF5)),
                DailyUsageUi("S", 90, Color(0xFFA8DADC)),
                DailyUsageUi("S", 30, Color(0xFFD8B4E2))
            ),

            // Informações do jogo com maior frequência de cliques
            mostAccessedGame = MostAccessedUi(
                gameTitle = "Animais para Colorir",
                accessCount = 22,
                emojiPlaceholder = ""
            )
        )
    )

    // Estado público acessível pela interface de visualização
    val uiState: StateFlow<ParentsDashboardUiState> = _uiState.asStateFlow()
}