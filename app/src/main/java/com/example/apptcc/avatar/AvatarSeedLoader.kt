package com.example.apptcc.avatar

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.apptcc.ui.theme.LudikoBackground
import com.example.apptcc.ui.theme.LudikoInkSecondary
import com.example.apptcc.ui.theme.LudikoLilac
import com.example.apptcc.ui.theme.LudikoLilacPrimary
import com.example.apptcc.ui.theme.LudikoLilacSurface
import com.example.apptcc.ui.theme.LudikoStarBorder
import com.example.apptcc.ui.theme.LudikoStarGold
import com.example.apptcc.ui.theme.LudikoStarSurface
import com.example.apptcc.ui.theme.LudikoTeal
import com.example.apptcc.ui.theme.LudikoTealBorder
import com.example.apptcc.ui.theme.LudikoTealPrimary
import com.example.apptcc.ui.theme.LudikoTealSurface
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream

@Immutable
data class AvatarEconomyConfig(
    val currencyName: String = "Estrelas de Conquista",
    val initialBalance: Int = 100,
    val dailyStreakBonus: Int = 25,
    val matchCompletionBaseReward: Int = 15,
    val threeStarsBonusReward: Int = 10
)

@Immutable
data class RarityVisualStyle(
    val label: String,
    val backgroundColor: Color,
    val borderColor: Color,
    val badgeColor: Color,
    val particleEffect: String,
    val visualHighlightMultiplier: Float
)

@Immutable
data class SeedCindyPhrase(
    val trigger: String,
    val text: String
)

@Immutable
data class AvatarSeedBundle(
    val version: String,
    val project: String,
    val economyConfig: AvatarEconomyConfig,
    val rarityVisualStyles: Map<ItemRarity, RarityVisualStyle>,
    val defaultUnlockedItemIds: Set<String>,
    val defaultEquippedItemsByCategory: Map<AvatarCategory, String>,
    val shopCatalog: List<AvatarShopItem>,
    val achievements: List<AchievementProgress>,
    val cindyCelebrationPhrases: List<SeedCindyPhrase>
)

@Immutable
@Serializable
internal data class AvatarSeedDocumentDto(
    @SerialName("version") val version: String = "1.0.0",
    @SerialName("project") val project: String = "Ludiko",
    @SerialName("economyConfig") val economyConfig: AvatarEconomyConfigDto = AvatarEconomyConfigDto(),
    @SerialName("rarityVisualConfig") val rarityVisualConfig: Map<String, RarityVisualConfigDto> = emptyMap(),
    @SerialName("defaultAvatarState") val defaultAvatarState: DefaultAvatarSeedStateDto = DefaultAvatarSeedStateDto(),
    @SerialName("achievements") val achievements: List<SeedAchievementDto> = emptyList(),
    @SerialName("avatarCatalog") val avatarCatalog: List<SeedAvatarItemDto> = emptyList(),
    @SerialName("cindyCelebrationPhrases") val cindyCelebrationPhrases: List<SeedCindyPhraseDto> = emptyList()
)

@Immutable
@Serializable
internal data class AvatarEconomyConfigDto(
    @SerialName("currencyName") val currencyName: String = "Estrelas de Conquista",
    @SerialName("initialBalance") val initialBalance: Int = 100,
    @SerialName("dailyStreakBonus") val dailyStreakBonus: Int = 25,
    @SerialName("matchCompletionBaseReward") val matchCompletionBaseReward: Int = 15,
    @SerialName("threeStarsBonusReward") val threeStarsBonusReward: Int = 10
) {
    fun toDomain(): AvatarEconomyConfig = AvatarEconomyConfig(
        currencyName = currencyName.trim().ifEmpty { "Estrelas de Conquista" },
        initialBalance = initialBalance.coerceAtLeast(0),
        dailyStreakBonus = dailyStreakBonus.coerceAtLeast(0),
        matchCompletionBaseReward = matchCompletionBaseReward.coerceAtLeast(0),
        threeStarsBonusReward = threeStarsBonusReward.coerceAtLeast(0)
    )
}

@Immutable
@Serializable
internal data class RarityVisualConfigDto(
    @SerialName("label") val label: String = "",
    @SerialName("backgroundHex") val backgroundHex: String = "",
    @SerialName("borderHex") val borderHex: String = "",
    @SerialName("badgeHex") val badgeHex: String = "",
    @SerialName("particleEffect") val particleEffect: String = "SPARKLE_SOFT"
)

@Immutable
@Serializable
internal data class DefaultAvatarSeedStateDto(
    @SerialName("unlockedItemIds") val unlockedItemIds: List<String> = emptyList(),
    @SerialName("equippedItemsByCategory") val equippedItemsByCategory: Map<String, String> = emptyMap()
)

@Immutable
@Serializable
internal data class SeedAchievementDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("description") val description: String = "",
    @SerialName("subject") val subject: String = "",
    @SerialName("recommendedGrade") val recommendedGrade: String = "",
    @SerialName("rewardPoints") val rewardPoints: Int = 0,
    @SerialName("currentProgress") val currentProgress: Int = 0,
    @SerialName("maxProgress") val maxProgress: Int = 1,
    @SerialName("isCompleted") val isCompleted: Boolean = false,
    @SerialName("isClaimed") val isClaimed: Boolean = false,
    @SerialName("iconName") val iconName: String = "star",
    @SerialName("unlocksItemHint") val unlocksItemHint: String? = null
) {
    fun toDomainOrNull(): AchievementProgress? {
        if (id.isBlank() || title.isBlank()) return null
        val safeMax = maxProgress.coerceAtLeast(1)
        val safeCurrent = currentProgress.coerceAtLeast(0)
        return AchievementProgress(
            id = id.trim(),
            title = title.trim(),
            description = description.trim(),
            rewardPoints = rewardPoints.coerceAtLeast(0),
            currentProgress = safeCurrent,
            maxProgress = safeMax,
            isCompleted = isCompleted || safeCurrent >= safeMax,
            isClaimed = isClaimed,
            iconName = iconName.trim().ifEmpty { "star" },
            subject = subject.trim(),
            recommendedGrade = recommendedGrade.trim(),
            unlocksItemHint = unlocksItemHint?.trim()?.takeIf { it.isNotEmpty() }
        )
    }
}

@Immutable
@Serializable
internal data class SeedAvatarItemDto(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("description") val description: String = "",
    @SerialName("category") val category: String,
    @SerialName("rarity") val rarity: String = "COMUM",
    @SerialName("priceInPoints") val priceInPoints: Int = 0,
    @SerialName("drawableResOrUrl") val drawableResOrUrl: String = "",
    @SerialName("zIndexLayer") val zIndexLayer: Int? = null,
    @SerialName("requiredAchievementId") val requiredAchievementId: String? = null,
    @SerialName("unlockedByDefault") val unlockedByDefault: Boolean = false
) {
    fun toDomainOrNull(): AvatarShopItem? {
        if (id.isBlank() || name.isBlank()) return null
        val resolvedCategory = AvatarCategory.fromRaw(category) ?: return null
        val resolvedRarity = ItemRarity.fromRaw(rarity)
        return AvatarShopItem(
            id = id.trim(),
            name = name.trim(),
            category = resolvedCategory,
            rarity = resolvedRarity,
            priceInPoints = priceInPoints.coerceAtLeast(0),
            drawableResOrUrl = drawableResOrUrl.trim(),
            zIndexLayer = zIndexLayer ?: resolvedCategory.defaultZIndex,
            requiredAchievementId = requiredAchievementId?.trim()?.takeIf { it.isNotEmpty() },
            description = description.trim(),
            unlockedByDefault = unlockedByDefault
        )
    }
}

@Immutable
@Serializable
internal data class SeedCindyPhraseDto(
    @SerialName("trigger") val trigger: String = "",
    @SerialName("text") val text: String = ""
) {
    fun toDomainOrNull(): SeedCindyPhrase? {
        val cleanTrigger = trigger.trim()
        val cleanText = text.trim()
        if (cleanTrigger.isEmpty() || cleanText.isEmpty()) return null
        return SeedCindyPhrase(trigger = cleanTrigger, text = cleanText)
    }
}

fun defaultRarityVisualStyles(): Map<ItemRarity, RarityVisualStyle> = mapOf(
    ItemRarity.COMUM to RarityVisualStyle(
        label = ItemRarity.COMUM.displayName,
        backgroundColor = LudikoBackground,
        borderColor = LudikoTealBorder,
        badgeColor = LudikoInkSecondary,
        particleEffect = "SPARKLE_SOFT",
        visualHighlightMultiplier = ItemRarity.COMUM.visualHighlightMultiplier
    ),
    ItemRarity.RARO to RarityVisualStyle(
        label = ItemRarity.RARO.displayName,
        backgroundColor = LudikoTealSurface,
        borderColor = LudikoTeal,
        badgeColor = LudikoTealPrimary,
        particleEffect = "BUBBLE_GLOW",
        visualHighlightMultiplier = ItemRarity.RARO.visualHighlightMultiplier
    ),
    ItemRarity.EPICO to RarityVisualStyle(
        label = ItemRarity.EPICO.displayName,
        backgroundColor = LudikoLilacSurface,
        borderColor = LudikoLilac,
        badgeColor = LudikoLilacPrimary,
        particleEffect = "STAR_BURST",
        visualHighlightMultiplier = ItemRarity.EPICO.visualHighlightMultiplier
    ),
    ItemRarity.LENDARIO to RarityVisualStyle(
        label = ItemRarity.LENDARIO.displayName,
        backgroundColor = LudikoStarSurface,
        borderColor = LudikoStarBorder,
        badgeColor = LudikoStarGold,
        particleEffect = "GOLDEN_CONFETTI_CROWN",
        visualHighlightMultiplier = ItemRarity.LENDARIO.visualHighlightMultiplier
    )
)

object AvatarSeedLoader {
    const val ASSET_FILE_NAME = "ludiko_avatar_achievements_seed.json"

    private val seedJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Volatile
    private var cachedBundle: AvatarSeedBundle? = null

    fun loadFromAssets(
        context: Context,
        assetFileName: String = ASSET_FILE_NAME
    ): AvatarSeedBundle {
        if (assetFileName == ASSET_FILE_NAME) {
            cachedBundle?.let { return it }
        }
        val loaded = context.assets.open(assetFileName).use { stream ->
            loadFromStream(stream)
        }
        if (assetFileName == ASSET_FILE_NAME) {
            cachedBundle = loaded
        }
        return loaded
    }

    fun loadFromStream(inputStream: InputStream): AvatarSeedBundle {
        val rawJson = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        return parseJson(rawJson)
    }

    fun parseJson(rawJson: String): AvatarSeedBundle {
        val dto = seedJson.decodeFromString<AvatarSeedDocumentDto>(rawJson)
        val defaultsByRarity = defaultRarityVisualStyles()
        val parsedRarityStyles = buildMap {
            putAll(defaultsByRarity)
            dto.rarityVisualConfig.forEach { (rawRarity, styleDto) ->
                val rarity = ItemRarity.entries.firstOrNull {
                    it.name.equals(rawRarity.trim(), ignoreCase = true)
                } ?: return@forEach
                val fallback = defaultsByRarity.getValue(rarity)
                put(
                    rarity,
                    RarityVisualStyle(
                        label = styleDto.label.trim().ifEmpty { fallback.label },
                        backgroundColor = parseHexColor(styleDto.backgroundHex, fallback.backgroundColor),
                        borderColor = parseHexColor(styleDto.borderHex, fallback.borderColor),
                        badgeColor = parseHexColor(styleDto.badgeHex, fallback.badgeColor),
                        particleEffect = styleDto.particleEffect.trim().ifEmpty { fallback.particleEffect },
                        visualHighlightMultiplier = rarity.visualHighlightMultiplier
                    )
                )
            }
        }

        val catalog = dto.avatarCatalog.mapNotNull { it.toDomainOrNull() }
        val achievements = dto.achievements.mapNotNull { it.toDomainOrNull() }
        val equippedDefaults = parseEquippedMap(dto.defaultAvatarState.equippedItemsByCategory)
        val unlockedDefaults = buildSet {
            dto.defaultAvatarState.unlockedItemIds
                .mapNotNull { id -> id.trim().takeIf { it.isNotEmpty() } }
                .forEach(::add)
            catalog.asSequence()
                .filter { it.unlockedByDefault }
                .map { it.id }
                .forEach(::add)
            addAll(equippedDefaults.values)
        }

        return AvatarSeedBundle(
            version = dto.version.trim().ifEmpty { "1.0.0" },
            project = dto.project.trim().ifEmpty { "Ludiko" },
            economyConfig = dto.economyConfig.toDomain(),
            rarityVisualStyles = parsedRarityStyles,
            defaultUnlockedItemIds = unlockedDefaults,
            defaultEquippedItemsByCategory = equippedDefaults,
            shopCatalog = catalog,
            achievements = achievements,
            cindyCelebrationPhrases = dto.cindyCelebrationPhrases.mapNotNull { it.toDomainOrNull() }
        )
    }

    fun loadBundledOrFallback(context: Context? = null): AvatarSeedBundle {
        cachedBundle?.let { return it }

        if (context != null) {
            runCatching { loadFromAssets(context) }.getOrNull()?.let { return it }
        }

        val candidateFiles = listOf(
            File("src/main/assets/$ASSET_FILE_NAME"),
            File("app/src/main/assets/$ASSET_FILE_NAME")
        )
        for (candidate in candidateFiles) {
            if (candidate.isFile && candidate.canRead()) {
                val parsed = runCatching {
                    candidate.inputStream().use(::loadFromStream)
                }.getOrNull()
                if (parsed != null) {
                    cachedBundle = parsed
                    return parsed
                }
            }
        }

        val classpathStream = AvatarSeedLoader::class.java.classLoader
            ?.getResourceAsStream("assets/$ASSET_FILE_NAME")
            ?: AvatarSeedLoader::class.java.classLoader
                ?.getResourceAsStream(ASSET_FILE_NAME)
        if (classpathStream != null) {
            val parsed = runCatching { classpathStream.use(::loadFromStream) }.getOrNull()
            if (parsed != null) {
                cachedBundle = parsed
                return parsed
            }
        }

        return fallbackBundle()
    }

    fun buildInitialUiState(
        seed: AvatarSeedBundle,
        selectedCategory: AvatarCategory = AvatarCategory.ROUPA
    ): AvatarUiState = AvatarUiState(
        achievementPointsBalance = seed.economyConfig.initialBalance,
        unlockedItemIds = seed.defaultUnlockedItemIds.toSet(),
        equippedItemsByCategory = seed.defaultEquippedItemsByCategory.toMap(),
        previewItemsByCategory = emptyMap(),
        selectedCategory = selectedCategory,
        shopCatalog = seed.shopCatalog.toList(),
        achievements = seed.achievements.toList(),
        rarityVisualStyles = seed.rarityVisualStyles.toMap(),
        currencyName = seed.economyConfig.currencyName
    )

    fun mergeWithApiState(
        seed: AvatarSeedBundle,
        apiState: ConsolidatedAvatarState,
        currentState: AvatarUiState = buildInitialUiState(seed)
    ): AvatarUiState {
        val mergedCatalog = mergeCatalog(seed.shopCatalog, apiState.shopCatalog)
        val validCatalogIds = mergedCatalog.asSequence().map { it.id }.toSet()

        val mergedAchievements = mergeAchievements(seed.achievements, apiState.achievements)

        val mergedUnlocked = buildSet {
            addAll(seed.defaultUnlockedItemIds)
            addAll(apiState.unlockedItemIds)
            addAll(apiState.equippedItemsByCategory.values)
        }

        val mergedEquipped = buildMap {
            putAll(seed.defaultEquippedItemsByCategory)
            apiState.equippedItemsByCategory.forEach { (category, itemId) ->
                if (validCatalogIds.isEmpty() || itemId in validCatalogIds || itemId in mergedUnlocked) {
                    put(category, itemId)
                }
            }
        }

        val cleanedPreview = currentState.previewItemsByCategory
            .filterValues { previewId -> previewId !in mergedUnlocked }

        return currentState.copy(
            achievementPointsBalance = apiState.achievementPointsBalance.coerceAtLeast(0),
            unlockedItemIds = (mergedUnlocked + mergedEquipped.values).toSet(),
            equippedItemsByCategory = mergedEquipped,
            previewItemsByCategory = cleanedPreview,
            shopCatalog = mergedCatalog,
            achievements = mergedAchievements,
            rarityVisualStyles = seed.rarityVisualStyles.toMap(),
            currencyName = seed.economyConfig.currencyName,
            isLoading = false,
            feedbackMessage = null
        )
    }

    private fun mergeCatalog(
        seedItems: List<AvatarShopItem>,
        apiItems: List<AvatarShopItem>
    ): List<AvatarShopItem> {
        if (apiItems.isEmpty()) return seedItems.toList()
        if (seedItems.isEmpty()) return apiItems.toList()

        val apiById = apiItems.associateBy { it.id }
        val seedIds = seedItems.asSequence().map { it.id }.toSet()
        val mergedFromSeed = seedItems.map { seedItem ->
            val remote = apiById[seedItem.id]
            if (remote == null) {
                seedItem
            } else {
                remote.copy(
                    description = remote.description.ifBlank { seedItem.description },
                    drawableResOrUrl = remote.drawableResOrUrl.ifBlank { seedItem.drawableResOrUrl },
                    requiredAchievementId = remote.requiredAchievementId ?: seedItem.requiredAchievementId,
                    unlockedByDefault = remote.unlockedByDefault || seedItem.unlockedByDefault
                )
            }
        }
        val extraApiItems = apiItems.filter { it.id !in seedIds }
        return mergedFromSeed + extraApiItems
    }

    private fun mergeAchievements(
        seedAchievements: List<AchievementProgress>,
        apiAchievements: List<AchievementProgress>
    ): List<AchievementProgress> {
        if (apiAchievements.isEmpty()) return seedAchievements.toList()
        if (seedAchievements.isEmpty()) return apiAchievements.toList()

        val apiById = apiAchievements.associateBy { it.id }
        val seedIds = seedAchievements.asSequence().map { it.id }.toSet()
        val mergedFromSeed = seedAchievements.map { seedAch ->
            val remote = apiById[seedAch.id]
            if (remote == null) {
                seedAch
            } else {
                val resolvedMax = if (remote.maxProgress > 0) remote.maxProgress else seedAch.maxProgress
                val resolvedCurrent = remote.currentProgress.coerceAtLeast(0)
                seedAch.copy(
                    title = remote.title.ifBlank { seedAch.title },
                    description = remote.description.ifBlank { seedAch.description },
                    rewardPoints = if (remote.rewardPoints > 0) remote.rewardPoints else seedAch.rewardPoints,
                    currentProgress = resolvedCurrent,
                    maxProgress = resolvedMax,
                    isCompleted = remote.isCompleted || resolvedCurrent >= resolvedMax,
                    isClaimed = remote.isClaimed,
                    iconName = remote.iconName.ifBlank { seedAch.iconName }
                )
            }
        }
        val extraApiAchievements = apiAchievements.filter { it.id !in seedIds }
        return mergedFromSeed + extraApiAchievements
    }

    private fun fallbackBundle(): AvatarSeedBundle = AvatarSeedBundle(
        version = "1.0.0",
        project = "Ludiko",
        economyConfig = AvatarEconomyConfig(),
        rarityVisualStyles = defaultRarityVisualStyles(),
        defaultUnlockedItemIds = DefaultAvatarCatalog.defaultUnlockedIds,
        defaultEquippedItemsByCategory = DefaultAvatarCatalog.defaultEquippedByCategory,
        shopCatalog = DefaultAvatarCatalog.items,
        achievements = DefaultAvatarCatalog.achievements,
        cindyCelebrationPhrases = emptyList()
    )

    internal fun parseHexColor(rawHex: String?, fallback: Color): Color {
        val cleaned = rawHex?.trim()?.removePrefix("#") ?: return fallback
        val argb = when (cleaned.length) {
            6 -> ("FF$cleaned").toLongOrNull(16)
            8 -> cleaned.toLongOrNull(16)
            else -> null
        } ?: return fallback
        return Color(argb)
    }
}
