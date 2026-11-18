package com.example.apptcc.ai

import android.util.Log
import com.example.apptcc.ui.game.GameApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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

    suspend fun fetchAudioByHash(
        bearerToken: String,
        audioHash: String
    ): Result<String> = Result.failure(UnsupportedOperationException("Recuperação de áudio não suportada."))
}

internal data class AiRequestMessages(
    val badRequestFallback: String,
    val unauthorizedMessage: String,
    val forbiddenMessage: String,
    val notFoundMessage: String,
    val rateLimitMessage: String,
    val serverErrorFallback: String,
    val timeoutMessage: String,
    val genericErrorFallback: String
)

internal fun logCindyDebug(message: String) {
    runCatching { Log.d("CindyAI", message) }
}

class DefaultEducationalFeedbackRepository(
    private val apiService: AiFeedbackApiService = AiFeedbackNetworkModule.apiService,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val tokenRefresher: suspend (String?) -> String? = GameApi::refreshAccessToken
) : EducationalFeedbackRepository {

    override suspend fun requestFeedback(
        bearerToken: String,
        request: EducationalFeedbackRequest
    ): Result<EducationalFeedbackDataDto> =
        executeAiRequest(
            label = "feedback",
            bearerToken = bearerToken,
            ioDispatcher = ioDispatcher,
            tokenRefresher = tokenRefresher,
            messages = ChildMessages,
            call = { header ->
                val enrichedRequest = if (request.cachedAudioHashes.isNotEmpty()) {
                    request
                } else {
                    request.copy(cachedAudioHashes = readCachedHashesFromStore())
                }
                apiService.fetchEducationalFeedback(header, enrichedRequest)
            },
            extractSuccess = ::extractUnifiedFeedbackData,
            extractError = { payload -> payload?.error }
        )

    override suspend fun requestTip(
        bearerToken: String,
        request: CindyTipRequest
    ): Result<EducationalFeedbackDataDto> =
        executeAiRequest(
            label = "dica",
            bearerToken = bearerToken,
            ioDispatcher = ioDispatcher,
            tokenRefresher = tokenRefresher,
            messages = ChildMessages,
            call = { header ->
                val enrichedRequest = if (request.cachedAudioHashes.isNotEmpty()) {
                    request
                } else {
                    request.copy(cachedAudioHashes = readCachedHashesFromStore())
                }
                apiService.fetchCindyTip(header, enrichedRequest)
            },
            extractSuccess = ::extractUnifiedFeedbackData,
            extractError = { payload -> payload?.error }
        )

    override suspend fun fetchAudioByHash(
        bearerToken: String,
        audioHash: String
    ): Result<String> =
        executeAiRequest(
            label = "audio-recovery",
            bearerToken = bearerToken,
            ioDispatcher = ioDispatcher,
            tokenRefresher = tokenRefresher,
            messages = ChildMessages,
            call = { header -> apiService.fetchCachedAudioByHash(header, audioHash) },
            extractSuccess = { payload ->
                payload?.takeIf { it.success }?.let { body ->
                    body.audioBase64?.takeIf { it.isNotBlank() }
                        ?: body.data?.audioBase64?.takeIf { it.isNotBlank() }
                }
            },
            extractError = { payload -> payload?.error }
        )

    private fun readCachedHashesFromStore(): List<String> =
        CindyLocalAudioCacheStore.readCachedHashes()

    private fun extractUnifiedFeedbackData(
        payload: EducationalFeedbackResponse?
    ): EducationalFeedbackDataDto? {
        val data = payload?.takeIf { it.success }?.data ?: return null
        val resolvedAudio = listOf(
            data.feedback.audioBase64,
            data.audioBase64,
            payload.audioBase64
        ).firstOrNull { !it.isNullOrBlank() }
        val resolvedHash = listOf(
            data.feedback.audioHash,
            data.audioHash,
            payload.audioHash
        ).firstOrNull { !it.isNullOrBlank() }
        val resolvedFromCache =
            data.feedback.fromAudioCache || data.fromAudioCache || payload.fromAudioCache
        val resolvedClientCacheHit =
            data.feedback.clientCacheHit || data.clientCacheHit || payload.clientCacheHit
        return data.copy(
            audioHash = resolvedHash,
            fromAudioCache = resolvedFromCache,
            clientCacheHit = resolvedClientCacheHit,
            audioBase64 = resolvedAudio,
            feedback = data.feedback.copy(
                audioHash = resolvedHash,
                fromAudioCache = resolvedFromCache,
                clientCacheHit = resolvedClientCacheHit,
                audioBase64 = resolvedAudio
            )
        )
    }

    private companion object {
        val ChildMessages = AiRequestMessages(
            badRequestFallback = "Os dados da atividade estão incompletos.",
            unauthorizedMessage = "Sua sessão expirou. Entre novamente para ouvir a Cindy.",
            forbiddenMessage = "A Cindy só pode falar sobre os perfis da sua família.",
            notFoundMessage = "Perfil não encontrado para gerar a conquista.",
            rateLimitMessage = "Muitas conquistas seguidas! Aguarde alguns segundos e tente novamente.",
            serverErrorFallback = "A Cindy está descansando. Tente novamente em instantes.",
            timeoutMessage = "A Cindy estava acordando. Toque em tentar novamente para ver sua conquista!",
            genericErrorFallback = "Não foi possível gerar sua dica mágica agora."
        )
    }
}

internal suspend fun <Res, Data> executeAiRequest(
    label: String,
    bearerToken: String,
    ioDispatcher: CoroutineDispatcher,
    tokenRefresher: suspend (String?) -> String?,
    messages: AiRequestMessages,
    call: suspend (String) -> Response<Res>,
    extractSuccess: (Res?) -> Data?,
    extractError: (Res?) -> AiApiErrorDto?
): Result<Data> = withContext(ioDispatcher) {
    try {
        val initialRawToken = bearerToken.removePrefix("Bearer ").trim()
        val effectiveToken = initialRawToken.ifBlank {
            tokenRefresher(null)?.removePrefix("Bearer ")?.trim().orEmpty()
        }
        if (effectiveToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException(messages.unauthorizedMessage))
        }

        var response = call("Bearer $effectiveToken")
        if (response.code() == 401) {
            val refreshed = tokenRefresher(effectiveToken)?.removePrefix("Bearer ")?.trim()
            if (!refreshed.isNullOrBlank()) {
                response = call("Bearer $refreshed")
            }
        }

        val payload = response.body()
        val successData = if (response.isSuccessful) extractSuccess(payload) else null
        logCindyDebug("resposta $label HTTP ${response.code()} sucesso=${successData != null}")

        if (successData != null) {
            Result.success(successData)
        } else {
            val serverMessage = extractError(payload)?.message?.takeIf { it.isNotBlank() }
                ?: runCatching { response.errorBody()?.string() }.getOrNull()
                    ?.let(::parseAiErrorMessage)
            Result.failure(IllegalStateException(resolveAiErrorMessage(response.code(), serverMessage, messages)))
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (timeout: SocketTimeoutException) {
        logCindyDebug("timeout na resposta $label")
        Result.failure(IOException(messages.timeoutMessage, timeout))
    } catch (networkError: IOException) {
        logCindyDebug("falha de rede na resposta $label: ${networkError.message}")
        Result.failure(
            IOException(
                "Sem conexão no momento. Verifique a internet e tente novamente.",
                networkError
            )
        )
    } catch (unexpected: Exception) {
        logCindyDebug("erro inesperado na resposta $label: ${unexpected.message}")
        Result.failure(
            IllegalStateException(
                unexpected.message ?: messages.genericErrorFallback,
                unexpected
            )
        )
    }
}

internal fun parseAiErrorMessage(rawBody: String?): String? {
    val trimmed = rawBody?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return runCatching {
        val obj = AiFeedbackNetworkModule.json.parseToJsonElement(trimmed).jsonObject
        obj["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: obj["message"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
    }.getOrNull()
}

private fun resolveAiErrorMessage(
    statusCode: Int,
    serverMessage: String?,
    messages: AiRequestMessages
): String = when (statusCode) {
    400 -> serverMessage ?: messages.badRequestFallback
    401 -> messages.unauthorizedMessage
    403 -> messages.forbiddenMessage
    404 -> messages.notFoundMessage
    429 -> messages.rateLimitMessage
    in 500..599 -> serverMessage ?: messages.serverErrorFallback
    else -> serverMessage ?: messages.genericErrorFallback
}
