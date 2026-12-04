package com.example.apptcc.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.apptcc.ai.CindyFeedbackDialog
import com.example.apptcc.ai.EducationalFeedbackViewModel
import com.example.apptcc.avatar.AvatarCustomizationRoute
import com.example.apptcc.avatar.AvatarViewModel
import com.example.apptcc.avatar.resolveAvatarDrawableKeys
import com.example.apptcc.ui.game.DefaultAuthRepository
import com.example.apptcc.ui.game.GameAccountScreen
import com.example.apptcc.ui.game.GameApi

@Composable
fun HomeRoute(
    homeViewModel: HomeViewModel = viewModel(),
    onConfigClick: () -> Unit = {},
    onGameClick: (slug: String) -> Unit = {}
) {
    val state by homeViewModel.uiState.collectAsStateWithLifecycle()
    val avatarViewModel: AvatarViewModel = viewModel()
    val avatarState by avatarViewModel.uiState.collectAsStateWithLifecycle()
    val cindyViewModel: EducationalFeedbackViewModel = viewModel()
    val cindyState by cindyViewModel.uiState.collectAsStateWithLifecycle()
    val cindyAnimationState by cindyViewModel.animationState.collectAsStateWithLifecycle()
    val cindyAgentState by cindyViewModel.agentState.collectAsStateWithLifecycle()
    val cindyVoiceState by cindyViewModel.voiceState.collectAsStateWithLifecycle()
    val cindyIsAudioPlaying by cindyViewModel.isAudioPlaying.collectAsStateWithLifecycle()
    val cindyIsAudioLoading by cindyViewModel.isAudioLoading.collectAsStateWithLifecycle()
    val cindyVoiceEnabled by cindyViewModel.voiceEnabled.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val homeTipTopics = remember(state.categories, state.sections) {
        extractHomeTipTopics(state)
    }
    remember(cindyViewModel, context) {
        cindyViewModel.bindCacheContext(context)
        true
    }
    LaunchedEffect(Unit) {
        homeViewModel.syncActiveChild(context)
    }
    val active = state.activeChild
    LaunchedEffect(active?.id, GameApi.token) {
        val current = active ?: return@LaunchedEffect
        avatarViewModel.loadAvatarState(
            childId = current.id,
            bearerToken = GameApi.token,
            context = context,
            fallbackEquipped = current.equippedAvatarItems
        )
    }
    val avatarDrawableKeys = remember(
        avatarState.equippedItemsByCategory,
        avatarState.shopCatalog,
        active?.equippedAvatarItems
    ) {
        val equipped = avatarState.equippedItemsByCategory.ifEmpty {
            active?.equippedAvatarItems.orEmpty()
        }
        resolveAvatarDrawableKeys(equipped, avatarState.shopCatalog)
    }
    if (active == null) {
        GameAccountScreen(
            onReady = {
                DefaultAuthRepository.selectChild(it)
                homeViewModel.onChildSelected(context, it)
            },
            onBack = onConfigClick
        )
    } else if (state.editingAvatar) {
        AvatarCustomizationRoute(
            viewModel = avatarViewModel,
            childId = active.id,
            bearerToken = GameApi.token,
            highlightAchievementId = state.pendingHighlightAchievementId,
            previewItemId = state.pendingPreviewItemId,
            onHighlightConsumed = homeViewModel::clearAvatarHighlight,
            onBack = { homeViewModel.setEditingAvatar(false) }
        )
    } else {
        Column(Modifier.fillMaxSize()) {
            if (state.loading || state.error != null || state.sections.isEmpty()) {
                HomeHeader(
                    state.childName.ifBlank { active.name },
                    onConfigClick,
                    state.avatar,
                    onAvatarClick = { homeViewModel.setEditingAvatar(true) },
                    schoolYear = state.schoolYear.ifBlank { active.schoolYear },
                    avatarDrawableKeys = avatarDrawableKeys
                )
            }
            when {
                state.loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                state.error != null -> Column(Modifier.padding(24.dp)) {
                    Text(state.error.orEmpty())
                    Button(onClick = { homeViewModel.refreshCatalog(context, active) }) {
                        Text("Tentar novamente")
                    }
                }
                state.sections.isEmpty() -> Text("Ainda não há jogos disponíveis para esta série.", Modifier.padding(24.dp))
                else -> HomeScreen(
                    uiState = state,
                    onConfigClick = {
                        cindyViewModel.stopVoice()
                        onConfigClick()
                    },
                    onGameClick = { slug ->
                        cindyViewModel.stopVoice()
                        onGameClick(slug)
                    },
                    onAvatarClick = {
                        cindyViewModel.stopVoice()
                        homeViewModel.setEditingAvatar(true)
                    },
                    schoolYear = state.schoolYear.ifBlank { active.schoolYear },
                    welcomeVoiceState = cindyVoiceState,
                    onToggleWelcomeVoice = { text ->
                        cindyViewModel.toggleWelcomeVoice(context, text)
                    },
                    onStopWelcomeVoice = cindyViewModel::stopVoice,
                    onAskCindy = {
                        val activeChildId = active.id.trim().ifEmpty {
                            GameApi.child?.id?.trim().orEmpty()
                        }
                        if (activeChildId.isNotEmpty()) {
                            cindyViewModel.requestTip(
                                token = GameApi.token.orEmpty(),
                                childId = activeChildId,
                                childName = state.childName.ifBlank { active.name },
                                schoolYear = state.schoolYear.ifBlank { active.schoolYear },
                                points = state.score,
                                availableTopics = homeTipTopics
                            )
                        }
                    },
                    cindyState = cindyState,
                    avatarDrawableKeys = avatarDrawableKeys
                )
            }
        }
        CindyFeedbackDialog(
            uiState = cindyState,
            onRetry = cindyViewModel::retry,
            onDismiss = cindyViewModel::dismiss,
            animationState = cindyAnimationState,
            agentState = cindyAgentState,
            voiceState = cindyVoiceState,
            isBase64Playing = cindyIsAudioPlaying,
            voiceEnabled = cindyVoiceEnabled,
            onAutoPlayVoice = { interactionId, text ->
                cindyViewModel.ensureAutoVoicePlayed(context, interactionId, text)
            },
            onReplayVoice = {
                cindyViewModel.replayAudio(context)
            },
            onToggleVoiceEnabled = { currentText ->
                cindyViewModel.toggleVoiceEnabled(context, currentText)
            },
            onPlayOrStopVoice = { text ->
                cindyViewModel.togglePlayOrStopVoice(context, text)
            },
            onStopVoice = cindyViewModel::stopVoice,
            isAudioLoading = cindyIsAudioLoading
        )
    }
}
