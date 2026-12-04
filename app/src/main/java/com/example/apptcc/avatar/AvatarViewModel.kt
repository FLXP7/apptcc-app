package com.example.apptcc.avatar

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.apptcc.ui.game.GameApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Stable
class AvatarViewModel internal constructor(
    private val repository: AvatarRepository,
    private val scopeOverride: CoroutineScope? = null,
    seedBundle: AvatarSeedBundle = AvatarSeedLoader.loadBundledOrFallback(),
    initialState: AvatarUiState = AvatarSeedLoader.buildInitialUiState(seedBundle)
) : ViewModel() {

    internal constructor(
        repository: AvatarRepository,
        scopeOverride: CoroutineScope?,
        initialState: AvatarUiState
    ) : this(
        repository = repository,
        scopeOverride = scopeOverride,
        seedBundle = AvatarSeedLoader.loadBundledOrFallback(),
        initialState = initialState
    )

    constructor() : this(
        repository = DefaultAvatarRepository(),
        scopeOverride = null
    )

    private var activeSeedBundle: AvatarSeedBundle = seedBundle
    private var lastSyncedApiState: ConsolidatedAvatarState? = null
    private val _uiState = MutableStateFlow(initialState)
    val uiState: StateFlow<AvatarUiState> = _uiState.asStateFlow()

    private val scope: CoroutineScope
        get() = scopeOverride ?: viewModelScope

    private var loadJob: Job? = null
    private var boundChildId: String = ""
    private var boundBearerToken: String = ""
    private var nextCindyEventId: Long = 1L
    private val categoryEquipRevisions = mutableMapOf<AvatarCategory, Long>()
    private val inFlightPurchases = mutableSetOf<String>()
    private val inFlightAchievementClaims = mutableSetOf<String>()

    fun initializeFromAssets(context: Context) {
        val loadedSeed = AvatarSeedLoader.loadBundledOrFallback(context)
        activeSeedBundle = loadedSeed
        val synced = lastSyncedApiState
        _uiState.update { current ->
            if (synced != null) {
                AvatarSeedLoader.mergeWithApiState(loadedSeed, synced, current)
            } else {
                AvatarSeedLoader.buildInitialUiState(
                    seed = loadedSeed,
                    selectedCategory = current.selectedCategory
                )
            }
        }
    }

    fun bindSession(childId: String, bearerToken: String? = null) {
        boundChildId = childId.trim()
        if (!bearerToken.isNullOrBlank()) {
            boundBearerToken = bearerToken.trim()
        }
    }

    fun loadAvatarState(
        childId: String? = null,
        bearerToken: String? = null,
        context: Context? = null,
        fallbackEquipped: Map<AvatarCategory, String> = emptyMap()
    ) {
        val previousChildId = boundChildId
        if (!childId.isNullOrBlank()) {
            boundChildId = childId.trim()
        }
        if (previousChildId.isNotEmpty() && boundChildId.isNotEmpty() && previousChildId != boundChildId) {
            lastSyncedApiState = null
            _uiState.update { current ->
                AvatarSeedLoader.buildInitialUiState(
                    seed = activeSeedBundle,
                    selectedCategory = current.selectedCategory
                )
            }
        }
        if (context != null) {
            initializeFromAssets(context)
        }
        if (fallbackEquipped.isNotEmpty() && lastSyncedApiState?.childId != boundChildId) {
            _uiState.update { current ->
                current.copy(
                    equippedItemsByCategory = (current.equippedItemsByCategory + fallbackEquipped).toMap()
                )
            }
        }
        if (!bearerToken.isNullOrBlank()) {
            boundBearerToken = bearerToken.trim()
        }
        val activeChildId = resolveChildId()
        if (activeChildId.isEmpty()) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    feedbackMessage = "Selecione o perfil da criança para personalizar o avatar."
                )
            }
            return
        }
        val token = resolveBearerToken()
        loadJob?.cancel()
        loadJob = scope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    feedbackMessage = null,
                    suggestOpenAchievementsPanel = false,
                    missingPointsForAttemptedPurchase = 0
                )
            }
            try {
                val result = repository.fetchConsolidatedState(token, activeChildId)
                result.fold(
                    onSuccess = { consolidated ->
                        lastSyncedApiState = consolidated
                        GameRewardManager.shared.syncFromConsolidatedAvatarState(consolidated)
                        _uiState.update { current ->
                            AvatarSeedLoader.mergeWithApiState(
                                seed = activeSeedBundle,
                                apiState = consolidated,
                                currentState = current
                            )
                        }
                        GameApi.updateChildEquippedAvatar(activeChildId, _uiState.value.equippedItemsByCategory)
                    },
                    onFailure = { error ->
                        _uiState.update { current ->
                            current.copy(
                                isLoading = false,
                                feedbackMessage = error.message
                                    ?: "Não foi possível carregar os itens do avatar agora."
                            )
                        }
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            }
        }
    }

    fun selectCategory(category: AvatarCategory) {
        _uiState.update { current ->
            current.copy(
                selectedCategory = category,
                suggestOpenAchievementsPanel = false,
                missingPointsForAttemptedPurchase = 0,
                feedbackMessage = null
            )
        }
    }

    fun toggleTryOnOrEquip(item: AvatarShopItem) {
        val current = _uiState.value
        val isOwned = item.id in current.unlockedItemIds
        if (!isOwned) {
            _uiState.update { state ->
                state.copy(
                    previewItemsByCategory = (state.previewItemsByCategory + (item.category to item.id)).toMap(),
                    suggestOpenAchievementsPanel = false,
                    missingPointsForAttemptedPurchase = 0,
                    feedbackMessage = null
                )
            }
            return
        }

        val previousEquippedId = current.equippedItemsByCategory[item.category]
        val previousPreviewId = current.previewItemsByCategory[item.category]
        val nextRevision = (categoryEquipRevisions[item.category] ?: 0L) + 1L
        categoryEquipRevisions[item.category] = nextRevision

        _uiState.update { state ->
            state.copy(
                equippedItemsByCategory = (state.equippedItemsByCategory + (item.category to item.id)).toMap(),
                previewItemsByCategory = (state.previewItemsByCategory - item.category).toMap(),
                suggestOpenAchievementsPanel = false,
                missingPointsForAttemptedPurchase = 0,
                feedbackMessage = null,
                isSyncing = true
            )
        }

        if (previousEquippedId == item.id && previousPreviewId == null) {
            _uiState.update { it.copy(isSyncing = hasPendingBackgroundOperations()) }
            return
        }

        val childId = resolveChildId()
        if (childId.isNotEmpty()) {
            GameApi.updateChildEquippedAvatar(childId, _uiState.value.equippedItemsByCategory)
        }
        val token = resolveBearerToken()
        val updatedEquippedSnapshot = _uiState.value.equippedItemsByCategory
            .mapKeys { (cat, _) -> cat.name }
        scope.launch {
            try {
                val result = repository.equipItem(
                    bearerToken = token,
                    request = EquipAvatarItemRequest(
                        alunoId = childId,
                        equippedItemsByCategory = updatedEquippedSnapshot
                    )
                )
                if (categoryEquipRevisions[item.category] != nextRevision) {
                    return@launch
                }
                result.fold(
                    onSuccess = { mutation ->
                        _uiState.update { state ->
                            val syncedEquipped = mutation.equippedItemsByCategory?.get(item.category)
                                ?.let { serverItemId -> state.equippedItemsByCategory + (item.category to serverItemId) }
                                ?: state.equippedItemsByCategory
                            state.copy(
                                achievementPointsBalance = mutation.achievementPointsBalance
                                    ?: state.achievementPointsBalance,
                                unlockedItemIds = mutation.unlockedItemIds?.let { state.unlockedItemIds + it }
                                    ?: state.unlockedItemIds,
                                equippedItemsByCategory = syncedEquipped.toMap(),
                                isSyncing = hasPendingBackgroundOperations()
                            )
                        }
                        if (childId.isNotEmpty()) {
                            GameApi.updateChildEquippedAvatar(childId, _uiState.value.equippedItemsByCategory)
                        }
                    },
                    onFailure = { error ->
                        _uiState.update { state ->
                            val revertedEquipped = if (previousEquippedId != null) {
                                state.equippedItemsByCategory + (item.category to previousEquippedId)
                            } else {
                                state.equippedItemsByCategory - item.category
                            }
                            val revertedPreview = if (previousPreviewId != null) {
                                state.previewItemsByCategory + (item.category to previousPreviewId)
                            } else {
                                state.previewItemsByCategory
                            }
                            state.copy(
                                equippedItemsByCategory = revertedEquipped.toMap(),
                                previewItemsByCategory = revertedPreview.toMap(),
                                isSyncing = hasPendingBackgroundOperations(),
                                feedbackMessage = error.message
                                    ?: "Não foi possível salvar o equipamento agora."
                            )
                        }
                        if (childId.isNotEmpty()) {
                            GameApi.updateChildEquippedAvatar(childId, _uiState.value.equippedItemsByCategory)
                        }
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            }
        }
    }

    fun clearPreview() {
        _uiState.update { state ->
            state.copy(
                previewItemsByCategory = emptyMap(),
                suggestOpenAchievementsPanel = false,
                missingPointsForAttemptedPurchase = 0,
                feedbackMessage = null
            )
        }
    }

    fun buyCurrentPreviewItem(item: AvatarShopItem) {
        val current = _uiState.value
        if (item.id in current.unlockedItemIds) {
            toggleTryOnOrEquip(item)
            return
        }
        if (item.id in inFlightPurchases) {
            return
        }

        val requiredAchievementId = item.requiredAchievementId
        if (!requiredAchievementId.isNullOrBlank()) {
            val matchingAchievement = current.achievements.firstOrNull { it.id == requiredAchievementId }
            val requirementMet = matchingAchievement?.isRequirementSatisfied == true
            if (!requirementMet) {
                val message = if (matchingAchievement != null) {
                    "Conclua a conquista \"${matchingAchievement.title}\" para liberar ${item.name}! Abra o painel de conquistas para ver seu progresso."
                } else {
                    "Conclua a conquista especial necessária para liberar ${item.name}! Confira o painel de conquistas."
                }
                _uiState.update { state ->
                    state.copy(
                        suggestOpenAchievementsPanel = true,
                        missingPointsForAttemptedPurchase = 0,
                        feedbackMessage = message
                    )
                }
                return
            }
        }

        if (current.achievementPointsBalance < item.priceInPoints) {
            val missingPoints = item.priceInPoints - current.achievementPointsBalance
            val pointsWord = if (missingPoints == 1) "Falta 1 ponto" else "Faltam $missingPoints pontos"
            _uiState.update { state ->
                state.copy(
                    missingPointsForAttemptedPurchase = missingPoints,
                    suggestOpenAchievementsPanel = true,
                    feedbackMessage = "$pointsWord para desbloquear ${item.name}! Abra o painel de conquistas para ganhar mais pontos."
                )
            }
            return
        }

        val previousEquippedForCategory = current.equippedItemsByCategory[item.category]
        val nextRevision = (categoryEquipRevisions[item.category] ?: 0L) + 1L
        categoryEquipRevisions[item.category] = nextRevision
        inFlightPurchases.add(item.id)
        val praiseEvent = CindyAvatarPraiseCatalog.forItemPurchase(
            item = item,
            eventId = nextCindyEventId++
        )

        _uiState.update { state ->
            state.copy(
                achievementPointsBalance = (state.achievementPointsBalance - item.priceInPoints).coerceAtLeast(0),
                unlockedItemIds = (state.unlockedItemIds + item.id).toSet(),
                equippedItemsByCategory = (state.equippedItemsByCategory + (item.category to item.id)).toMap(),
                previewItemsByCategory = (state.previewItemsByCategory - item.category).toMap(),
                purchaseAnimationEvent = item,
                suggestOpenAchievementsPanel = false,
                missingPointsForAttemptedPurchase = 0,
                feedbackMessage = "${item.name} desbloqueado e equipado!",
                isSyncing = true,
                cindyBannerEvent = praiseEvent ?: state.cindyBannerEvent
            )
        }

        val childId = resolveChildId()
        if (childId.isNotEmpty()) {
            GameApi.updateChildEquippedAvatar(childId, _uiState.value.equippedItemsByCategory)
        }
        val token = resolveBearerToken()
        scope.launch {
            try {
                val result = repository.purchaseItem(
                    bearerToken = token,
                    request = PurchaseAvatarItemRequest(
                        alunoId = childId,
                        itemId = item.id,
                        category = item.category.name,
                        equipImmediately = true
                    )
                )
                inFlightPurchases.remove(item.id)
                result.fold(
                    onSuccess = { mutation ->
                        _uiState.update { state ->
                            val mergedUnlocked = mutation.unlockedItemIds
                                ?.let { (state.unlockedItemIds + it + item.id).toSet() }
                                ?: state.unlockedItemIds
                            val mergedEquipped = if (categoryEquipRevisions[item.category] == nextRevision) {
                                val serverCategoryItem = mutation.equippedItemsByCategory?.get(item.category)
                                if (serverCategoryItem != null) {
                                    (state.equippedItemsByCategory + (item.category to serverCategoryItem)).toMap()
                                } else {
                                    state.equippedItemsByCategory
                                }
                            } else {
                                state.equippedItemsByCategory
                            }
                            val reconciledBanner = if (
                                mutation.cindyCelebration != null &&
                                state.cindyBannerEvent?.eventId == praiseEvent?.eventId
                            ) {
                                state.cindyBannerEvent?.copy(
                                    message = mutation.cindyCelebration.text,
                                    audioHash = mutation.cindyCelebration.audioHash
                                )
                            } else {
                                state.cindyBannerEvent
                            }
                            state.copy(
                                achievementPointsBalance = mutation.achievementPointsBalance
                                    ?: state.achievementPointsBalance,
                                unlockedItemIds = mergedUnlocked,
                                equippedItemsByCategory = mergedEquipped,
                                cindyBannerEvent = reconciledBanner,
                                isSyncing = hasPendingBackgroundOperations()
                            )
                        }
                        if (childId.isNotEmpty()) {
                            GameApi.updateChildEquippedAvatar(childId, _uiState.value.equippedItemsByCategory)
                        }
                    },
                    onFailure = { error ->
                        _uiState.update { state ->
                            val restoredEquipped = if (categoryEquipRevisions[item.category] == nextRevision) {
                                if (previousEquippedForCategory != null) {
                                    state.equippedItemsByCategory + (item.category to previousEquippedForCategory)
                                } else {
                                    state.equippedItemsByCategory - item.category
                                }
                            } else {
                                state.equippedItemsByCategory
                            }
                            state.copy(
                                achievementPointsBalance = state.achievementPointsBalance + item.priceInPoints,
                                unlockedItemIds = (state.unlockedItemIds - item.id).toSet(),
                                equippedItemsByCategory = restoredEquipped.toMap(),
                                previewItemsByCategory = (state.previewItemsByCategory + (item.category to item.id)).toMap(),
                                purchaseAnimationEvent = state.purchaseAnimationEvent?.takeUnless { it.id == item.id },
                                cindyBannerEvent = state.cindyBannerEvent
                                    ?.takeUnless { it.eventId == praiseEvent?.eventId },
                                isSyncing = hasPendingBackgroundOperations(),
                                feedbackMessage = error.message
                                    ?: "Não conseguimos concluir a compra agora. Seus pontos foram preservados."
                            )
                        }
                        if (childId.isNotEmpty()) {
                            GameApi.updateChildEquippedAvatar(childId, _uiState.value.equippedItemsByCategory)
                        }
                    }
                )
            } catch (cancelled: CancellationException) {
                inFlightPurchases.remove(item.id)
                throw cancelled
            }
        }
    }

    fun claimAchievementReward(achievementId: String) {
        val cleanId = achievementId.trim()
        if (cleanId.isEmpty() || cleanId in inFlightAchievementClaims) {
            return
        }
        val current = _uiState.value
        val target = current.achievements.firstOrNull { it.id == cleanId }
        if (target == null) {
            _uiState.update { it.copy(feedbackMessage = "Conquista não encontrada.") }
            return
        }
        if (target.isClaimed) {
            _uiState.update { it.copy(feedbackMessage = "Recompensa já resgatada!") }
            return
        }
        if (!target.isRequirementSatisfied) {
            _uiState.update {
                it.copy(
                    feedbackMessage = "Continue jogando para completar \"${target.title}\" (${target.currentProgress}/${target.maxProgress})!"
                )
            }
            return
        }

        inFlightAchievementClaims.add(cleanId)
        val praiseEvent = CindyAvatarPraiseCatalog.forAchievementClaim(
            achievement = target,
            eventId = nextCindyEventId++
        )
        _uiState.update { state ->
            state.copy(
                achievementPointsBalance = state.achievementPointsBalance + target.rewardPoints,
                achievements = state.achievements.map { achievement ->
                    if (achievement.id == cleanId) {
                        achievement.copy(isCompleted = true, isClaimed = true)
                    } else {
                        achievement
                    }
                },
                rewardClaimAnimationPoints = target.rewardPoints,
                suggestOpenAchievementsPanel = false,
                missingPointsForAttemptedPurchase = 0,
                feedbackMessage = "+${target.rewardPoints} pontos conquistados em \"${target.title}\"!",
                isSyncing = true,
                cindyBannerEvent = praiseEvent
            )
        }

        val childId = resolveChildId()
        val token = resolveBearerToken()
        scope.launch {
            try {
                val result = repository.claimAchievementReward(
                    bearerToken = token,
                    request = ClaimAchievementRequest(
                        alunoId = childId,
                        achievementId = cleanId
                    )
                )
                inFlightAchievementClaims.remove(cleanId)
                result.fold(
                    onSuccess = { claimResult ->
                        _uiState.update { state ->
                            val updatedAchievements = claimResult.updatedAchievement?.let { serverAch ->
                                state.achievements.map { ach ->
                                    if (ach.id == cleanId) serverAch.copy(isCompleted = true, isClaimed = true) else ach
                                }
                            } ?: state.achievements
                            val reconciledBanner = if (
                                claimResult.cindyCelebration != null &&
                                state.cindyBannerEvent?.eventId == praiseEvent.eventId
                            ) {
                                state.cindyBannerEvent.copy(
                                    message = claimResult.cindyCelebration.text,
                                    audioHash = claimResult.cindyCelebration.audioHash
                                )
                            } else {
                                state.cindyBannerEvent
                            }
                            state.copy(
                                achievementPointsBalance = claimResult.achievementPointsBalance
                                    ?: state.achievementPointsBalance,
                                achievements = updatedAchievements,
                                cindyBannerEvent = reconciledBanner,
                                isSyncing = hasPendingBackgroundOperations()
                            )
                        }
                    },
                    onFailure = { error ->
                        _uiState.update { state ->
                            state.copy(
                                achievementPointsBalance = (state.achievementPointsBalance - target.rewardPoints)
                                    .coerceAtLeast(0),
                                achievements = state.achievements.map { achievement ->
                                    if (achievement.id == cleanId) target else achievement
                                },
                                rewardClaimAnimationPoints = null,
                                cindyBannerEvent = state.cindyBannerEvent
                                    ?.takeUnless { it.eventId == praiseEvent.eventId },
                                isSyncing = hasPendingBackgroundOperations(),
                                feedbackMessage = error.message
                                    ?: "Não foi possível resgatar a conquista agora. Tente novamente."
                            )
                        }
                    }
                )
            } catch (cancelled: CancellationException) {
                inFlightAchievementClaims.remove(cleanId)
                throw cancelled
            }
        }
    }

    fun consumePurchaseAnimationEvent() {
        _uiState.update { it.copy(purchaseAnimationEvent = null) }
    }

    fun consumeRewardClaimAnimation() {
        _uiState.update { it.copy(rewardClaimAnimationPoints = null) }
    }

    fun dismissCindyBanner() {
        _uiState.update { it.copy(cindyBannerEvent = null) }
    }

    fun applyNavigationHighlight(
        achievementId: String?,
        previewItemId: String?,
        localSnapshot: LocalStudentRewardSnapshot? = null
    ) {
        _uiState.update { current ->
            val snapshotAchievementsById = localSnapshot?.achievements?.associateBy { it.id }.orEmpty()
            val mergedAchievements = if (snapshotAchievementsById.isEmpty()) {
                current.achievements
            } else {
                current.achievements.map { existing ->
                    val optimistic = snapshotAchievementsById[existing.id] ?: return@map existing
                    existing.copy(
                        currentProgress = maxOf(existing.currentProgress, optimistic.currentProgress),
                        isCompleted = existing.isCompleted || optimistic.isCompleted,
                        isClaimed = existing.isClaimed || optimistic.isClaimed
                    )
                }
            }
            val mergedBalance = if (localSnapshot != null) {
                maxOf(current.achievementPointsBalance, localSnapshot.walletBalance)
            } else {
                current.achievementPointsBalance
            }

            val cleanPreviewId = previewItemId?.trim()?.takeIf { it.isNotEmpty() }
            val targetItem = cleanPreviewId?.let { id ->
                current.shopCatalog.firstOrNull { it.id == id }
            }
            val nextCategory = targetItem?.category ?: current.selectedCategory
            val nextPreviewMap = if (targetItem != null && targetItem.id !in current.unlockedItemIds) {
                (current.previewItemsByCategory + (targetItem.category to targetItem.id)).toMap()
            } else {
                current.previewItemsByCategory
            }
            val shouldOpenAchievements = !achievementId.isNullOrBlank()

            current.copy(
                achievementPointsBalance = mergedBalance,
                achievements = mergedAchievements,
                selectedCategory = nextCategory,
                previewItemsByCategory = nextPreviewMap,
                suggestOpenAchievementsPanel = shouldOpenAchievements || current.suggestOpenAchievementsPanel
            )
        }
    }

    fun dismissFeedbackMessage() {
        _uiState.update {
            it.copy(
                feedbackMessage = null,
                suggestOpenAchievementsPanel = false,
                missingPointsForAttemptedPurchase = 0
            )
        }
    }

    private fun hasPendingBackgroundOperations(): Boolean =
        inFlightPurchases.isNotEmpty() || inFlightAchievementClaims.isNotEmpty()

    private fun resolveChildId(): String =
        boundChildId.ifEmpty { GameApi.child?.id?.trim().orEmpty() }

    private fun resolveBearerToken(): String =
        boundBearerToken.ifEmpty { GameApi.token?.trim().orEmpty() }
}
