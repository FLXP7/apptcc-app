package com.example.apptcc.ai

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

interface EducationalFeedbackRepository {
    suspend fun requestFeedback(
        bearerToken: String,
        request: EducationalFeedbackRequest
    ): Result<EducationalFeedbackDataDto>

    suspend fun requestTip(
        bearerToken: String,
        request: CindyTipRequest
    ): Result<EducationalFeedbackDataDto>
}

class DefaultEducationalFeedbackRepository(
    private val apiService: AiFeedbackApiService = AiFeedbackNetworkModule.apiService,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : EducationalFeedbackRepository {

    override suspend fun requestFeedback(
        bearerToken: String,
        request: EducationalFeedbackRequest
    ): Result<EducationalFeedbackDataDto> =
        execute("feedback", bearerToken) { header ->
            apiService.fetchEducationalFeedback(header, request)
        }

    override suspend fun requestTip(
        bearerToken: String,
        request: CindyTipRequest
    ): Result<EducationalFeedbackDataDto> =
        execute("dica", bearerToken) { header -> apiService.fetchCindyTip(header, request) }

    private suspend fun execute(
        label: String,
        bearerToken: String,
        call: suspend (String) -> Response<EducationalFeedbackResponse>
    ): Result<EducationalFeedbackDataDto> = withContext(ioDispatcher) {
        try {
            val header = if (bearerToken.startsWith("Bearer ")) {
                bearerToken
            } else {
                "Bearer $bearerToken"
            }
            val response = call(header)
            val payload = response.body()

            Log.d(
                "CindyAI",
                "resposta $label HTTP ${response.code()} sucesso=${payload?.success} " +
                    "emotion=${payload?.data?.feedback?.emotionState ?: "-"}"
            )

            if (response.isSuccessful && payload?.success == true && payload.data != null) {
                Result.success(payload.data)
            } else {
                Result.failure(IllegalStateException(resolveErrorMessage(response.code(), payload)))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (timeout: SocketTimeoutException) {
            Log.d("CindyAI", "timeout na resposta $label")
            Result.failure(
                IOException(
                    "A Cindy estava acordando. Toque em tentar novamente para ver sua conquista!",
                    timeout
                )
            )
        } catch (networkError: IOException) {
            Log.d("CindyAI", "falha de rede na resposta $label: ${networkError.message}")
            Result.failure(
                IOException(
                    "Sem conexão no momento. Verifique a internet e tente novamente.",
                    networkError
                )
            )
        } catch (unexpected: Exception) {
            Log.d("CindyAI", "erro inesperado na resposta $label: ${unexpected.message}")
            Result.failure(
                IllegalStateException(
                    unexpected.message ?: "Ocorreu um erro ao carregar o feedback.",
                    unexpected
                )
            )
        }
    }

    private fun resolveErrorMessage(
        statusCode: Int,
        payload: EducationalFeedbackResponse?
    ): String = when (statusCode) {
        400 -> payload?.error?.message ?: "Os dados da atividade estão incompletos."
        401 -> "Sua sessão expirou. Entre novamente para ouvir a Cindy."
        403 -> "A Cindy só pode falar sobre os perfis da sua família."
        404 -> "Perfil não encontrado para gerar a conquista."
        429 -> "Muitas conquistas seguidas! Aguarde alguns segundos e tente novamente."
        in 500..599 -> payload?.error?.message
            ?: "A Cindy está descansando. Tente novamente em instantes."
        else -> payload?.error?.message ?: "Não foi possível gerar sua dica mágica agora."
    }
}
