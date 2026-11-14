package com.example.apptcc.ai

import com.example.apptcc.ui.game.GameApi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

interface ParentInsightsRepository {
    suspend fun requestInsights(
        bearerToken: String,
        request: ParentInsightsRequest
    ): Result<ParentInsightsDataDto>
}

class DefaultParentInsightsRepository(
    private val apiService: AiFeedbackApiService = AiFeedbackNetworkModule.apiService,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val tokenRefresher: suspend (String?) -> String? = GameApi::refreshAccessToken
) : ParentInsightsRepository {

    override suspend fun requestInsights(
        bearerToken: String,
        request: ParentInsightsRequest
    ): Result<ParentInsightsDataDto> =
        executeAiRequest(
            label = "parent-insights",
            bearerToken = bearerToken,
            ioDispatcher = ioDispatcher,
            tokenRefresher = tokenRefresher,
            messages = ParentMessages,
            call = { header -> apiService.fetchParentInsights(header, request) },
            extractSuccess = { payload -> payload?.takeIf { it.success }?.data },
            extractError = { payload -> payload?.error }
        )

    private companion object {
        val ParentMessages = AiRequestMessages(
            badRequestFallback = "Dados insuficientes para gerar o relatório desta semana.",
            unauthorizedMessage = "Sua sessão expirou. Entre novamente para gerar a análise.",
            forbiddenMessage = "Você não tem permissão para acessar os dados deste perfil.",
            notFoundMessage = "Perfil da criança não encontrado.",
            rateLimitMessage = "Muitas solicitações em sequência. Aguarde alguns segundos e tente novamente.",
            serverErrorFallback = "A Cindy está indisponível no momento. Tente novamente em instantes.",
            timeoutMessage = "A Cindy está iniciando ou analisando muitos dados. Toque em tentar novamente.",
            genericErrorFallback = "Não foi possível gerar o relatório pedagógico agora."
        )
    }
}
