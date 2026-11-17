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
    private var activeEphemeralFile: File? = null

    fun playBase64(
        context: Context,
        audioBase64: String?,
        audioHash: String? = null,
        fromAudioCache: Boolean = false,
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
            audioHash = audioHash,
            fromAudioCache = fromAudioCache,
            handleFactory = factory,
            onPlaybackStarted = onPlaybackStarted,
            onPlaybackCompleted = onPlaybackCompleted
        )
    }

    internal fun playBase64InDir(
        cacheDir: File,
        audioBase64: String?,
        audioHash: String? = null,
        fromAudioCache: Boolean = false,
        handleFactory: VoiceMediaHandleFactory? = mediaHandleFactory,
        onPlaybackStarted: () -> Unit = {},
        onPlaybackCompleted: () -> Unit = {}
    ) {
        logAudioDebug("Audio Cache Hit (Backend): $fromAudioCache | Hash: $audioHash")

        val safeHash = sanitizeAudioHash(audioHash)
        val cleanedBase64 = audioBase64?.let(::sanitizeBase64Payload).orEmpty()

        if (safeHash == null && cleanedBase64.isEmpty()) {
            onPlaybackCompleted()
            return
        }

        stop()
        val generation = playbackGeneration.incrementAndGet()
        val factory = handleFactory ?: error("VoiceMediaHandleFactory obrigatoria")

        activeJob = scope.launch(ioDispatcher) {
            var ephemeralFile: File? = null
            try {
                if (!cacheDir.exists()) {
                    cacheDir.mkdirs()
                }

                val resolvedFile = if (safeHash != null) {
                    resolveOrWriteHashedCacheFile(cacheDir, safeHash, cleanedBase64)
                } else {
                    val temp = writeEphemeralAudioFile(cacheDir, cleanedBase64)
                    ephemeralFile = temp
                    activeEphemeralFile = temp
                    temp
                }

                if (resolvedFile == null) {
                    withContext(mainDispatcher) {
                        if (playbackGeneration.get() == generation) {
                            _isPlaying.value = false
                            onPlaybackCompleted()
                        }
                    }
                    return@launch
                }

                if (playbackGeneration.get() != generation) {
                    if (ephemeralFile != null) {
                        deleteFileQuietly(ephemeralFile)
                    }
                    return@launch
                }

                val isPersistentCache = safeHash != null
                withContext(mainDispatcher) {
                    if (playbackGeneration.get() != generation) {
                        if (!isPersistentCache) {
                            scheduleDeleteFile(resolvedFile)
                        }
                        return@withContext
                    }

                    val handle = factory.create {
                        if (playbackGeneration.get() == generation) {
                            stop()
                            onPlaybackCompleted()
                        }
                    }
                    activeMediaHandle = handle

                    handle.prepareAndPlay(
                        file = resolvedFile,
                        onReady = {
                            if (playbackGeneration.get() == generation) {
                                _isPlaying.value = true
                                logAudioDebug(
                                    "início da reprodução sincronizada da Cindy (arquivo=${resolvedFile.name}, bytes=${resolvedFile.length()})"
                                )
                                onPlaybackStarted()
                            }
                        },
                        onCompleted = {
                            logAudioDebug("fim da reprodução sincronizada da Cindy (OnCompletionListener)")
                            finishPlayback(
                                generation = generation,
                                handle = handle,
                                file = resolvedFile,
                                deleteFile = !isPersistentCache,
                                onPlaybackCompleted = onPlaybackCompleted
                            )
                        },
                        onError = {
                            logAudioDebug("falha no MediaPlayer ao reproduzir ${resolvedFile.name}")
                            finishPlayback(
                                generation = generation,
                                handle = handle,
                                file = resolvedFile,
                                deleteFile = true,
                                onPlaybackCompleted = onPlaybackCompleted
                            )
                        }
                    )
                }
            } catch (cancelled: CancellationException) {
                deleteFileQuietly(ephemeralFile)
                throw cancelled
            } catch (error: Exception) {
                deleteFileQuietly(ephemeralFile)
                logAudioDebug("erro ao reproduzir áudio da Cindy: ${error.message}")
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

        val temp = activeEphemeralFile
        activeEphemeralFile = null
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

    private fun resolveOrWriteHashedCacheFile(
        cacheDir: File,
        safeHash: String,
        cleanedBase64: String
    ): File? {
        val targetFile = File(cacheDir, "cindy_${safeHash}.mp3")
        if (targetFile.exists() && targetFile.length() > 0L) {
            runCatching { targetFile.setLastModified(System.currentTimeMillis()) }
            logAudioDebug(
                "Audio Cache Hit (Local Disk): true | File: ${targetFile.name} (${targetFile.length()} bytes)"
            )
            return targetFile
        }

        if (cleanedBase64.isEmpty()) {
            logAudioDebug("Audio Cache Miss (Local Disk) sem payload base64 para hash=$safeHash")
            return null
        }

        val decodedBytes = decodeBase64Audio(cleanedBase64)
        if (decodedBytes.isEmpty()) {
            logAudioDebug("payload audioBase64 decodificado vazio para hash=$safeHash")
            return null
        }

        val stagingFile = File(cacheDir, "cindy_${safeHash}_${System.nanoTime()}.tmp")
        try {
            FileOutputStream(stagingFile).use { output ->
                output.write(decodedBytes)
                output.flush()
            }
            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!stagingFile.renameTo(targetFile)) {
                stagingFile.copyTo(targetFile, overwrite = true)
                stagingFile.delete()
            }
        } finally {
            deleteFileQuietly(stagingFile)
        }

        pruneExcessDiskCache(cacheDir)
        logAudioDebug(
            "Audio Cache Hit (Local Disk): false | Gravado ${targetFile.name} (${decodedBytes.size} bytes)"
        )
        return targetFile
    }

    private fun writeEphemeralAudioFile(cacheDir: File, cleanedBase64: String): File? {
        val decodedBytes = decodeBase64Audio(cleanedBase64)
        if (decodedBytes.isEmpty()) {
            logAudioDebug("payload audioBase64 decodificado vazio")
            return null
        }
        val tempFile = File.createTempFile("cindy_voice_", ".mp3", cacheDir)
        FileOutputStream(tempFile).use { output ->
            output.write(decodedBytes)
            output.flush()
        }
        logAudioDebug("payload de áudio decodificado bytes=${decodedBytes.size} arquivo=${tempFile.name}")
        return tempFile
    }

    private fun pruneExcessDiskCache(cacheDir: File) {
        val cachedFiles = cacheDir.listFiles { file ->
            HASHED_CACHE_FILE_REGEX.matches(file.name)
        } ?: return
        if (cachedFiles.size <= MAX_HASHED_CACHE_FILES) return
        cachedFiles
            .sortedBy { it.lastModified() }
            .take(cachedFiles.size - MAX_HASHED_CACHE_FILES)
            .forEach(::deleteFileQuietly)
    }

    private fun finishPlayback(
        generation: Int,
        handle: VoiceMediaHandle,
        file: File,
        deleteFile: Boolean,
        onPlaybackCompleted: () -> Unit
    ) {
        if (activeMediaHandle === handle) {
            activeMediaHandle = null
        }
        if (activeEphemeralFile === file) {
            activeEphemeralFile = null
        }
        if (deleteFile) {
            scheduleDeleteFile(file)
        }
        if (playbackGeneration.get() == generation) {
            _isPlaying.value = false
            onPlaybackCompleted()
        }
    }

    private fun sanitizeAudioHash(rawHash: String?): String? {
        val candidate = rawHash?.trim()?.lowercase() ?: return null
        return candidate.takeIf { SAFE_HASH_REGEX.matches(it) }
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

    private companion object {
        const val MAX_HASHED_CACHE_FILES = 80
        val SAFE_HASH_REGEX = Regex("^[a-f0-9]{8,64}$")
        val HASHED_CACHE_FILE_REGEX = Regex("^cindy_[a-f0-9]{8,64}\\.mp3$")
    }
}
