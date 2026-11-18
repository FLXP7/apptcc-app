package com.example.apptcc.ai

import android.content.Context
import android.util.Base64
import android.util.Log
import com.example.apptcc.ui.game.GameApi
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
import java.util.concurrent.atomic.AtomicReference

internal fun interface CindyAudioRecoveryFetcher {
    suspend fun fetchAudioBase64(audioHash: String, bearerToken: String?): String?
}

internal object CindyLocalAudioCacheStore {
    private const val MAX_REPORTED_HASHES = 100
    private val HASH_EXTRACT_REGEX = Regex("^cindy_([a-f0-9]{8,64})\\.mp3$")
    private val cacheDirRef = AtomicReference<File?>(null)

    fun bind(context: Context) {
        cacheDirRef.set(context.applicationContext.cacheDir)
    }

    fun bindDirectory(cacheDir: File?) {
        cacheDirRef.set(cacheDir)
    }

    fun currentCacheDir(): File? = cacheDirRef.get()

    fun readCachedHashes(
        cacheDir: File? = currentCacheDir(),
        maxCount: Int = MAX_REPORTED_HASHES
    ): List<String> {
        val targetDir = cacheDir ?: return emptyList()
        val files = targetDir.listFiles() ?: return emptyList()
        return files
            .asSequence()
            .filter { it.isFile && it.length() > 0L }
            .sortedByDescending { it.lastModified() }
            .mapNotNull { file ->
                HASH_EXTRACT_REGEX.matchEntire(file.name)?.groupValues?.getOrNull(1)
            }
            .distinct()
            .take(maxCount)
            .toList()
    }
}

class CindyAudioPlayer internal constructor(
    private val scope: CoroutineScope,
    private val mediaHandleFactory: VoiceMediaHandleFactory? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
    private val defaultCacheDir: File? = null,
    private val recoveryFetcher: CindyAudioRecoveryFetcher? = null
) {
    internal constructor(
        scope: CoroutineScope,
        mediaHandleFactory: VoiceMediaHandleFactory?,
        ioDispatcher: CoroutineDispatcher,
        mainDispatcher: CoroutineDispatcher
    ) : this(scope, mediaHandleFactory, ioDispatcher, mainDispatcher, null, null)

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val playbackGeneration = AtomicInteger(0)
    private var activeJob: Job? = null
    private var activeMediaHandle: VoiceMediaHandle? = null
    private var activeEphemeralFile: File? = null
    private var boundCacheDir: File? = defaultCacheDir

    fun bindContext(context: Context) {
        val dir = context.applicationContext.cacheDir
        boundCacheDir = dir
        CindyLocalAudioCacheStore.bindDirectory(dir)
    }

    internal fun bindCacheDirectory(cacheDir: File) {
        boundCacheDir = cacheDir
    }

    fun getLocalCachedHashes(cacheDirOverride: File? = null): List<String> =
        CindyLocalAudioCacheStore.readCachedHashes(
            cacheDir = cacheDirOverride ?: boundCacheDir ?: CindyLocalAudioCacheStore.currentCacheDir(),
            maxCount = MAX_REPORTED_CACHED_HASHES
        )

    suspend fun getLocalCachedHashesAsync(cacheDirOverride: File? = null): List<String> {
        val targetDir = cacheDirOverride
            ?: boundCacheDir
            ?: CindyLocalAudioCacheStore.currentCacheDir()
            ?: return emptyList()
        return withContext(ioDispatcher) {
            CindyLocalAudioCacheStore.readCachedHashes(
                cacheDir = targetDir,
                maxCount = MAX_REPORTED_CACHED_HASHES
            )
        }
    }

    fun playCindyAudio(
        context: Context,
        audioHash: String?,
        audioBase64: String?,
        fromAudioCache: Boolean = false,
        bearerToken: String? = GameApi.token,
        onPlaybackStarted: () -> Unit = {},
        onPlaybackCompleted: () -> Unit = {}
    ) {
        val appContext = context.applicationContext
        bindContext(appContext)
        val factory = mediaHandleFactory ?: VoiceMediaHandleFactory { onFocusLost ->
            AndroidVoiceMediaHandle(appContext) {
                scope.launch(mainDispatcher) { onFocusLost() }
            }
        }
        playCindyAudioInDir(
            cacheDir = appContext.cacheDir,
            audioHash = audioHash,
            audioBase64 = audioBase64,
            fromAudioCache = fromAudioCache,
            bearerToken = bearerToken,
            handleFactory = factory,
            onPlaybackStarted = onPlaybackStarted,
            onPlaybackCompleted = onPlaybackCompleted
        )
    }

    fun playBase64(
        context: Context,
        audioBase64: String?,
        audioHash: String? = null,
        fromAudioCache: Boolean = false,
        onPlaybackStarted: () -> Unit = {},
        onPlaybackCompleted: () -> Unit = {}
    ) {
        playCindyAudio(
            context = context,
            audioHash = audioHash,
            audioBase64 = audioBase64,
            fromAudioCache = fromAudioCache,
            bearerToken = GameApi.token,
            onPlaybackStarted = onPlaybackStarted,
            onPlaybackCompleted = onPlaybackCompleted
        )
    }

    internal fun playBase64InDir(
        cacheDir: File,
        audioBase64: String?,
        audioHash: String? = null,
        fromAudioCache: Boolean = false,
        bearerToken: String? = null,
        handleFactory: VoiceMediaHandleFactory? = mediaHandleFactory,
        onPlaybackStarted: () -> Unit = {},
        onPlaybackCompleted: () -> Unit = {}
    ) {
        playCindyAudioInDir(
            cacheDir = cacheDir,
            audioHash = audioHash,
            audioBase64 = audioBase64,
            fromAudioCache = fromAudioCache,
            bearerToken = bearerToken,
            handleFactory = handleFactory,
            onPlaybackStarted = onPlaybackStarted,
            onPlaybackCompleted = onPlaybackCompleted
        )
    }

    internal fun playCindyAudioInDir(
        cacheDir: File,
        audioHash: String?,
        audioBase64: String?,
        fromAudioCache: Boolean = false,
        bearerToken: String? = null,
        handleFactory: VoiceMediaHandleFactory? = mediaHandleFactory,
        onPlaybackStarted: () -> Unit = {},
        onPlaybackCompleted: () -> Unit = {}
    ) {
        boundCacheDir = cacheDir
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
            executePlaybackAttempt(
                generation = generation,
                cacheDir = cacheDir,
                safeHash = safeHash,
                cleanedBase64 = cleanedBase64,
                bearerToken = bearerToken,
                factory = factory,
                allowSelfHealRetry = true,
                onPlaybackStarted = onPlaybackStarted,
                onPlaybackCompleted = onPlaybackCompleted
            )
        }
    }

    private suspend fun executePlaybackAttempt(
        generation: Int,
        cacheDir: File,
        safeHash: String?,
        cleanedBase64: String,
        bearerToken: String?,
        factory: VoiceMediaHandleFactory,
        allowSelfHealRetry: Boolean,
        onPlaybackStarted: () -> Unit,
        onPlaybackCompleted: () -> Unit
    ) {
        var ephemeralFile: File? = null
        try {
            if (!cacheDir.exists()) {
                cacheDir.mkdirs()
            }

            val resolvedFile = if (safeHash != null) {
                resolveHashedAudioWithSelfHealing(
                    cacheDir = cacheDir,
                    safeHash = safeHash,
                    cleanedBase64 = cleanedBase64,
                    bearerToken = bearerToken
                )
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
                return
            }

            if (playbackGeneration.get() != generation) {
                if (ephemeralFile != null) {
                    deleteFileQuietly(ephemeralFile)
                }
                return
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
                        if (activeMediaHandle === handle) {
                            activeMediaHandle = null
                        }
                        if (safeHash != null && allowSelfHealRetry) {
                            scope.launch(ioDispatcher) {
                                deleteFileQuietly(resolvedFile)
                                logAudioDebug(
                                    "auto-recuperação acionada após arquivo corrompido hash=$safeHash"
                                )
                                executePlaybackAttempt(
                                    generation = generation,
                                    cacheDir = cacheDir,
                                    safeHash = safeHash,
                                    cleanedBase64 = "",
                                    bearerToken = bearerToken,
                                    factory = factory,
                                    allowSelfHealRetry = false,
                                    onPlaybackStarted = onPlaybackStarted,
                                    onPlaybackCompleted = onPlaybackCompleted
                                )
                            }
                        } else {
                            finishPlayback(
                                generation = generation,
                                handle = handle,
                                file = resolvedFile,
                                deleteFile = true,
                                onPlaybackCompleted = onPlaybackCompleted
                            )
                        }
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

    private suspend fun resolveHashedAudioWithSelfHealing(
        cacheDir: File,
        safeHash: String,
        cleanedBase64: String,
        bearerToken: String?
    ): File? {
        val targetFile = File(cacheDir, "cindy_${safeHash}.mp3")
        if (targetFile.exists() && targetFile.length() > 0L) {
            runCatching { targetFile.setLastModified(System.currentTimeMillis()) }
            logAudioDebug(
                "Audio Cache Hit (Local Disk): true | File: ${targetFile.name} (${targetFile.length()} bytes)"
            )
            return targetFile
        }

        var payloadToPersist = cleanedBase64
        if (payloadToPersist.isEmpty()) {
            logAudioDebug(
                "arquivo local ausente para hash=$safeHash; buscando fallback GET /api/ai/audio/$safeHash"
            )
            val fetcher = recoveryFetcher ?: DefaultCindyAudioRecoveryFetcher
            payloadToPersist = fetcher
                .fetchAudioBase64(safeHash, bearerToken)
                ?.let(::sanitizeBase64Payload)
                .orEmpty()
        }

        if (payloadToPersist.isEmpty()) {
            logAudioDebug("Audio Cache Miss (Local Disk) sem base64 disponível para hash=$safeHash")
            return null
        }

        val decodedBytes = decodeBase64Audio(payloadToPersist)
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

    private object DefaultCindyAudioRecoveryFetcher : CindyAudioRecoveryFetcher {
        private val repository by lazy { DefaultEducationalFeedbackRepository() }

        override suspend fun fetchAudioBase64(
            audioHash: String,
            bearerToken: String?
        ): String? = repository
            .fetchAudioByHash(bearerToken ?: GameApi.token.orEmpty(), audioHash)
            .getOrNull()
    }

    private companion object {
        const val MAX_HASHED_CACHE_FILES = 80
        const val MAX_REPORTED_CACHED_HASHES = 100
        val SAFE_HASH_REGEX = Regex("^[a-f0-9]{8,64}$")
        val HASHED_CACHE_FILE_REGEX = Regex("^cindy_[a-f0-9]{8,64}\\.mp3$")
    }
}
