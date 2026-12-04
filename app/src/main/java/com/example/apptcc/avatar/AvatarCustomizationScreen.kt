package com.example.apptcc.avatar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.apptcc.ai.CindyActivity
import com.example.apptcc.ai.CindyAudioPlayer
import com.example.apptcc.ui.game.GameApi
import kotlinx.coroutines.delay

private val WardrobeTrayShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

@Immutable
private data class StageLayerBundle(
    val orderedDrawableKeys: List<String>,
    val signature: String
)

@Composable
fun AvatarCustomizationRoute(
    viewModel: AvatarViewModel = viewModel(),
    childId: String? = null,
    bearerToken: String? = null,
    highlightAchievementId: String? = null,
    previewItemId: String? = null,
    onHighlightConsumed: () -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val resolvedChildId = childId?.trim()?.takeIf { it.isNotEmpty() }
        ?: GameApi.child?.id?.trim().orEmpty()
    val resolvedToken = bearerToken?.trim()?.takeIf { it.isNotEmpty() }
        ?: GameApi.token?.trim().orEmpty()

    LaunchedEffect(resolvedChildId, resolvedToken) {
        if (resolvedChildId.isNotEmpty()) {
            viewModel.loadAvatarState(
                childId = resolvedChildId,
                bearerToken = resolvedToken,
                context = context
            )
        } else {
            viewModel.initializeFromAssets(context)
        }
    }

    LaunchedEffect(highlightAchievementId, previewItemId, resolvedChildId) {
        if (!highlightAchievementId.isNullOrBlank() || !previewItemId.isNullOrBlank()) {
            val snapshot = GameRewardManager.shared.snapshotForStudent(resolvedChildId)
            viewModel.applyNavigationHighlight(
                achievementId = highlightAchievementId,
                previewItemId = previewItemId,
                localSnapshot = snapshot
            )
            onHighlightConsumed()
        }
    }

    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AvatarCustomizationScreen(
        uiState = uiState,
        onSelectCategory = viewModel::selectCategory,
        onToggleTryOnOrEquip = viewModel::toggleTryOnOrEquip,
        onClearPreview = viewModel::clearPreview,
        onBuyPreviewItem = viewModel::buyCurrentPreviewItem,
        onClaimAchievementReward = viewModel::claimAchievementReward,
        onConsumePurchaseAnimation = viewModel::consumePurchaseAnimationEvent,
        onDismissCindyBanner = viewModel::dismissCindyBanner,
        onDismissFeedback = viewModel::dismissFeedbackMessage,
        bearerToken = resolvedToken,
        onBack = onBack
    )
}

@Composable
fun AvatarCustomizationScreen(
    uiState: AvatarUiState,
    onSelectCategory: (AvatarCategory) -> Unit,
    onToggleTryOnOrEquip: (AvatarShopItem) -> Unit,
    onClearPreview: () -> Unit,
    onBuyPreviewItem: (AvatarShopItem) -> Unit,
    onClaimAchievementReward: (String) -> Unit,
    onConsumePurchaseAnimation: () -> Unit,
    modifier: Modifier = Modifier,
    onDismissCindyBanner: () -> Unit = {},
    onDismissFeedback: () -> Unit = {},
    bearerToken: String? = GameApi.token,
    customCindyAudioPlayer: CindyAudioPlayer? = null,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val audioScope = rememberCoroutineScope()
    val audioPlayer = remember(customCindyAudioPlayer) {
        customCindyAudioPlayer ?: CindyAudioPlayer(scope = audioScope)
    }
    var cindyActivity by remember { mutableStateOf(CindyActivity.IDLE) }
    val currentState by rememberUpdatedState(uiState)
    var showAchievementsSheet by rememberSaveable { mutableStateOf(false) }
    var isComparingOriginal by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isInFittingRoomMode) {
        if (!uiState.isInFittingRoomMode) {
            isComparingOriginal = false
        }
    }

    DisposableEffect(lifecycleOwner, audioPlayer) {
        audioPlayer.bindContext(context)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                audioPlayer.stop()
                cindyActivity = CindyActivity.IDLE
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioPlayer.release()
            cindyActivity = CindyActivity.IDLE
        }
    }

    LaunchedEffect(uiState.suggestOpenAchievementsPanel) {
        if (uiState.suggestOpenAchievementsPanel) {
            showAchievementsSheet = true
        }
    }

    val playPraiseAudio: (CindyAvatarBannerEvent) -> Unit = { event ->
        val resolvedHash = event.resolveBestLocalOrPrimaryHash(context.cacheDir)
        audioPlayer.playCindyAudio(
            context = context,
            audioHash = resolvedHash,
            audioBase64 = null,
            fromAudioCache = true,
            bearerToken = bearerToken,
            onPlaybackStarted = { cindyActivity = CindyActivity.SPEAKING },
            onPlaybackCompleted = { cindyActivity = CindyActivity.IDLE }
        )
    }

    LaunchedEffect(uiState.cindyBannerEvent?.eventId) {
        val banner = uiState.cindyBannerEvent
        if (banner == null) {
            cindyActivity = CindyActivity.IDLE
        } else {
            playPraiseAudio(banner)
        }
    }

    LaunchedEffect(uiState.cindyBannerEvent?.eventId, showAchievementsSheet, cindyActivity) {
        val banner = uiState.cindyBannerEvent
        if (banner != null && !showAchievementsSheet && cindyActivity == CindyActivity.IDLE) {
            delay(5500)
            onDismissCindyBanner()
        }
    }

    val unclaimedCount by remember {
        derivedStateOf {
            currentState.achievements.count { it.isCompleted && !it.isClaimed }
        }
    }
    val hasUnclaimedAchievements by remember {
        derivedStateOf { unclaimedCount > 0 }
    }
    val achievementsById by remember {
        derivedStateOf {
            currentState.achievements.associateBy { it.id }
        }
    }
    val satisfiedAchievementIds by remember {
        derivedStateOf {
            currentState.achievements
                .asSequence()
                .filter { it.isRequirementSatisfied }
                .map { it.id }
                .toSet()
        }
    }
    val previewCategories by remember {
        derivedStateOf {
            currentState.previewItemsByCategory.keys.toSet()
        }
    }
    val categoryItems by remember {
        derivedStateOf {
            currentState.shopCatalog.filter { it.category == currentState.selectedCategory }
        }
    }
    val catalogById by remember {
        derivedStateOf {
            currentState.shopCatalog.associateBy { it.id }
        }
    }
    val stageBundle by remember {
        derivedStateOf {
            val effectiveIds = currentState.equippedItemsByCategory + currentState.previewItemsByCategory
            val resolved = effectiveIds.values
                .mapNotNull { catalogById[it] }
                .sortedBy { it.zIndexLayer }
            StageLayerBundle(
                orderedDrawableKeys = resolved
                    .map { it.drawableResOrUrl }
                    .filter { it.isNotBlank() },
                signature = resolved.joinToString("|") { "${it.category.name}:${it.id}" }
            )
        }
    }
    val originalStageBundle by remember {
        derivedStateOf {
            val resolved = currentState.equippedItemsByCategory.values
                .mapNotNull { catalogById[it] }
                .sortedBy { it.zIndexLayer }
            StageLayerBundle(
                orderedDrawableKeys = resolved
                    .map { it.drawableResOrUrl }
                    .filter { it.isNotBlank() },
                signature = resolved.joinToString("|") { "${it.category.name}:${it.id}" }
            )
        }
    }
    val previewPurchaseState by remember {
        derivedStateOf {
            if (currentState.previewItemsByCategory.isEmpty()) {
                null
            } else {
                val targetPreviewId = currentState.previewItemsByCategory[currentState.selectedCategory]
                    ?: currentState.previewItemsByCategory.values.lastOrNull()
                val previewItem = targetPreviewId?.let { catalogById[it] }
                if (previewItem == null) {
                    null
                } else {
                    val requiredId = previewItem.requiredAchievementId
                    val requirementSatisfied = requiredId.isNullOrBlank() ||
                        requiredId in satisfiedAchievementIds
                    val missingPoints = (previewItem.priceInPoints - currentState.achievementPointsBalance)
                        .coerceAtLeast(0)
                    PreviewPurchaseActionState(
                        previewItem = previewItem,
                        isRequirementSatisfied = requirementSatisfied,
                        canAfford = missingPoints == 0,
                        missingPoints = missingPoints
                    )
                }
            }
        }
    }
    val focusedItem by remember {
        derivedStateOf {
            previewPurchaseState?.previewItem
                ?: currentState.equippedItemsByCategory[currentState.selectedCategory]
                    ?.let { catalogById[it] }
        }
    }

    val activeStageBundle = if (isComparingOriginal && uiState.isInFittingRoomMode) {
        originalStageBundle
    } else {
        stageBundle
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AvatarDesignTokens.PaperCream)
            .testTag("avatar-customization-screen")
    ) {
        AvatarTopBar(
            pointsBalance = uiState.achievementPointsBalance,
            hasUnclaimedAchievements = hasUnclaimedAchievements,
            unclaimedCount = unclaimedCount,
            onOpenAchievements = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showAchievementsSheet = true
            },
            onBack = onBack?.let { callback ->
                {
                    audioPlayer.stop()
                    cindyActivity = CindyActivity.IDLE
                    callback()
                }
            }
        )

        if (uiState.isLoading) {
            LinearProgressIndicator(
                color = AvatarDesignTokens.BerryPlum,
                trackColor = AvatarDesignTokens.SoftSand,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            AvatarStageSection(
                equippedDrawableKeysOrderedByZIndex = activeStageBundle.orderedDrawableKeys,
                outfitSignature = stageBundle.signature,
                isInFittingRoomMode = uiState.isInFittingRoomMode,
                previewPurchaseState = previewPurchaseState,
                feedbackMessage = uiState.feedbackMessage,
                purchaseCelebrationItem = uiState.purchaseAnimationEvent,
                onClearPreview = {
                    isComparingOriginal = false
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClearPreview()
                },
                onBuyPreviewItem = { item ->
                    isComparingOriginal = false
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onBuyPreviewItem(item)
                },
                onOpenAchievementsFromStage = { item ->
                    isComparingOriginal = false
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onBuyPreviewItem(item)
                    showAchievementsSheet = true
                },
                onConsumeCelebration = onConsumePurchaseAnimation,
                cindyBannerEvent = uiState.cindyBannerEvent,
                cindyActivity = cindyActivity,
                onReplayCindyBanner = {
                    uiState.cindyBannerEvent?.let { banner ->
                        if (audioPlayer.isPlaying.value) {
                            audioPlayer.stop()
                            cindyActivity = CindyActivity.IDLE
                        } else {
                            playPraiseAudio(banner)
                        }
                    }
                },
                onDismissCindyBanner = {
                    audioPlayer.stop()
                    cindyActivity = CindyActivity.IDLE
                    onDismissCindyBanner()
                },
                focusedItem = focusedItem,
                isComparingOriginal = isComparingOriginal,
                onCompareOriginalChange = { holding ->
                    isComparingOriginal = holding && uiState.isInFittingRoomMode
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.43f)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.57f)
                    .clip(WardrobeTrayShape)
                    .background(AvatarDesignTokens.SoftSand)
                    .border(BorderStroke(2.dp, AvatarDesignTokens.PlumInk), WardrobeTrayShape)
                    .padding(top = 4.dp)
            ) {
                CategoryTabsRow(
                    selectedCategory = uiState.selectedCategory,
                    previewCategories = previewCategories,
                    onSelectCategory = { category ->
                        onSelectCategory(category)
                    }
                )

                AvatarShopGrid(
                    items = categoryItems,
                    unlockedItemIds = uiState.unlockedItemIds,
                    equippedItemIdForCategory = uiState.equippedItemsByCategory[uiState.selectedCategory],
                    previewItemIdForCategory = uiState.previewItemsByCategory[uiState.selectedCategory],
                    satisfiedAchievementIds = satisfiedAchievementIds,
                    rarityVisualStyles = uiState.rarityVisualStyles,
                    achievementsById = achievementsById,
                    onItemClick = { item ->
                        onToggleTryOnOrEquip(item)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }

    if (showAchievementsSheet) {
        AchievementsBottomSheet(
            achievements = uiState.achievements,
            pointsBalance = uiState.achievementPointsBalance,
            onClaimReward = { achievementId ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClaimAchievementReward(achievementId)
            },
            onDismiss = {
                showAchievementsSheet = false
                onDismissFeedback()
            }
        )
    }
}
