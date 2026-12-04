package com.example.apptcc.ai

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import com.example.apptcc.ui.game.GameApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicInteger

sealed interface CindyVoiceState {
    data object Idle : CindyVoiceState
    data object Loading : CindyVoiceState
    data object Playing : CindyVoiceState
    data class Error(val message: String) : CindyVoiceState
}

@Serializable
internal data class CindyTtsRequest(
    @SerialName("text") val text: String
)

internal fun interface CindySpeechFetcher {
    suspend fun fetchToFile(
        text: String,
        bearerToken: String?,
        destination: File,
        onCallCreated: (Call) -> Unit
    )
}

internal interface VoiceMediaHandle {
    fun prepareAndPlay(
        file: File,
        onReady: () -> Unit,
        onCompleted: () -> Unit,
        onError: () -> Unit
    )
    fun stopAndRelease()
}

internal fun interface VoiceMediaHandleFactory {
    fun create(onAudioFocusLost: () -> Unit): VoiceMediaHandle
}

private val TTS_TRANSIENT_HTTP_STATUS_CODES = setOf(502, 503, 504)

internal class OkHttpCindySpeechFetcher(
    private val client: OkHttpClient = AiFeedbackNetworkModule.httpClient,
    private val baseUrl: String = AiFeedbackNetworkModule.apiBaseUrl,
    private val tokenRefresher: suspend (String?) -> String? = GameApi::refreshAccessToken,
    private val retryDelayMs: Long = DEFAULT_TRANSIENT_RETRY_DELAY_MS
) : CindySpeechFetcher {

    private data class StreamDownloadOutcome(
        val statusCode: Int,
        val serverMessage: String? = null
    )

    override suspend fun fetchToFile(
        text: String,
        bearerToken: String?,
        destination: File,
        onCallCreated: (Call) -> Unit
    ) {
        val initialRawToken = bearerToken?.removePrefix("Bearer ")?.trim().orEmpty()
        var effectiveToken = initialRawToken.ifBlank {
            tokenRefresher(null)?.removePrefix("Bearer ")?.trim().orEmpty()
        }
        if (effectiveToken.isBlank()) {
            throw IllegalStateException("Sua sessão expirou. Entre novamente para ouvir a Cindy.")
        }

        val payloadJson = AiFeedbackNetworkModule.json.encodeToString(CindyTtsRequest(text))
        var tokenRefreshed = false
        var finalOutcome = StreamDownloadOutcome(0)

        for (attempt in 0..1) {
            var currentCall: Call? = null
            try {
                var outcome = executeStreamDownload(payloadJson, effectiveToken, destination) { call ->
                    currentCall = call
                    onCallCreated(call)
                }
                if (outcome.statusCode == 401 && !tokenRefreshed) {
                    tokenRefreshed = true
                    val refreshed = tokenRefresher(effectiveToken)?.removePrefix("Bearer ")?.trim()
                    if (!refreshed.isNullOrBlank()) {
                        effectiveToken = refreshed
                        outcome = executeStreamDownload(payloadJson, effectiveToken, destination) { call ->
                            currentCall = call
                            onCallCreated(call)
                        }
                    }
                }

                if (outcome.statusCode in TTS_TRANSIENT_HTTP_STATUS_CODES && attempt == 0) {
                    logCindyDebug("retry automático 1/1 em tts-cindy após HTTP ${outcome.statusCode}")
                    if (retryDelayMs > 0L) delay(retryDelayMs)
                    continue
                }

                finalOutcome = outcome
                break
            } catch (timeout: SocketTimeoutException) {
                if (currentCall?.isCanceled() == true || attempt > 0) {
                    throw timeout
                }
                logCindyDebug("retry automático 1/1 em tts-cindy após timeout")
                if (retryDelayMs > 0L) delay(retryDelayMs)
            }
        }

        if (finalOutcome.statusCode !in 200..299) {
            if (finalOutcome.statusCode != 401 && !finalOutcome.serverMessage.isNullOrBlank()) {
                throw IllegalStateException(finalOutcome.serverMessage)
            }
            throw IllegalStateException(resolveTtsHttpError(finalOutcome.statusCode))
        }
    }

    private fun executeStreamDownload(
        payloadJson: String,
        rawToken: String,
        destination: File,
        onCallCreated: (Call) -> Unit
    ): StreamDownloadOutcome {
        val request = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/api/tts/cindy")
            .header("Authorization", "Bearer $rawToken")
            .header("Accept", "audio/mpeg")
            .post(payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        val call = client.newCall(request)
        onCallCreated(call)
        call.execute().use { response ->
            val code = response.code
            if (!response.isSuccessful) {
                val serverMessage = runCatching { response.body?.string() }
                    .getOrNull()
                    ?.let(::parseAiErrorMessage)
                return StreamDownloadOutcome(statusCode = code, serverMessage = serverMessage)
            }

            val body = response.body ?: throw IOException("Resposta sem áudio da Cindy.")
            var totalBytes = 0L
            body.byteStream().use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        totalBytes += read
                    }
                    output.flush()
                }
            }
            if (totalBytes <= 0L) {
                throw IOException("O áudio recebido veio vazio.")
            }
            return StreamDownloadOutcome(statusCode = code)
        }
    }

    private fun resolveTtsHttpError(statusCode: Int): String = when (statusCode) {
        400 -> "Texto inválido para gerar a voz da Cindy."
        401 -> "Sua sessão expirou. Entre novamente para ouvir a Cindy."
        429 -> "Muitas falas seguidas! Aguarde alguns segundos e tente novamente."
        in 500..599 -> "A voz da Cindy está descansando agora. Tente novamente em instantes."
        else -> "Não foi possível carregar a voz da Cindy agora."
    }
}

internal class AndroidVoiceMediaHandle(
    context: Context,
    private val onAudioFocusLost: () -> Unit
) : VoiceMediaHandle {

    private val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            onAudioFocusLost()
        }
    }

    private val focusRequest = if (Build.VERSION.SDK_INT >= 26) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener(focusListener)
            .build()
    } else {
        null
    }

    private var player: MediaPlayer? = null
    private var released = false

    override fun prepareAndPlay(
        file: File,
        onReady: () -> Unit,
        onCompleted: () -> Unit,
        onError: () -> Unit
    ) {
        val mediaPlayer = MediaPlayer()
        player = mediaPlayer
        try {
            mediaPlayer.setAudioAttributes(attributes)
            mediaPlayer.setDataSource(file.absolutePath)
            mediaPlayer.setOnPreparedListener { mp ->
                if (released) {
                    runCatching { mp.release() }
                    return@setOnPreparedListener
                }
                requestFocus()
                mp.start()
                onReady()
            }
            mediaPlayer.setOnCompletionListener {
                stopAndRelease()
                onCompleted()
            }
            mediaPlayer.setOnErrorListener { _, _, _ ->
                stopAndRelease()
                onError()
                true
            }
            mediaPlayer.prepareAsync()
        } catch (_: Exception) {
            stopAndRelease()
            onError()
        }
    }

    override fun stopAndRelease() {
        released = true
        val current = player
        player = null
        if (current != null) {
            runCatching {
                if (current.isPlaying) {
                    current.stop()
                }
            }
            runCatching { current.reset() }
            runCatching { current.release() }
        }
        abandonFocus()
    }

    @Suppress("DEPRECATION")
    private fun requestFocus() {
        if (Build.VERSION.SDK_INT >= 26) {
            audioManager.requestAudioFocus(focusRequest!!)
        } else {
            audioManager.requestAudioFocus(
                focusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= 26) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            audioManager.abandonAudioFocus(focusListener)
        }
    }
}

class CindyVoicePlayer internal constructor(
    private val scope: CoroutineScope,
    private val fetcher: CindySpeechFetcher = OkHttpCindySpeechFetcher(),
    private val mediaHandleFactory: VoiceMediaHandleFactory? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main
) {
    private val _state = MutableStateFlow<CindyVoiceState>(CindyVoiceState.Idle)
    val state: StateFlow<CindyVoiceState> = _state.asStateFlow()

    private val playbackGeneration = AtomicInteger(0)
    private var activeJob: Job? = null
    private var activeCall: Call? = null
    private var activeMediaHandle: VoiceMediaHandle? = null
    private var activeTempFile: File? = null

    fun falar(context: Context, text: String, bearerToken: String?) {
        val appContext = context.applicationContext
        val factory = mediaHandleFactory ?: VoiceMediaHandleFactory { onFocusLost ->
            AndroidVoiceMediaHandle(appContext) {
                scope.launch(mainDispatcher) { onFocusLost() }
            }
        }
        falarEmDiretorio(
            cacheDir = appContext.cacheDir,
            text = text,
            bearerToken = bearerToken,
            handleFactory = factory
        )
    }

    internal fun falarEmDiretorio(
        cacheDir: File,
        text: String,
        bearerToken: String?,
        handleFactory: VoiceMediaHandleFactory? = mediaHandleFactory
    ) {
        val normalized = text.trim()
        if (normalized.isEmpty()) return

        parar()
        val generation = playbackGeneration.incrementAndGet()
        val factory = handleFactory ?: error("VoiceMediaHandleFactory obrigatoria")
        _state.value = CindyVoiceState.Loading

        activeJob = scope.launch(ioDispatcher) {
            var tempFile: File? = null
            try {
                if (!cacheDir.exists()) {
                    cacheDir.mkdirs()
                }
                tempFile = File.createTempFile("cindy_voice_", ".mp3", cacheDir)
                activeTempFile = tempFile

                fetcher.fetchToFile(
                    text = normalized,
                    bearerToken = bearerToken,
                    destination = tempFile,
                    onCallCreated = { call ->
                        activeCall = call
                        if (playbackGeneration.get() != generation) {
                            call.cancel()
                        }
                    }
                )

                if (playbackGeneration.get() != generation) {
                    deleteFileQuietly(tempFile)
                    return@launch
                }

                withContext(mainDispatcher) {
                    if (playbackGeneration.get() != generation) {
                        scheduleDeleteFile(tempFile)
                        return@withContext
                    }

                    val handle = factory.create {
                        if (playbackGeneration.get() == generation) {
                            parar()
                        }
                    }
                    activeMediaHandle = handle

                    val fileToPlay = tempFile
                    handle.prepareAndPlay(
                        file = fileToPlay,
                        onReady = {
                            if (playbackGeneration.get() == generation) {
                                _state.value = CindyVoiceState.Playing
                            }
                        },
                        onCompleted = {
                            clearPlaybackHandle(generation, handle, fileToPlay, CindyVoiceState.Idle)
                        },
                        onError = {
                            clearPlaybackHandle(
                                generation,
                                handle,
                                fileToPlay,
                                CindyVoiceState.Error("Não foi possível reproduzir o áudio da Cindy.")
                            )
                        }
                    )
                }
            } catch (cancelled: CancellationException) {
                deleteFileQuietly(tempFile)
                throw cancelled
            } catch (timeout: SocketTimeoutException) {
                deleteFileQuietly(tempFile)
                logCindyDebug("timeout ao baixar voz da Cindy: ${timeout.message}")
                if (playbackGeneration.get() == generation) {
                    withContext(mainDispatcher) {
                        if (playbackGeneration.get() == generation) {
                            _state.value = CindyVoiceState.Error("A voz da Cindy demorou para responder. Tente novamente.")
                        }
                    }
                }
            } catch (error: Exception) {
                deleteFileQuietly(tempFile)
                logCindyDebug("erro ao reproduzir voz da Cindy: ${error.message}")
                if (playbackGeneration.get() == generation) {
                    val message = if (error is IOException && error.message.isNullOrBlank()) {
                        "Sem conexão para baixar a voz da Cindy."
                    } else {
                        error.message ?: "Não foi possível reproduzir a voz da Cindy."
                    }
                    withContext(mainDispatcher) {
                        if (playbackGeneration.get() == generation) {
                            _state.value = CindyVoiceState.Error(message)
                        }
                    }
                }
            } finally {
                activeCall = null
            }
        }
    }

    fun parar() {
        playbackGeneration.incrementAndGet()
        activeJob?.cancel()
        activeJob = null

        val call = activeCall
        activeCall = null
        runCatching { call?.cancel() }

        val handle = activeMediaHandle
        activeMediaHandle = null
        if (handle != null) {
            val targetScope = if (scope.isActive) scope else CoroutineScope(mainDispatcher)
            targetScope.launch(mainDispatcher) {
                handle.stopAndRelease()
            }
        }

        val temp = activeTempFile
        activeTempFile = null
        if (temp != null) {
            scheduleDeleteFile(temp)
        }

        _state.value = CindyVoiceState.Idle
    }

    private fun clearPlaybackHandle(
        generation: Int,
        handle: VoiceMediaHandle,
        file: File,
        nextState: CindyVoiceState
    ) {
        if (activeMediaHandle === handle) {
            activeMediaHandle = null
        }
        if (activeTempFile === file) {
            activeTempFile = null
        }
        scheduleDeleteFile(file)
        if (playbackGeneration.get() == generation) {
            _state.value = nextState
        }
    }

    private fun scheduleDeleteFile(file: File) {
        val targetScope = if (scope.isActive) scope else CoroutineScope(ioDispatcher)
        targetScope.launch(ioDispatcher) {
            deleteFileQuietly(file)
        }
    }

    private fun deleteFileQuietly(file: File?) {
        if (file != null && file.exists()) {
            runCatching { file.delete() }
        }
    }
}
