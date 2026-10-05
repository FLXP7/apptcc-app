package com.example.apptcc.ui.home

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.lifecycle.ViewModel
import com.example.apptcc.ui.game.GameApi
import com.example.apptcc.ui.game.GameChild
import com.example.apptcc.ui.game.ChildAvatar
import org.json.JSONObject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class HomeViewModel : ViewModel() {
    private val state = MutableStateFlow(HomeUiState("", 0, emptyList(), emptyList()))
    val uiState = state.asStateFlow()
    fun setAvatar(avatar: ChildAvatar) { state.value = state.value.copy(avatar = avatar) }
    fun setPlayerScore(name: String, total: Int) { state.value = state.value.copy(childName = name, score = total) }
    suspend fun load(context: Context, child: GameChild) {
        state.value = HomeUiState(child.name, child.score, emptyList(), emptyList())
        val data = GameApi.catalog(context, child)
        state.value = mapHomeCatalog(data, GameApi.availableGames.keys)
    }
}

// Usa somente jogos autorizados pela API que também existem no APK.
fun mapHomeCatalog(data: JSONObject, available: Set<String>): HomeUiState {
        fun color(value: String, fallback: Color) = runCatching { Color(android.graphics.Color.parseColor(value)) }.getOrDefault(fallback)
        val sections = data.getJSONArray("secoes")
        val mapped = (0 until sections.length()).map { index ->
            val section = sections.getJSONObject(index)
            val activities = section.getJSONArray("atividades")
            val cards = (0 until activities.length()).map { activities.getJSONObject(it) }
                .filter { it.getString("slug") in available }
                .map { ActivityCardUi(it.getString("titulo"), "Vamos aprender!", it.optString("emoji", "🎮"),
                    Color(0xFFF0FAE8), it.getString("slug")) }
            ActivitySectionUi(section.getString("titulo"), color(section.optString("cor_onda"), Color(0xFFCBE6B4)), cards,
                section.getString("categoria_id"), section.getString("_id"))
        }.filter { it.cards.isNotEmpty() }
        val categories = data.getJSONArray("categorias")
        val used = mapped.map { it.categoryId }.toSet()
        val menu = (0 until categories.length()).map { categories.getJSONObject(it) }
            .filter { it.getString("_id") in used }.map {
                val icon = when (it.optString("slug")) {
                    "portugues" -> Icons.Rounded.MenuBook
                    "matematica" -> Icons.Rounded.Calculate
                    "contos" -> Icons.Rounded.AutoStories
                    else -> Icons.Rounded.Public
                }
                CategoryItemUi(it.getString("titulo"), icon, color(it.optString("cor_fundo"), Color(0xFFCEB1DE)), it.getString("_id"))
            }
        val child = data.getJSONObject("crianca")
        return HomeUiState(child.getString("nome"), child.getInt("pontos"), menu, mapped,
            ChildAvatar.fromJson(child.optJSONObject("avatar")), child.getString("id"))
}
