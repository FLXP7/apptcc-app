package com.example.apptcc.avatar

import androidx.compose.runtime.Stable
import com.example.apptcc.ai.AiApiErrorDto
import com.example.apptcc.ai.AiRequestMessages
import com.example.apptcc.ai.executeAiRequest
import com.example.apptcc.ui.game.GameApi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@Stable
interface AvatarRepository {
    suspend fun fetchConsolidatedState(
        bearerToken: String,
        childId: String
    ): Result<ConsolidatedAvatarState>

    suspend fun purchaseItem(
        bearerToken: String,
        request: PurchaseAvatarItemRequest
    ): Result<AvatarMutationResult>

    suspend fun equipItem(
        bearerToken: String,
        request: EquipAvatarItemRequest
    ): Result<AvatarMutationResult>

    suspend fun claimAchievementReward(
        bearerToken: String,
        request: ClaimAchievementRequest
    ): Result<ClaimAchievementResult>

    suspend fun completeMatch(
        bearerToken: String,
        request: CompleteMatchApiRequest
    ): Result<CompleteMatchDataDto> =
        Result.failure(UnsupportedOperationException("Sincronização de partida não configurada."))
}

@Stable
class DefaultAvatarRepository(
    private val apiService: AvatarApiService = AvatarNetworkModule.apiService,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val tokenRefresher: suspend (String?) -> String? = GameApi::refreshAccessToken
) : AvatarRepository {

    override suspend fun fetchConsolidatedState(
        bearerToken: String,
        childId: String
    ): Result<ConsolidatedAvatarState> {
        val cleanChildId = childId.trim()
        if (cleanChildId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Selecione o perfil da criança para abrir o avatar."))
        }
        return executeAiRequest(
            label = "avatar-state",
            bearerToken = bearerToken,
            ioDispatcher = ioDispatcher,
            tokenRefresher = tokenRefresher,
            messages = AvatarMessages,
            call = { header -> apiService.fetchConsolidatedAvatarState(header, cleanChildId) },
            extractSuccess = { payload ->
                payload?.takeIf { it.success }?.data?.toDomain(cleanChildId)
            },
            extractError = { payload -> resolveEnvelopeError(payload?.error, payload?.message) }
        )
    }

    override suspend fun purchaseItem(
        bearerToken: String,
        request: PurchaseAvatarItemRequest
    ): Result<AvatarMutationResult> {
        val cleanAlunoId = request.alunoId.trim()
        if (cleanAlunoId.isEmpty() || request.itemId.isBlank()) {
            return Result.failure(IllegalArgumentException("Dados da compra de avatar inválidos."))
        }
        val normalizedRequest = request.copy(
            alunoId = cleanAlunoId,
            itemId = request.itemId.trim(),
            category = request.category.trim().uppercase()
        )
        return executeAiRequest(
            label = "avatar-purchase",
            bearerToken = bearerToken,
            ioDispatcher = ioDispatcher,
            tokenRefresher = tokenRefresher,
            messages = AvatarMessages,
            call = { header -> apiService.purchaseAvatarItem(header, normalizedRequest) },
            extractSuccess = { payload ->
                if (payload?.success == true) {
                    payload.data?.toDomain() ?: AvatarMutationResult()
                } else {
                    null
                }
            },
            extractError = { payload -> resolveEnvelopeError(payload?.error, payload?.message) }
        )
    }

    override suspend fun equipItem(
        bearerToken: String,
        request: EquipAvatarItemRequest
    ): Result<AvatarMutationResult> {
        val cleanAlunoId = request.alunoId.trim()
        if (cleanAlunoId.isEmpty() || request.equippedItemsByCategory.isEmpty()) {
            return Result.failure(IllegalArgumentException("Dados de equipamento inválidos."))
        }
        val normalizedEquipped = buildMap {
            request.equippedItemsByCategory.forEach { (cat, itemId) ->
                val cleanCat = cat.trim().uppercase()
                val cleanItem = itemId.trim()
                if (cleanCat.isNotEmpty() && cleanItem.isNotEmpty()) {
                    put(cleanCat, cleanItem)
                }
            }
        }
        if (normalizedEquipped.isEmpty()) {
            return Result.failure(IllegalArgumentException("Dados de equipamento inválidos."))
        }
        val normalizedRequest = EquipAvatarItemRequest(
            alunoId = cleanAlunoId,
            equippedItemsByCategory = normalizedEquipped
        )
        return executeAiRequest(
            label = "avatar-equip",
            bearerToken = bearerToken,
            ioDispatcher = ioDispatcher,
            tokenRefresher = tokenRefresher,
            messages = AvatarMessages,
            call = { header -> apiService.equipAvatarItem(header, normalizedRequest) },
            extractSuccess = { payload ->
                if (payload?.success == true) {
                    payload.data?.toDomain() ?: AvatarMutationResult()
                } else {
                    null
                }
            },
            extractError = { payload -> resolveEnvelopeError(payload?.error, payload?.message) }
        )
    }

    override suspend fun claimAchievementReward(
        bearerToken: String,
        request: ClaimAchievementRequest
    ): Result<ClaimAchievementResult> {
        val cleanAlunoId = request.alunoId.trim()
        val cleanAchievementId = request.achievementId.trim()
        if (cleanAlunoId.isEmpty() || cleanAchievementId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Dados da conquista inválidos."))
        }
        val normalizedRequest = ClaimAchievementRequest(
            alunoId = cleanAlunoId,
            achievementId = cleanAchievementId
        )
        return executeAiRequest(
            label = "avatar-claim-achievement",
            bearerToken = bearerToken,
            ioDispatcher = ioDispatcher,
            tokenRefresher = tokenRefresher,
            messages = AvatarMessages,
            call = { header -> apiService.claimAchievementReward(header, normalizedRequest) },
            extractSuccess = { payload ->
                if (payload?.success == true) {
                    payload.data?.toDomain(cleanAchievementId)
                        ?: ClaimAchievementResult(achievementId = cleanAchievementId)
                } else {
                    null
                }
            },
            extractError = { payload -> resolveEnvelopeError(payload?.error, payload?.message) }
        )
    }

    override suspend fun completeMatch(
        bearerToken: String,
        request: CompleteMatchApiRequest
    ): Result<CompleteMatchDataDto> {
        val cleanAlunoId = request.alunoId.trim()
        if (cleanAlunoId.isEmpty() || request.gameTag.isBlank()) {
            return Result.failure(IllegalArgumentException("Dados da partida inválidos."))
        }
        val normalized = request.copy(
            alunoId = cleanAlunoId,
            subject = request.subject.trim(),
            gameTag = request.gameTag.trim().uppercase()
        )
        return executeAiRequest(
            label = "games-complete-match",
            bearerToken = bearerToken,
            ioDispatcher = ioDispatcher,
            tokenRefresher = tokenRefresher,
            messages = AvatarMessages,
            call = { header -> apiService.completeGameMatch(header, normalized) },
            extractSuccess = { payload ->
                payload?.takeIf { it.success }?.data
            },
            extractError = { payload -> resolveEnvelopeError(payload?.error, payload?.message) }
        )
    }

    private fun resolveEnvelopeError(
        error: AiApiErrorDto?,
        fallbackMessage: String?
    ): AiApiErrorDto? {
        if (error != null && error.message.isNotBlank()) return error
        val message = fallbackMessage?.trim()?.takeIf { it.isNotEmpty() } ?: return error
        return AiApiErrorDto(code = error?.code.orEmpty(), message = message)
    }

    private companion object {
        val AvatarMessages = AiRequestMessages(
            badRequestFallback = "Não foi possível concluir esta ação no seu avatar.",
            unauthorizedMessage = "Sua sessão expirou. Entre novamente para personalizar seu avatar.",
            forbiddenMessage = "Você só pode personalizar o avatar dos perfis da sua família.",
            notFoundMessage = "Item ou perfil da criança não encontrado.",
            rateLimitMessage = "Muitas trocas rápidas! Aguarde alguns instantes e tente de novo.",
            serverErrorFallback = "A lojinha do avatar está descansando agora. Tente em instantes.",
            timeoutMessage = "A conexão demorou um pouquinho. Tente novamente para sincronizar seu avatar.",
            genericErrorFallback = "Não foi possível sincronizar seu avatar agora."
        )
    }
}
