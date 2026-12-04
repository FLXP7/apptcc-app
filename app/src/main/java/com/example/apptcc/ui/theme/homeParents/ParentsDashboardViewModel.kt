package com.example.apptcc.ui.parents

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import com.example.apptcc.ui.theme.LudikoLilac
import com.example.apptcc.ui.theme.LudikoLilacHover
import com.example.apptcc.ui.theme.LudikoOrange
import com.example.apptcc.ui.theme.LudikoPeachSoft
import com.example.apptcc.ui.theme.LudikoRose
import com.example.apptcc.ui.theme.LudikoSage
import com.example.apptcc.ui.theme.LudikoTeal
import com.example.apptcc.ui.theme.LudikoTealHover
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PerformanceTopicUi(val title: String, val progress: Float, val color: Color)
data class DailyUsageUi(val dayLetter: String, val minutes: Int, val color: Color)
data class MostAccessedUi(val gameTitle: String, val accessCount: Int, val emojiPlaceholder: String)

data class ParentsDashboardUiState(
    val parentName: String,
    val childName: String,
    val dailyCorrectAnswers: Int,
    val performanceTopics: List<PerformanceTopicUi>,
    val weeklyUsage: List<DailyUsageUi>,
    val mostAccessedGame: MostAccessedUi
)

class ParentsDashboardViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(
        ParentsDashboardUiState(
            parentName = "Ana",
            childName = "Clara",
            dailyCorrectAnswers = 20,
            performanceTopics = listOf(
                PerformanceTopicUi("Português", 0.70f, LudikoLilac),
                PerformanceTopicUi("Matemática", 0.45f, LudikoTeal),
                PerformanceTopicUi("Memória", 0.85f, LudikoSage),
                PerformanceTopicUi("Escrita", 0.60f, LudikoRose)
            ),
            weeklyUsage = listOf(
                DailyUsageUi("D", 45, LudikoPeachSoft),
                DailyUsageUi("S", 120, LudikoTeal),
                DailyUsageUi("T", 60, LudikoSage),
                DailyUsageUi("Q", 180, LudikoLilac),
                DailyUsageUi("Q", 210, LudikoTealHover),
                DailyUsageUi("S", 90, LudikoOrange),
                DailyUsageUi("S", 30, LudikoLilacHover)
            ),
            mostAccessedGame = MostAccessedUi(
                gameTitle = "Animais para Colorir",
                accessCount = 22,
                emojiPlaceholder = ""
            )
        )
    )

    val uiState: StateFlow<ParentsDashboardUiState> = _uiState.asStateFlow()
}
