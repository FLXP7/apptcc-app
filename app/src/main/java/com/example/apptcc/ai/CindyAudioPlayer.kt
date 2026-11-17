package com.example.apptcc.ai

import android.content.Context
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicInteger

class CindyAudioPlayer internal constructor(
    private val scope: CoroutineScope,
    private val mediaHandleFactory: VoiceMediaHandleFactory? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main
) {
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val playbackGeneration = AtomicInteger(0)
    private var activeJob: Job? = null
    private var activeMediaHandle: VoiceMediaHandle? = null
    private var activeTempFile: File? = null

    fun playBase64(
        context: Context,
        audioBase64: String,
        onPlaybackStarted: () -> Unit = {},
        onPlaybackCompleted: () -> Unit = {}
    ) {
        val appContext = context.applicationContext
        val factory = mediaHandleFactory ?: VoiceMediaHandleFactory { onFocusLost ->
            AndroidVoiceMediaHandle(appContext) {
                scope.launch(mainDispatcher) { onFocusLost() }
            }
        }
        playBase64InDir(
            cacheDir = appContext.cacheDir,
            audioBase64 = audioBase64,
            handleFactory = factory,
            onPlaybackStarted = onPlaybackStarted,
            onPlaybackCompleted = onPlaybackCompleted
        )
    }

    internal fun playBase64InDir(
        cacheDir: File,
        audioBase64: String,
        handleFactory: VoiceMediaHandleFactory? = mediaHandleFactory,
        onPlaybackStarted: () -> Unit = {},
        onPlaybackCompleted: () -> Unit = {}
    ) {
        val cleaned = sanitizeBase64Payload(audioBase64)
        if (cleaned.isEmpty()) {
            onPlaybackCompleted()
            return
        }

        stop()
        val generation = playbackGeneration.incrementAndGet()
        val factory = handleFactory ?: error("VoiceMediaHandleFactory obrigatoria")

        activeJob = scope.launch(ioDispatcher) {
            var tempFile: File? = null
            try {
                val decodedBytes = decodeBase64Audio(cleaned)
                if (decodedBytes.isEmpty()) {
                    logAudioDebug("payload audioBase64 decodificado vazio")
                    withContext(mainDispatcher) {
                        if (playbackGeneration.get() == generation) {
                            _isPlaying.value = false
                            onPlaybackCompleted()
                        }
                    }
                    return@launch
                }

                if (!cacheDir.exists()) {
                    cacheDir.mkdirs()
                }
                tempFile = File.createTempFile("cindy_voice_", ".mp3", cacheDir)
                activeTempFile = tempFile

                FileOutputStream(tempFile).use { output ->
                    output.write(decodedBytes)
                    output.flush()
                }

                logAudioDebug(
                    "payload de áudio decodificado bytes=${decodedBytes.size} arquivo=${tempFile.name}"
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
                            stop()
                            onPlaybackCompleted()
                        }
                    }
                    activeMediaHandle = handle

                    val fileToPlay = tempFile
                    handle.prepareAndPlay(
                        file = fileToPlay,
                        onReady = {
                            if (playbackGeneration.get() == generation) {
                                _isPlaying.value = true
                                logAudioDebug(
                                    "início da reprodução sincronizada da Cindy (bytes=${decodedBytes.size})"
                                )
                                onPlaybackStarted()
                            }
                        },
                        onCompleted = {
                            logAudioDebug("fim da reprodução sincronizada da Cindy (OnCompletionListener)")
                            finishPlayback(generation, handle, fileToPlay, onPlaybackCompleted)
                        },
                        onError = {
                            logAudioDebug("falha no MediaPlayer ao reproduzir áudio base64 da Cindy")
                            finishPlayback(generation, handle, fileToPlay, onPlaybackCompleted)
                        }
                    )
                }
            } catch (cancelled: CancellationException) {
                deleteFileQuietly(tempFile)
                throw cancelled
            } catch (error: Exception) {
                deleteFileQuietly(tempFile)
                logAudioDebug("erro ao decodificar ou reproduzir audioBase64: ${error.message}")
                withContext(mainDispatcher) {
                    if (playbackGeneration.get() == generation) {
                        _isPlaying.value = false
                        onPlaybackCompleted()
                    }
                }
            }
        }
    }

    fun stop() {
        playbackGeneration.incrementAndGet()
        activeJob?.cancel()
        activeJob = null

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

        if (_isPlaying.value) {
            logAudioDebug("reprodução da Cindy interrompida manualmente")
        }
        _isPlaying.value = false
    }

    fun release() {
        stop()
    }

    private fun finishPlayback(
        generation: Int,
        handle: VoiceMediaHandle,
        file: File,
        onPlaybackCompleted: () -> Unit
    ) {
        if (activeMediaHandle === handle) {
            activeMediaHandle = null
        }
        if (activeTempFile === file) {
            activeTempFile = null
        }
        scheduleDeleteFile(file)
        if (playbackGeneration.get() == generation) {
            _isPlaying.value = false
            onPlaybackCompleted()
        }
    }

    private fun sanitizeBase64Payload(raw: String): String {
        val trimmed = raw.trim()
        val commaIndex = trimmed.indexOf(',')
        return if (trimmed.startsWith("data:") && commaIndex >= 0) {
            trimmed.substring(commaIndex + 1).trim()
        } else {
            trimmed
        }
    }

    private fun decodeBase64Audio(payload: String): ByteArray {
        val androidDecoded = runCatching { Base64.decode(payload, Base64.DEFAULT) }.getOrNull()
        if (androidDecoded != null && androidDecoded.isNotEmpty()) {
            return androidDecoded
        }
        return java.util.Base64.getMimeDecoder().decode(payload)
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

    private fun logAudioDebug(message: String) {
        runCatching { Log.d("CindyAI", message) }
    }
}
