package com.example.apptcc.ui.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.apptcc.ui.game.ChildAvatar
import com.example.apptcc.ui.game.GameChild

data class HomeUiState(
    val childName: String,
    val score: Int,
    val categories: List<CategoryItemUi>,
    val sections: List<ActivitySectionUi>,
    val avatar: ChildAvatar = ChildAvatar(),
    val childId: String = "",
    val schoolYear: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val editingAvatar: Boolean = false,
    val pendingHighlightAchievementId: String? = null,
    val pendingPreviewItemId: String? = null,
    val activeChild: GameChild? = null
)

data class CategoryItemUi(
    val title: String,
    val icon: ImageVector,
    val backgroundColor: Color,
    val id: String = title
)

data class ActivitySectionUi(
    val title: String,
    val waveColor: Color,
    val cards: List<ActivityCardUi>,
    val categoryId: String = "",
    val id: String = title
)

data class ActivityCardUi(
    val title: String,
    val subtitle: String,
    val emoji: String,
    val cardColor: Color,
    val slug: String? = null,
    val enabled: Boolean = true
)
