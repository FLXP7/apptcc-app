package com.example.apptcc.avatar

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.example.apptcc.ui.game.GameApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Immutable
data class GameMatchReport(
    val subject: String,
    val gameTag: String,
    val starsEarned: Int,
    val correctAnswersCount: Int,
    val fastBonusAnswersCount: Int,
    val mistakesCount: Int,
    val durationSeconds: Int
)

@Immutable
data class NewlyUnlockedAchievementUi(
    val id: String,
    val title: String,
    val rewardPoints: Int,
    val unlockedItemName: String?,
    val unlockedItemId: String?
)

@Immutable
data class PostMatchRewardUiState(
    val isVisible: Boolean = false,
    val basePoints: Int = 0,
    val threeStarsBonus: Int = 0,
    val streakBonus: Int = 0,
    val updatedWalletBalance: Int = 0,
    val newlyUnlockedAchievements: List<NewlyUnlockedAchievementUi> = emptyList(),
    val starsEarned: Int = 3,
    val isSyncing: Boolean = false
) {
    val totalAddedPoints: Int
        get() = basePoints + threeStarsBonus + streakBonus

    fun toSummaryModel(): PostMatchSummaryModel = PostMatchSummaryModel(
        isVisible = isVisible,
        starsEarnedInMatch = starsEarned.coerceIn(1, 3),
        baseRewardPoints = basePoints,
        threeStarsBonusPoints = threeStarsBonus,
        dailyStreakBonusPoints = streakBonus,
        unlockedAchievements = newlyUnlockedAchievements.map { item ->
            UnlockedAchievementBannerModel(
                achievementId = item.id,
                title = item.title,
                rewardPoints = item.rewardPoints,
                unlocksItemId = item.unlockedItemId,
                unlocksItemLabel = item.unlockedItemName
            )
        }
    )
}

@Immutable
data class LocalStudentRewardSnapshot(
    val alunoId: String,
    val walletBalance: Int,
    val currentStreakDays: Int,
    val lastMatchDateKey: String?,
    val achievements: List<AchievementProgress>
)

@Stable
class GameRewardManager internal constructor(
    private val repository: AvatarRepository = DefaultAvatarRepository(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
    seedBundle: AvatarSeedBundle = AvatarSeedLoader.loadBundledOrFallback(),
    private val clockEpochMillis: () -> Long = System::currentTimeMillis
) {
    private var activeSeed: AvatarSeedBundle = seedBundle
    private var boundAlunoId: String = ""
    private var boundBearerToken: String = ""
    private val snapshotsByStudent = mutableMapOf<String, LocalStudentRewardSnapshot>()
    private val pendingOfflineQueue = ArrayDeque<CompleteMatchApiRequest>()

    private val _rewardState = MutableStateFlow(PostMatchRewardUiState())
    val rewardState: StateFlow<PostMatchRewardUiState> = _rewardState.asStateFlow()

    private val _latestStudentSnapshot = MutableStateFlow<LocalStudentRewardSnapshot?>(null)
    val latestStudentSnapshot: StateFlow<LocalStudentRewardSnapshot?> = _latestStudentSnapshot.asStateFlow()

    fun initializeSeedFromContext(context: Context) {
        activeSeed = AvatarSeedLoader.loadBundledOrFallback(context)
    }

    fun bindSession(alunoId: String, bearerToken: String? = null) {
        boundAlunoId = alunoId.trim()
        if (!bearerToken.isNullOrBlank()) {
            boundBearerToken = bearerToken.trim()
        }
    }

    fun syncFromConsolidatedAvatarState(state: ConsolidatedAvatarState) {
        val cleanId = state.childId.trim()
        if (cleanId.isEmpty()) return
        val existing = snapshotsByStudent[cleanId]
        val mergedAchievements = AvatarSeedLoader
            .mergeWithApiState(activeSeed, state)
            .achievements
        val updated = LocalStudentRewardSnapshot(
            alunoId = cleanId,
            walletBalance = state.achievementPointsBalance,
            currentStreakDays = existing?.currentStreakDays ?: 0,
            lastMatchDateKey = existing?.lastMatchDateKey,
            achievements = mergedAchievements
        )
        snapshotsByStudent[cleanId] = updated
        _latestStudentSnapshot.value = updated
    }

    fun seedStudentSnapshot(
        alunoId: String,
        walletBalance: Int,
        currentStreakDays: Int = 0,
        lastMatchDateKey: String? = null,
        achievements: List<AchievementProgress> = activeSeed.achievements
    ) {
        val cleanId = alunoId.trim()
        if (cleanId.isEmpty()) return
        boundAlunoId = cleanId
        val snapshot = LocalStudentRewardSnapshot(
            alunoId = cleanId,
            walletBalance = walletBalance.coerceAtLeast(0),
            currentStreakDays = currentStreakDays.coerceAtLeast(0),
            lastMatchDateKey = lastMatchDateKey,
            achievements = achievements.toList()
        )
        snapshotsByStudent[cleanId] = snapshot
        _latestStudentSnapshot.value = snapshot
    }

    fun snapshotForStudent(alunoId: String): LocalStudentRewardSnapshot? =
        snapshotsByStudent[alunoId.trim()]

    fun pendingOfflineCount(): Int = pendingOfflineQueue.size

    fun dismissRewardOverlay() {
        _rewardState.update { it.copy(isVisible = false) }
    }

    fun submitMatchAndEvaluate(report: GameMatchReport) {
        val safeStars = report.starsEarned.coerceIn(1, 3)
        val normalizedTag = report.gameTag.trim().uppercase()
        val normalizedSubject = report.subject.trim()
        val safeCorrect = report.correctAnswersCount.coerceAtLeast(0)
        val safeFast = report.fastBonusAnswersCount.coerceAtLeast(0)
        val safeMistakes = report.mistakesCount.coerceAtLeast(0)
        val safeDuration = report.durationSeconds.coerceAtLeast(0)

        val resolvedAlunoId = resolveAlunoId()
        val currentSnapshot = snapshotsByStudent[resolvedAlunoId] ?: LocalStudentRewardSnapshot(
            alunoId = resolvedAlunoId,
            walletBalance = activeSeed.economyConfig.initialBalance,
            currentStreakDays = 0,
            lastMatchDateKey = null,
            achievements = activeSeed.achievements
        )

        val todayKey = epochMillisToUtcDateKey(clockEpochMillis())
        val (nextStreakDays, nextDateKey, awardedStreakBonus) = evaluateDailyStreak(
            previousDateKey = currentSnapshot.lastMatchDateKey,
            previousStreak = currentSnapshot.currentStreakDays,
            todayKey = todayKey
        )

        val economy = activeSeed.economyConfig
        val basePoints = economy.matchCompletionBaseReward
        val threeStarsBonus = if (safeStars == 3) economy.threeStarsBonusReward else 0
        val streakBonus = if (awardedStreakBonus) economy.dailyStreakBonus else 0
        val totalAdded = basePoints + threeStarsBonus + streakBonus
        val optimisticBalance = currentSnapshot.walletBalance + totalAdded

        val catalogById = activeSeed.shopCatalog.associateBy { it.id }
        val (updatedAchievements, newlyUnlockedUi) = evaluateLocalAchievements(
            seedAchievements = activeSeed.achievements,
            currentAchievements = currentSnapshot.achievements,
            catalogById = catalogById,
            gameTag = normalizedTag,
            starsEarned = safeStars,
            correctAnswersCount = safeCorrect,
            fastBonusAnswersCount = safeFast,
            mistakesCount = safeMistakes,
            nextStreakDays = nextStreakDays
        )

        val optimisticSnapshot = LocalStudentRewardSnapshot(
            alunoId = resolvedAlunoId,
            walletBalance = optimisticBalance,
            currentStreakDays = nextStreakDays,
            lastMatchDateKey = nextDateKey,
            achievements = updatedAchievements
        )
        if (resolvedAlunoId.isNotEmpty()) {
            snapshotsByStudent[resolvedAlunoId] = optimisticSnapshot
            _latestStudentSnapshot.value = optimisticSnapshot
        }

        _rewardState.value = PostMatchRewardUiState(
            isVisible = true,
            basePoints = basePoints,
            threeStarsBonus = threeStarsBonus,
            streakBonus = streakBonus,
            updatedWalletBalance = optimisticBalance,
            newlyUnlockedAchievements = newlyUnlockedUi,
            starsEarned = safeStars,
            isSyncing = resolvedAlunoId.isNotEmpty()
        )

        if (resolvedAlunoId.isEmpty()) {
            return
        }

        val apiRequest = CompleteMatchApiRequest(
            alunoId = resolvedAlunoId,
            subject = normalizedSubject,
            gameTag = normalizedTag,
            starsEarned = safeStars,
            correctAnswersCount = safeCorrect,
            fastBonusAnswersCount = safeFast,
            mistakesCount = safeMistakes,
            durationSeconds = safeDuration
        )
        val token = resolveBearerToken()

        scope.launch {
            try {
                flushPendingOfflineMatches(token)
                val result = repository.completeMatch(token, apiRequest)
                result.fold(
                    onSuccess = { serverData ->
                        val mergedServerAchievements = mergeServerAchievements(
                            seedAchievements = activeSeed.achievements,
                            serverDtos = serverData.updatedAchievementsProgress
                        )
                        val serverUnlockedUi = serverData.newlyUnlockedAchievements.mapNotNull { dto ->
                            val achId = dto.id.ifBlank { dto.achievementId }.trim()
                            if (achId.isEmpty()) return@mapNotNull null
                            val hintId = dto.unlocksItemHint?.trim()?.takeIf { it.isNotEmpty() }
                            NewlyUnlockedAchievementUi(
                                id = achId,
                                title = dto.title,
                                rewardPoints = dto.rewardPoints,
                                unlockedItemName = hintId?.let { catalogById[it]?.name },
                                unlockedItemId = hintId
                            )
                        }
                        val reconciledUnlocked = (newlyUnlockedUi + serverUnlockedUi)
                            .distinctBy { it.id }

                        val syncedSnapshot = LocalStudentRewardSnapshot(
                            alunoId = resolvedAlunoId,
                            walletBalance = serverData.newAchievementPointsBalance,
                            currentStreakDays = serverData.currentStreakDays.coerceAtLeast(nextStreakDays),
                            lastMatchDateKey = nextDateKey,
                            achievements = mergedServerAchievements
                        )
                        snapshotsByStudent[resolvedAlunoId] = syncedSnapshot
                        _latestStudentSnapshot.value = syncedSnapshot

                        _rewardState.update { currentUi ->
                            currentUi.copy(
                                basePoints = serverData.matchPointsEarned.base,
                                threeStarsBonus = serverData.matchPointsEarned.threeStarsBonus,
                                streakBonus = serverData.matchPointsEarned.streakBonus,
                                updatedWalletBalance = serverData.newAchievementPointsBalance,
                                newlyUnlockedAchievements = reconciledUnlocked,
                                isSyncing = false
                            )
                        }
                    },
                    onFailure = {
                        pendingOfflineQueue.addLast(apiRequest)
                        _rewardState.update { currentUi ->
                            currentUi.copy(isSyncing = false)
                        }
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            }
        }
    }

    private suspend fun flushPendingOfflineMatches(bearerToken: String) {
        val pendingCount = pendingOfflineQueue.size
        repeat(pendingCount) {
            val queued = pendingOfflineQueue.removeFirstOrNull() ?: return
            val retryResult = repository.completeMatch(bearerToken, queued)
            if (retryResult.isFailure) {
                pendingOfflineQueue.addFirst(queued)
                return
            }
        }
    }

    private fun evaluateDailyStreak(
        previousDateKey: String?,
        previousStreak: Int,
        todayKey: String
    ): Triple<Int, String, Boolean> {
        if (previousDateKey.isNullOrBlank()) {
            return Triple(maxOf(1, previousStreak.coerceAtLeast(1)), todayKey, false)
        }
        val prevEpochDay = parseUtcEpochDay(previousDateKey)
        val currEpochDay = parseUtcEpochDay(todayKey)
        if (prevEpochDay == null || currEpochDay == null) {
            return Triple(maxOf(1, previousStreak), todayKey, false)
        }
        val diff = currEpochDay - prevEpochDay
        return when {
            diff == 0L -> Triple(maxOf(1, previousStreak), todayKey, false)
            diff == 1L -> Triple(maxOf(1, previousStreak) + 1, todayKey, true)
            diff > 1L -> Triple(1, todayKey, false)
            else -> Triple(maxOf(1, previousStreak), previousDateKey, false)
        }
    }

    private fun evaluateLocalAchievements(
        seedAchievements: List<AchievementProgress>,
        currentAchievements: List<AchievementProgress>,
        catalogById: Map<String, AvatarShopItem>,
        gameTag: String,
        starsEarned: Int,
        correctAnswersCount: Int,
        fastBonusAnswersCount: Int,
        mistakesCount: Int,
        nextStreakDays: Int
    ): Pair<List<AchievementProgress>, List<NewlyUnlockedAchievementUi>> {
        val currentById = currentAchievements.associateBy { it.id }
        val newlyUnlocked = mutableListOf<NewlyUnlockedAchievementUi>()

        val updatedList = seedAchievements.map { seedAch ->
            val prev = currentById[seedAch.id] ?: seedAch
            val prevProgress = prev.currentProgress.coerceAtLeast(0)
            val wasCompleted = prev.isCompleted || prevProgress >= seedAch.maxProgress

            val candidateProgress = when (seedAch.id) {
                "ach_primeiros_passos" ->
                    if (gameTag == "ALFABETIZACAO_SILABAS" && mistakesCount == 0) prevProgress + 1 else prevProgress
                "ach_soma_rapida" ->
                    if (gameTag == "SOMA_MENTAL") prevProgress + fastBonusAnswersCount else prevProgress
                "ach_curioso_natureza" ->
                    if (gameTag == "HABITATS_SERES_VIVOS") prevProgress + correctAnswersCount else prevProgress
                "ach_ofensiva_5dias" ->
                    if (wasCompleted) seedAch.maxProgress else nextStreakDays.coerceAtLeast(0)
                "ach_mestre_silabas" ->
                    if (gameTag == "CONSTRUCAO_PALAVRAS") prevProgress + correctAnswersCount else prevProgress
                "ach_geometria_espacial" ->
                    if (gameTag == "FORMAS_GEOMETRICAS") prevProgress + correctAnswersCount else prevProgress
                "ach_viajante_tempo" ->
                    if (gameTag == "REGIOES_BRASIL") prevProgress + 1 else prevProgress
                "ach_mestre_tabuada" ->
                    if (gameTag == "TABUADA_DIVISAO" && mistakesCount == 0) prevProgress + correctAnswersCount else prevProgress
                "ach_guardiao_planeta" ->
                    if (gameTag == "SUSTENTABILIDADE_AGUA" && starsEarned == 3) prevProgress + 1 else prevProgress
                "ach_lenda_ludiko" ->
                    if (starsEarned == 3) prevProgress + 1 else prevProgress
                else -> prevProgress
            }

            val clamped = candidateProgress.coerceIn(0, seedAch.maxProgress)
            val nowCompleted = wasCompleted || clamped >= seedAch.maxProgress
            val justUnlocked = !wasCompleted && nowCompleted

            if (justUnlocked) {
                val hintId = seedAch.unlocksItemHint?.takeIf { it.isNotBlank() }
                newlyUnlocked.add(
                    NewlyUnlockedAchievementUi(
                        id = seedAch.id,
                        title = seedAch.title,
                        rewardPoints = seedAch.rewardPoints,
                        unlockedItemName = hintId?.let { catalogById[it]?.name },
                        unlockedItemId = hintId
                    )
                )
            }

            seedAch.copy(
                currentProgress = clamped,
                isCompleted = nowCompleted,
                isClaimed = if (justUnlocked) false else prev.isClaimed
            )
        }

        return updatedList to newlyUnlocked
    }

    private fun mergeServerAchievements(
        seedAchievements: List<AchievementProgress>,
        serverDtos: List<AchievementProgressDto>
    ): List<AchievementProgress> {
        val serverDomain = serverDtos.mapNotNull { it.toDomainOrNull() }
        if (serverDomain.isEmpty()) return seedAchievements
        val byId = serverDomain.associateBy { it.id }
        return seedAchievements.map { seedAch ->
            val remote = byId[seedAch.id] ?: return@map seedAch
            seedAch.copy(
                currentProgress = remote.currentProgress,
                maxProgress = remote.maxProgress,
                isCompleted = remote.isCompleted,
                isClaimed = remote.isClaimed
            )
        }
    }

    private fun epochMillisToUtcDateKey(epochMillis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = epochMillis
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun parseUtcEpochDay(dateKey: String): Long? {
        val parts = dateKey.trim().split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(year, month - 1, day, 0, 0, 0)
        return cal.timeInMillis / 86_400_000L
    }

    private fun resolveAlunoId(): String =
        boundAlunoId.ifEmpty { GameApi.child?.id?.trim().orEmpty() }

    private fun resolveBearerToken(): String =
        boundBearerToken.ifEmpty { GameApi.token?.trim().orEmpty() }

    companion object {
        val shared: GameRewardManager by lazy { GameRewardManager() }

        fun buildReportFromWebGame(
            gameSlug: String,
            completed: Boolean,
            correctAnswers: Int,
            mistakes: Int,
            durationSeconds: Int
        ): GameMatchReport? {
            if (!completed) return null
            val (subject, gameTag) = mapSlugToSubjectAndTag(gameSlug)
            val safeCorrect = correctAnswers.coerceAtLeast(0)
            val safeMistakes = mistakes.coerceAtLeast(0)
            val totalAttempts = (safeCorrect + safeMistakes).coerceAtLeast(1)
            val stars = when {
                safeMistakes == 0 && safeCorrect > 0 -> 3
                safeCorrect * 100 / totalAttempts >= 65 -> 2
                else -> 1
            }
            val fastBonus = if (durationSeconds in 1..75) {
                safeCorrect
            } else {
                (safeCorrect / 2)
            }
            return GameMatchReport(
                subject = subject,
                gameTag = gameTag,
                starsEarned = stars,
                correctAnswersCount = safeCorrect,
                fastBonusAnswersCount = fastBonus,
                mistakesCount = safeMistakes,
                durationSeconds = durationSeconds.coerceAtLeast(0)
            )
        }

        internal fun mapSlugToSubjectAndTag(slug: String): Pair<String, String> {
            val clean = slug.trim().lowercase()
            return when {
                clean == "1ano-port1" || clean == "2ano-port1" || clean.contains("silaba") || clean.contains("pescaria") ->
                    "Português" to "ALFABETIZACAO_SILABAS"
                clean.contains("port") || clean.contains("gl") || clean.contains("conto") ->
                    "Português" to "CONSTRUCAO_PALAVRAS"
                clean.contains("tabuada") || clean == "3ano-missao-3" || clean == "3ano-mat1" || clean == "3ano-mat3" ||
                    clean == "4ano-gm1" || clean == "5ano-gm1" || clean == "4ano-missao-4" || clean == "5ano-missao-5" ->
                    "Matemática" to "TABUADA_DIVISAO"
                clean.contains("2ano-mat1") || clean.contains("2ano-mat2") || clean == "4ano-gm2" || clean == "4ano-gm3" ||
                    clean == "5ano-gm2" || clean == "5ano-gm3" || clean.contains("forma") ->
                    "Matemática" to "FORMAS_GEOMETRICAS"
                clean.contains("mat") || clean.contains("gm") || clean.contains("missao-1") || clean.contains("missao-2") ->
                    "Matemática" to "SOMA_MENTAL"
                clean.contains("reciclagem") || clean.contains("2ano-g2") ->
                    "Ciências" to "SUSTENTABILIDADE_AGUA"
                clean.contains("g1-habitat") || clean.contains("g3-som") || clean == "3ano-gel1" ||
                    clean == "3ano-gel2" || clean == "3ano-gel3" || clean == "4ano-gc1" || clean == "5ano-gc1" ->
                    "Ciências" to "HABITATS_SERES_VIVOS"
                else ->
                    "História e Geografia" to "REGIOES_BRASIL"
            }
        }
    }
}
