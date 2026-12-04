package com.example.apptcc.avatar

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.apptcc.ui.theme.LudikoGreenBorder
import com.example.apptcc.ui.theme.LudikoGreenSoft
import com.example.apptcc.ui.theme.LudikoLilac
import com.example.apptcc.ui.theme.LudikoLilacSoft
import com.example.apptcc.ui.theme.LudikoStarBorder
import com.example.apptcc.ui.theme.LudikoStarSurface
import com.example.apptcc.ui.theme.LudikoTeal
import com.example.apptcc.ui.theme.LudikoTealSoft
import kotlinx.serialization.Serializable

@Immutable
@Serializable
enum class AvatarCategory(
    val displayName: String,
    val defaultZIndex: Int
) {
    CENARIO(displayName = "Cenário", defaultZIndex = 0),
    CALCADO(displayName = "Calçado", defaultZIndex = 15),
    ROUPA(displayName = "Roupa", defaultZIndex = 20),
    PET(displayName = "Pet", defaultZIndex = 30),
    OCULOS(displayName = "Óculos", defaultZIndex = 45),
    CABELO(displayName = "Cabelo", defaultZIndex = 50),
    ACESSORIO_CABECA(displayName = "Cabeça", defaultZIndex = 60);

    companion object {
        fun fromRaw(raw: String?): AvatarCategory? {
            val normalized = raw?.trim()?.uppercase() ?: return null
            return entries.firstOrNull { it.name == normalized }
        }
    }
}

@Immutable
@Serializable
enum class ItemRarity(
    val displayName: String,
    val pastelHighlightColor: Color,
    val pastelBorderColor: Color,
    val visualHighlightMultiplier: Float
) {
    COMUM(
        displayName = "Comum",
        pastelHighlightColor = LudikoGreenSoft,
        pastelBorderColor = LudikoGreenBorder,
        visualHighlightMultiplier = 1.0f
    ),
    RARO(
        displayName = "Raro",
        pastelHighlightColor = LudikoTealSoft,
        pastelBorderColor = LudikoTeal,
        visualHighlightMultiplier = 1.08f
    ),
    EPICO(
        displayName = "Épico",
        pastelHighlightColor = LudikoLilacSoft,
        pastelBorderColor = LudikoLilac,
        visualHighlightMultiplier = 1.16f
    ),
    LENDARIO(
        displayName = "Lendário",
        pastelHighlightColor = LudikoStarSurface,
        pastelBorderColor = LudikoStarBorder,
        visualHighlightMultiplier = 1.25f
    );

    companion object {
        fun fromRaw(raw: String?): ItemRarity {
            val normalized = raw?.trim()?.uppercase() ?: return COMUM
            return entries.firstOrNull { it.name == normalized } ?: COMUM
        }
    }
}

@Immutable
data class AvatarShopItem(
    val id: String,
    val name: String,
    val category: AvatarCategory,
    val rarity: ItemRarity,
    val priceInPoints: Int,
    val drawableResOrUrl: String,
    val zIndexLayer: Int = category.defaultZIndex,
    val requiredAchievementId: String? = null,
    val description: String = "",
    val unlockedByDefault: Boolean = false
)

@Immutable
data class AchievementProgress(
    val id: String,
    val title: String,
    val description: String,
    val rewardPoints: Int,
    val currentProgress: Int,
    val maxProgress: Int,
    val isCompleted: Boolean,
    val isClaimed: Boolean,
    val iconName: String,
    val subject: String = "",
    val recommendedGrade: String = "",
    val unlocksItemHint: String? = null
) {
    val progressFraction: Float
        get() = if (maxProgress <= 0) {
            if (isCompleted) 1f else 0f
        } else {
            (currentProgress.toFloat() / maxProgress.toFloat()).coerceIn(0f, 1f)
        }

    val isRequirementSatisfied: Boolean
        get() = isCompleted || (maxProgress > 0 && currentProgress >= maxProgress)

    val isClaimable: Boolean
        get() = isRequirementSatisfied && !isClaimed
}

@Immutable
data class AvatarUiState(
    val achievementPointsBalance: Int = 0,
    val unlockedItemIds: Set<String> = emptySet(),
    val equippedItemsByCategory: Map<AvatarCategory, String> = emptyMap(),
    val previewItemsByCategory: Map<AvatarCategory, String> = emptyMap(),
    val selectedCategory: AvatarCategory = AvatarCategory.CABELO,
    val shopCatalog: List<AvatarShopItem> = emptyList(),
    val achievements: List<AchievementProgress> = emptyList(),
    val purchaseAnimationEvent: AvatarShopItem? = null,
    val feedbackMessage: String? = null,
    val isLoading: Boolean = false,
    val isSyncing: Boolean = false,
    val suggestOpenAchievementsPanel: Boolean = false,
    val missingPointsForAttemptedPurchase: Int = 0,
    val rewardClaimAnimationPoints: Int? = null,
    val cindyBannerEvent: CindyAvatarBannerEvent? = null,
    val rarityVisualStyles: Map<ItemRarity, RarityVisualStyle> = defaultRarityVisualStyles(),
    val currencyName: String = "Estrelas de Conquista"
) {
    val effectiveDisplayedItemsByCategory: Map<AvatarCategory, String>
        get() = equippedItemsByCategory + previewItemsByCategory

    val isInFittingRoomMode: Boolean
        get() = previewItemsByCategory.isNotEmpty()

    val selectedCategoryCatalog: List<AvatarShopItem>
        get() = shopCatalog.filter { it.category == selectedCategory }

    val displayedLayersSorted: List<AvatarShopItem>
        get() {
            val byId = shopCatalog.associateBy { it.id }
            return effectiveDisplayedItemsByCategory.values
                .mapNotNull { byId[it] }
                .sortedBy { it.zIndexLayer }
        }

    val equippedLayersSorted: List<AvatarShopItem>
        get() {
            val byId = shopCatalog.associateBy { it.id }
            return equippedItemsByCategory.values
                .mapNotNull { byId[it] }
                .sortedBy { it.zIndexLayer }
        }

    val claimableAchievementsCount: Int
        get() = achievements.count { it.isClaimable }
}

fun resolveAvatarDrawableKeys(
    equippedByCategory: Map<AvatarCategory, String>,
    catalog: List<AvatarShopItem> = DefaultAvatarCatalog.items
): List<String> {
    val byId = buildMap<String, AvatarShopItem> {
        DefaultAvatarCatalog.items.forEach { put(it.id, it) }
        catalog.forEach { put(it.id, it) }
    }
    val catalogDefaults = catalog
        .filter { it.unlockedByDefault }
        .associate { it.category to it.id }
    val baseDefaults = catalogDefaults.ifEmpty { DefaultAvatarCatalog.defaultEquippedByCategory }
    val effectiveEquipped = if (equippedByCategory.isEmpty()) {
        baseDefaults
    } else {
        baseDefaults + equippedByCategory
    }
    return effectiveEquipped.values
        .mapNotNull { itemId ->
            byId[itemId]?.let { it.zIndexLayer to it.drawableResOrUrl }
                ?: inferFallbackLayerByItemId(itemId)
        }
        .sortedBy { it.first }
        .map { it.second }
}

private fun inferFallbackLayerByItemId(itemId: String): Pair<Int, String>? {
    val clean = itemId.trim().lowercase()
    if (clean.isEmpty()) return null
    val drawable = canonicalAvatarDrawableKey(clean)
    val zIndex = when {
        drawable.startsWith("bg_stage_") -> AvatarCategory.CENARIO.defaultZIndex
        drawable.startsWith("avatar_shoes_") -> AvatarCategory.CALCADO.defaultZIndex
        drawable.startsWith("avatar_outfit_") -> AvatarCategory.ROUPA.defaultZIndex
        drawable.startsWith("avatar_pet_") -> AvatarCategory.PET.defaultZIndex
        drawable.startsWith("avatar_glasses_") -> AvatarCategory.OCULOS.defaultZIndex
        drawable.startsWith("avatar_hair_") -> AvatarCategory.CABELO.defaultZIndex
        drawable.startsWith("avatar_hat_") -> AvatarCategory.ACESSORIO_CABECA.defaultZIndex
        else -> return null
    }
    return zIndex to drawable
}

@Immutable
data class ConsolidatedAvatarState(
    val childId: String,
    val achievementPointsBalance: Int,
    val unlockedItemIds: Set<String>,
    val equippedItemsByCategory: Map<AvatarCategory, String>,
    val shopCatalog: List<AvatarShopItem> = emptyList(),
    val achievements: List<AchievementProgress> = emptyList()
)

@Immutable
data class ServerCindyCelebration(
    val trigger: String,
    val text: String,
    val audioHash: String
)

@Immutable
data class AvatarMutationResult(
    val achievementPointsBalance: Int? = null,
    val unlockedItemIds: Set<String>? = null,
    val equippedItemsByCategory: Map<AvatarCategory, String>? = null,
    val cindyCelebration: ServerCindyCelebration? = null
)

@Immutable
data class ClaimAchievementResult(
    val achievementId: String,
    val rewardPointsAwarded: Int? = null,
    val achievementPointsBalance: Int? = null,
    val updatedAchievement: AchievementProgress? = null,
    val cindyCelebration: ServerCindyCelebration? = null
)

@Immutable
object DefaultAvatarCatalog {
    val defaultUnlockedIds: Set<String> = setOf(
        "cabelo_explorador",
        "roupa_aventura",
        "calcado_nuvem",
        "cenario_jardim"
    )

    val defaultEquippedByCategory: Map<AvatarCategory, String> = mapOf(
        AvatarCategory.CABELO to "cabelo_explorador",
        AvatarCategory.ROUPA to "roupa_aventura",
        AvatarCategory.CALCADO to "calcado_nuvem",
        AvatarCategory.CENARIO to "cenario_jardim"
    )

    val items: List<AvatarShopItem> = listOf(
        AvatarShopItem(
            id = "cabelo_explorador",
            name = "Cabelo Explorador",
            category = AvatarCategory.CABELO,
            rarity = ItemRarity.COMUM,
            priceInPoints = 0,
            drawableResOrUrl = "avatar_hair_explorer",
            zIndexLayer = 40
        ),
        AvatarShopItem(
            id = "cabelo_estrelar",
            name = "Mechas Estelares",
            category = AvatarCategory.CABELO,
            rarity = ItemRarity.RARO,
            priceInPoints = 80,
            drawableResOrUrl = "avatar_hair_starlight",
            zIndexLayer = 40
        ),
        AvatarShopItem(
            id = "roupa_aventura",
            name = "Jaqueta Ludiko",
            category = AvatarCategory.ROUPA,
            rarity = ItemRarity.COMUM,
            priceInPoints = 0,
            drawableResOrUrl = "avatar_outfit_ludiko",
            zIndexLayer = 10
        ),
        AvatarShopItem(
            id = "roupa_astronauta_dourado",
            name = "Traje Astronauta Solar",
            category = AvatarCategory.ROUPA,
            rarity = ItemRarity.LENDARIO,
            priceInPoints = 220,
            drawableResOrUrl = "avatar_outfit_solar_astro",
            zIndexLayer = 10,
            requiredAchievementId = "ach_mestre_numeros"
        ),
        AvatarShopItem(
            id = "cabeca_coroa_silabas",
            name = "Coroa das Sílabas",
            category = AvatarCategory.ACESSORIO_CABECA,
            rarity = ItemRarity.EPICO,
            priceInPoints = 150,
            drawableResOrUrl = "avatar_head_syllable_crown",
            zIndexLayer = 50,
            requiredAchievementId = "ach_leitor_curioso"
        ),
        AvatarShopItem(
            id = "oculos_inventor",
            name = "Óculos de Inventor",
            category = AvatarCategory.OCULOS,
            rarity = ItemRarity.RARO,
            priceInPoints = 70,
            drawableResOrUrl = "avatar_glasses_inventor",
            zIndexLayer = 30
        ),
        AvatarShopItem(
            id = "calcado_nuvem",
            name = "Tênis Passo Leve",
            category = AvatarCategory.CALCADO,
            rarity = ItemRarity.COMUM,
            priceInPoints = 0,
            drawableResOrUrl = "avatar_shoes_cloud",
            zIndexLayer = 20
        ),
        AvatarShopItem(
            id = "calcado_foguete",
            name = "Botas Foguete",
            category = AvatarCategory.CALCADO,
            rarity = ItemRarity.EPICO,
            priceInPoints = 130,
            drawableResOrUrl = "avatar_shoes_rocket",
            zIndexLayer = 20
        ),
        AvatarShopItem(
            id = "cenario_jardim",
            name = "Jardim Encantado",
            category = AvatarCategory.CENARIO,
            rarity = ItemRarity.COMUM,
            priceInPoints = 0,
            drawableResOrUrl = "avatar_bg_garden",
            zIndexLayer = 0
        ),
        AvatarShopItem(
            id = "cenario_galaxia",
            name = "Observatório das Estrelas",
            category = AvatarCategory.CENARIO,
            rarity = ItemRarity.LENDARIO,
            priceInPoints = 200,
            drawableResOrUrl = "avatar_bg_galaxy",
            zIndexLayer = 0
        ),
        AvatarShopItem(
            id = "pet_corujinha",
            name = "Corujinha Sábia",
            category = AvatarCategory.PET,
            rarity = ItemRarity.EPICO,
            priceInPoints = 160,
            drawableResOrUrl = "avatar_pet_owl",
            zIndexLayer = 60
        ),
        AvatarShopItem(
            id = "pet_robo_amigo",
            name = "Mini Robô Cintilante",
            category = AvatarCategory.PET,
            rarity = ItemRarity.LENDARIO,
            priceInPoints = 250,
            drawableResOrUrl = "avatar_pet_mini_bot",
            zIndexLayer = 60,
            requiredAchievementId = "ach_explorador_constante"
        )
    )

    val achievements: List<AchievementProgress> = listOf(
        AchievementProgress(
            id = "ach_primeira_descoberta",
            title = "Primeira Descoberta",
            description = "Conclua sua primeira atividade educativa com alegria.",
            rewardPoints = 50,
            currentProgress = 0,
            maxProgress = 1,
            isCompleted = false,
            isClaimed = false,
            iconName = "star"
        ),
        AchievementProgress(
            id = "ach_leitor_curioso",
            title = "Leitor Curioso",
            description = "Complete 5 jogos de Português ou Contos.",
            rewardPoints = 100,
            currentProgress = 0,
            maxProgress = 5,
            isCompleted = false,
            isClaimed = false,
            iconName = "menu_book"
        ),
        AchievementProgress(
            id = "ach_mestre_numeros",
            title = "Mestre dos Números",
            description = "Acerte 20 desafios nos jogos de Matemática.",
            rewardPoints = 120,
            currentProgress = 0,
            maxProgress = 20,
            isCompleted = false,
            isClaimed = false,
            iconName = "calculate"
        ),
        AchievementProgress(
            id = "ach_explorador_constante",
            title = "Explorador Constante",
            description = "Brinque e aprenda por 3 dias seguidos.",
            rewardPoints = 150,
            currentProgress = 0,
            maxProgress = 3,
            isCompleted = false,
            isClaimed = false,
            iconName = "emoji_events"
        )
    )
}
