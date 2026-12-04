package com.example.apptcc.ui.home

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.apptcc.ui.game.ChildAvatar
import com.example.apptcc.ui.game.DefaultHomeCatalogRepository
import com.example.apptcc.ui.game.GameChild
import com.example.apptcc.ui.game.HomeCatalogRepository
import com.example.apptcc.ui.theme.LudikoGreenSoft
import com.example.apptcc.ui.theme.LudikoLilac
import com.example.apptcc.ui.theme.LudikoSage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

class HomeViewModel(
    private val repository: HomeCatalogRepository = DefaultHomeCatalogRepository
) : ViewModel() {
    private val state = MutableStateFlow(HomeUiState("", 0, emptyList(), emptyList(), activeChild = repository.activeChild))
    val uiState = state.asStateFlow()

    fun setAvatar(avatar: ChildAvatar) {
        state.update {
            it.copy(
                avatar = avatar,
                activeChild = it.activeChild?.copy(avatar = avatar),
                editingAvatar = false
            )
        }
    }

    fun setPlayerScore(name: String, total: Int) {
        state.update {
            it.copy(
                childName = name,
                score = total,
                activeChild = it.activeChild?.copy(name = name, score = total)
            )
        }
    }

    fun setEditingAvatar(editing: Boolean) {
        state.update {
            it.copy(
                editingAvatar = editing,
                pendingHighlightAchievementId = if (editing) it.pendingHighlightAchievementId else null,
                pendingPreviewItemId = if (editing) it.pendingPreviewItemId else null
            )
        }
    }

    fun openAvatarWithHighlight(achievementId: String?, previewItemId: String?) {
        state.update {
            it.copy(
                editingAvatar = true,
                pendingHighlightAchievementId = achievementId,
                pendingPreviewItemId = previewItemId
            )
        }
    }

    fun clearAvatarHighlight() {
        state.update {
            it.copy(
                pendingHighlightAchievementId = null,
                pendingPreviewItemId = null
            )
        }
    }

    fun onChildSelected(context: Context, selected: GameChild) {
        state.update { it.copy(activeChild = selected) }
        refreshCatalog(context, selected)
    }

    fun syncActiveChild(context: Context) {
        val current = repository.activeChild
        if (current == null) {
            state.update { it.copy(activeChild = null) }
            return
        }
        if (state.value.childId != current.id || (state.value.sections.isEmpty() && !state.value.loading && state.value.error == null)) {
            refreshCatalog(context, current)
        } else {
            state.update { it.copy(activeChild = current, schoolYear = current.schoolYear) }
        }
    }

    fun refreshCatalog(context: Context, target: GameChild? = state.value.activeChild ?: repository.activeChild) {
        val child = target ?: return
        if (state.value.loading) return
        viewModelScope.launch {
            state.update {
                it.copy(
                    childName = child.name,
                    score = child.score,
                    avatar = child.avatar,
                    childId = child.id,
                    schoolYear = child.schoolYear,
                    activeChild = child,
                    loading = true,
                    error = null
                )
            }
            try {
                load(context.applicationContext, child)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update { it.copy(loading = false, error = e.message ?: "Não foi possível carregar os jogos.") }
            }
        }
    }

    suspend fun saveChildAvatar(childId: String, avatar: ChildAvatar): ChildAvatar =
        repository.saveAvatar(childId, avatar)

    suspend fun load(context: Context, child: GameChild) {
        state.update {
            it.copy(
                childName = child.name,
                score = child.score,
                categories = emptyList(),
                sections = emptyList(),
                avatar = child.avatar,
                childId = child.id,
                schoolYear = child.schoolYear,
                activeChild = child,
                loading = true,
                error = null
            )
        }
        val data = repository.loadCatalog(context, child)
        val mapped = mapHomeCatalog(data, repository.availableGameSlugs)
        val updatedChild = repository.activeChild ?: child
        state.value = mapped.copy(
            schoolYear = updatedChild.schoolYear,
            activeChild = updatedChild,
            loading = false,
            error = null,
            editingAvatar = state.value.editingAvatar
        )
    }
}

fun mapHomeCatalog(data: JSONObject, available: Set<String>): HomeUiState {
    fun color(value: String, fallback: Color) = runCatching { Color(android.graphics.Color.parseColor(value)) }.getOrDefault(fallback)
    val sections = data.getJSONArray("secoes")
    val mapped = (0 until sections.length()).map { index ->
        val section = sections.getJSONObject(index)
        val activities = section.getJSONArray("atividades")
        val cards = (0 until activities.length()).map { activities.getJSONObject(it) }
            .filter { it.getString("slug") in available }
            .map {
                ActivityCardUi(
                    it.getString("titulo"),
                    "Vamos aprender!",
                    it.optString("emoji", "🎮"),
                    LudikoGreenSoft,
                    it.getString("slug")
                )
            }
        ActivitySectionUi(
            section.getString("titulo"),
            color(section.optString("cor_onda"), LudikoSage),
            cards,
            section.getString("categoria_id"),
            section.getString("_id")
        )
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
            CategoryItemUi(it.getString("titulo"), icon, color(it.optString("cor_fundo"), LudikoLilac), it.getString("_id"))
        }
    val child = data.getJSONObject("crianca")
    return HomeUiState(
        child.getString("nome"),
        child.getInt("pontos"),
        menu,
        mapped,
        ChildAvatar.fromJson(child.optJSONObject("avatar")),
        child.getString("id"),
        child.optString("ano_escolar")
    )
}
