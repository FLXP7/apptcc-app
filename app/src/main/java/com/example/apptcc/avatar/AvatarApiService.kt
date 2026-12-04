package com.example.apptcc.avatar

import androidx.compose.runtime.Immutable
import com.example.apptcc.ai.AiApiErrorDto
import com.example.apptcc.ai.AiFeedbackNetworkModule
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface AvatarApiService {
    @GET("api/avatar/state/{alunoId}")
    suspend fun fetchConsolidatedAvatarState(
        @Header("Authorization") authorization: String,
        @Path("alunoId") alunoId: String
    ): Response<AvatarStateApiResponse>

    @POST("api/avatar/shop/buy")
    suspend fun purchaseAvatarItem(
        @Header("Authorization") authorization: String,
        @Body request: PurchaseAvatarItemRequest
    ): Response<AvatarMutationApiResponse>

    @PUT("api/avatar/equip")
    suspend fun equipAvatarItem(
        @Header("Authorization") authorization: String,
        @Body request: EquipAvatarItemRequest
    ): Response<AvatarMutationApiResponse>

    @POST("api/avatar/achievements/claim")
    suspend fun claimAchievementReward(
        @Header("Authorization") authorization: String,
        @Body request: ClaimAchievementRequest
    ): Response<ClaimAchievementApiResponse>

    @POST("api/games/complete-match")
    suspend fun completeGameMatch(
        @Header("Authorization") authorization: String,
        @Body request: CompleteMatchApiRequest
    ): Response<CompleteMatchApiResponse>
}

object AvatarNetworkModule {
    val apiService: AvatarApiService by lazy {
        val contentType = "application/json".toMediaType()
        Retrofit.Builder()
            .baseUrl(AiFeedbackNetworkModule.apiBaseUrl)
            .client(AiFeedbackNetworkModule.httpClient)
            .addConverterFactory(AiFeedbackNetworkModule.json.asConverterFactory(contentType))
            .build()
            .create(AvatarApiService::class.java)
    }
}

@Immutable
@Serializable
data class AvatarShopItemDto(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("category") val category: String,
    @SerialName("rarity") val rarity: String = "COMUM",
    @SerialName("priceInPoints") val priceInPoints: Int = 0,
    @SerialName("drawableResOrUrl") val drawableResOrUrl: String = "",
    @SerialName("zIndexLayer") val zIndexLayer: Int? = null,
    @SerialName("requiredAchievementId") val requiredAchievementId: String? = null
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
            requiredAchievementId = requiredAchievementId?.trim()?.takeIf { it.isNotEmpty() }
        )
    }
}

@Immutable
@Serializable
data class AchievementProgressDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("description") val description: String = "",
    @SerialName("rewardPoints") val rewardPoints: Int = 0,
    @SerialName("currentProgress") val currentProgress: Int = 0,
    @SerialName("maxProgress") val maxProgress: Int = 1,
    @SerialName("isCompleted") val isCompleted: Boolean = false,
    @SerialName("isClaimed") val isClaimed: Boolean = false,
    @SerialName("iconName") val iconName: String = "star"
) {
    fun toDomainOrNull(): AchievementProgress? {
        if (id.isBlank() || title.isBlank()) return null
        val safeMax = maxProgress.coerceAtLeast(1)
        val safeCurrent = currentProgress.coerceAtLeast(0)
        val completed = isCompleted || safeCurrent >= safeMax
        return AchievementProgress(
            id = id.trim(),
            title = title.trim(),
            description = description.trim(),
            rewardPoints = rewardPoints.coerceAtLeast(0),
            currentProgress = safeCurrent,
            maxProgress = safeMax,
            isCompleted = completed,
            isClaimed = isClaimed,
            iconName = iconName.trim().ifEmpty { "star" }
        )
    }
}

@Immutable
@Serializable
data class ConsolidatedAvatarStateDto(
    @SerialName("alunoId") val alunoId: String = "",
    @SerialName("childId") val childId: String = "",
    @SerialName("achievementPointsBalance") val achievementPointsBalance: Int = 0,
    @SerialName("unlockedItemIds") val unlockedItemIds: List<String> = emptyList(),
    @SerialName("equippedItemsByCategory") val equippedItemsByCategory: Map<String, String> = emptyMap(),
    @SerialName("shopCatalog") val shopCatalog: List<AvatarShopItemDto> = emptyList(),
    @SerialName("achievements") val achievements: List<AchievementProgressDto> = emptyList()
) {
    fun toDomain(fallbackChildId: String): ConsolidatedAvatarState {
        val mappedCatalog = shopCatalog.mapNotNull { it.toDomainOrNull() }
        val mappedAchievements = achievements.mapNotNull { it.toDomainOrNull() }
        val mappedEquipped = parseEquippedMap(equippedItemsByCategory)
        val mappedUnlocked = unlockedItemIds
            .mapNotNull { id -> id.trim().takeIf { it.isNotEmpty() } }
            .toSet()
        val resolvedId = alunoId.trim().ifEmpty { childId.trim().ifEmpty { fallbackChildId } }
        return ConsolidatedAvatarState(
            childId = resolvedId,
            achievementPointsBalance = achievementPointsBalance.coerceAtLeast(0),
            unlockedItemIds = mappedUnlocked + mappedEquipped.values,
            equippedItemsByCategory = mappedEquipped,
            shopCatalog = mappedCatalog,
            achievements = mappedAchievements
        )
    }
}

@Immutable
@Serializable
data class AvatarStateApiResponse(
    @SerialName("success") val success: Boolean = false,
    @SerialName("message") val message: String? = null,
    @SerialName("data") val data: ConsolidatedAvatarStateDto? = null,
    @SerialName("error") val error: AiApiErrorDto? = null
)

@Immutable
@Serializable
data class PurchaseAvatarItemRequest(
    @SerialName("alunoId") val alunoId: String,
    @SerialName("itemId") val itemId: String,
    @SerialName("category") val category: String = "",
    @SerialName("equipImmediately") val equipImmediately: Boolean = true
)

@Immutable
@Serializable
data class EquipAvatarItemRequest(
    @SerialName("alunoId") val alunoId: String,
    @SerialName("equippedItemsByCategory") val equippedItemsByCategory: Map<String, String>
)

@Immutable
@Serializable
data class ClaimAchievementRequest(
    @SerialName("alunoId") val alunoId: String,
    @SerialName("achievementId") val achievementId: String
)

@Immutable
@Serializable
data class CindyCelebrationPayloadDto(
    @SerialName("trigger") val trigger: String = "",
    @SerialName("text") val text: String = "",
    @SerialName("audioHash") val audioHash: String = ""
) {
    fun toDomainOrNull(): ServerCindyCelebration? {
        if (text.isBlank() || audioHash.isBlank()) return null
        return ServerCindyCelebration(
            trigger = trigger.trim(),
            text = text.trim(),
            audioHash = audioHash.trim().lowercase()
        )
    }
}

@Immutable
@Serializable
data class AvatarMutationDataDto(
    @SerialName("achievementPointsBalance") val achievementPointsBalance: Int? = null,
    @SerialName("unlockedItemIds") val unlockedItemIds: List<String>? = null,
    @SerialName("equippedItemsByCategory") val equippedItemsByCategory: Map<String, String>? = null,
    @SerialName("cindyCelebration") val cindyCelebration: CindyCelebrationPayloadDto? = null
) {
    fun toDomain(): AvatarMutationResult = AvatarMutationResult(
        achievementPointsBalance = achievementPointsBalance?.coerceAtLeast(0),
        unlockedItemIds = unlockedItemIds
            ?.mapNotNull { id -> id.trim().takeIf { it.isNotEmpty() } }
            ?.toSet(),
        equippedItemsByCategory = equippedItemsByCategory?.let(::parseEquippedMap),
        cindyCelebration = cindyCelebration?.toDomainOrNull()
    )
}

@Immutable
@Serializable
data class AvatarMutationApiResponse(
    @SerialName("success") val success: Boolean = false,
    @SerialName("message") val message: String? = null,
    @SerialName("data") val data: AvatarMutationDataDto? = null,
    @SerialName("error") val error: AiApiErrorDto? = null
)

@Immutable
@Serializable
data class ClaimAchievementDataDto(
    @SerialName("achievementId") val achievementId: String = "",
    @SerialName("rewardPointsAwarded") val rewardPointsAwarded: Int? = null,
    @SerialName("achievementPointsBalance") val achievementPointsBalance: Int? = null,
    @SerialName("achievement") val achievement: AchievementProgressDto? = null,
    @SerialName("cindyCelebration") val cindyCelebration: CindyCelebrationPayloadDto? = null
) {
    fun toDomain(fallbackAchievementId: String): ClaimAchievementResult = ClaimAchievementResult(
        achievementId = achievementId.trim().ifEmpty { fallbackAchievementId },
        rewardPointsAwarded = rewardPointsAwarded?.coerceAtLeast(0),
        achievementPointsBalance = achievementPointsBalance?.coerceAtLeast(0),
        updatedAchievement = achievement?.toDomainOrNull(),
        cindyCelebration = cindyCelebration?.toDomainOrNull()
    )
}

@Immutable
@Serializable
data class ClaimAchievementApiResponse(
    @SerialName("success") val success: Boolean = false,
    @SerialName("message") val message: String? = null,
    @SerialName("data") val data: ClaimAchievementDataDto? = null,
    @SerialName("error") val error: AiApiErrorDto? = null
)

@Immutable
@Serializable
data class CompleteMatchApiRequest(
    @SerialName("alunoId") val alunoId: String,
    @SerialName("subject") val subject: String,
    @SerialName("gameTag") val gameTag: String,
    @SerialName("starsEarned") val starsEarned: Int,
    @SerialName("correctAnswersCount") val correctAnswersCount: Int,
    @SerialName("fastBonusAnswersCount") val fastBonusAnswersCount: Int = 0,
    @SerialName("mistakesCount") val mistakesCount: Int,
    @SerialName("durationSeconds") val durationSeconds: Int
)

@Immutable
@Serializable
data class MatchPointsEarnedDto(
    @SerialName("base") val base: Int = 15,
    @SerialName("threeStarsBonus") val threeStarsBonus: Int = 0,
    @SerialName("streakBonus") val streakBonus: Int = 0,
    @SerialName("totalAdded") val totalAdded: Int = 15
)

@Immutable
@Serializable
data class NewlyUnlockedAchievementDto(
    @SerialName("id") val id: String = "",
    @SerialName("achievementId") val achievementId: String = "",
    @SerialName("title") val title: String = "",
    @SerialName("rewardPoints") val rewardPoints: Int = 0,
    @SerialName("unlocksItemHint") val unlocksItemHint: String? = null
)

@Immutable
@Serializable
data class CompleteMatchDataDto(
    @SerialName("matchPointsEarned") val matchPointsEarned: MatchPointsEarnedDto = MatchPointsEarnedDto(),
    @SerialName("newAchievementPointsBalance") val newAchievementPointsBalance: Int = 0,
    @SerialName("currentStreakDays") val currentStreakDays: Int = 1,
    @SerialName("newlyUnlockedAchievements") val newlyUnlockedAchievements: List<NewlyUnlockedAchievementDto> = emptyList(),
    @SerialName("updatedAchievementsProgress") val updatedAchievementsProgress: List<AchievementProgressDto> = emptyList()
)

@Immutable
@Serializable
data class CompleteMatchApiResponse(
    @SerialName("success") val success: Boolean = false,
    @SerialName("message") val message: String? = null,
    @SerialName("data") val data: CompleteMatchDataDto? = null,
    @SerialName("error") val error: AiApiErrorDto? = null
)

internal fun parseEquippedMap(raw: Map<String, String>): Map<AvatarCategory, String> =
    buildMap {
        raw.forEach { (rawCategory, rawItemId) ->
            val category = AvatarCategory.fromRaw(rawCategory)
            val cleanItemId = rawItemId.trim()
            if (category != null && cleanItemId.isNotEmpty()) {
                put(category, cleanItemId)
            }
        }
    }
