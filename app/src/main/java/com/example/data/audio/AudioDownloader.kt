package com.example.data.audio

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.model.Track
import com.example.data.remote.FastCachedDns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class AudioDownloader(private val context: Context) {

    private val downloadSemaphore = Semaphore(3)
    private val activeDownloads = ConcurrentHashMap.newKeySet<String>()
    private val lastProgressEmitMs = ConcurrentHashMap<String, Long>()
    private val lastProgressValue = ConcurrentHashMap<String, Float>()

    private val client = OkHttpClient.Builder()
        .dispatcher(
            Dispatcher().apply {
                maxRequests = 12
                maxRequestsPerHost = 4
            }
        )
        .connectionPool(ConnectionPool(8, 3, TimeUnit.MINUTES))
        .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
        .dns(FastCachedDns)
        .eventListenerFactory(FastCachedDns.eventListenerFactory)
        .pingInterval(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val downloadsDir: File
        get() = File(context.filesDir, "soundloop_downloads").apply { mkdirs() }

    private val streamCacheDir: File
        get() = File(context.cacheDir, "soundloop_stream_cache").apply { mkdirs() }

    private val _progressMap = MutableStateFlow<Map<String, Float>>(emptyMap())
    val progressMap: StateFlow<Map<String, Float>> = _progressMap.asStateFlow()

    fun isDownloading(trackId: String): Boolean = activeDownloads.contains(trackId)

    suspend fun downloadTrackForOffline(track: Track): Result<File> = withContext(Dispatchers.IO) {
        if (!track.streamUrl.startsWith("https://") && !track.streamUrl.startsWith("http://")) {
            return@withContext Result.failure(IllegalStateException("No downloadable stream URL"))
        }

        if (!activeDownloads.add(track.id)) {
            val existing = findExistingDownloadFile(track.id)
            if (existing != null) {
                return@withContext Result.success(existing)
            }
            return@withContext Result.failure(IllegalStateException("Download already in progress"))
        }

        var tempFile: File? = null
        try {
            updateProgress(track.id, 0.02f, force = true)
            return@withContext downloadSemaphore.withPermit {
                val ext = when {
                    track.streamUrl.contains(".flac", true) -> "flac"
                    track.streamUrl.contains(".mp4", true) || track.streamUrl.contains(".m4a", true) -> "m4a"
                    else -> "mp3"
                }
                val targetFile = File(downloadsDir, "${track.id}.$ext")
                val partFile = File(downloadsDir, "${track.id}.$ext.part")
                tempFile = partFile

                val targetUa = if (track.streamUrl.contains("wikimedia.org", ignoreCase = true)) {
                    "SoundLoop-Android/2.0 (https://soundloop.app)"
                } else {
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                }
                val candidateUrls = buildList {
                    add(track.streamUrl)
                    if (track.streamUrl.contains("aac.saavncdn.com") && track.streamUrl.contains("_320.mp4")) {
                        add(track.streamUrl.replace("_320.mp4", "_160.mp4"))
                    }
                }

                var downloadedOk = false
                for (downloadUrl in candidateUrls) {
                    runCatching { if (partFile.exists()) partFile.delete() }
                    val request = Request.Builder()
                        .url(downloadUrl)
                        .header("User-Agent", targetUa)
                        .build()

                    downloadedOk = try {
                        client.newCall(request).execute().use { response ->
                            if (!response.isSuccessful) {
                                false
                            } else {
                                val body = response.body ?: return@use false
                                val totalBytes = body.contentLength()
                                body.byteStream().use { input ->
                                    BufferedOutputStream(FileOutputStream(partFile), 64 * 1024).use { output ->
                                        val buffer = ByteArray(64 * 1024)
                                        var read: Int
                                        var downloaded = 0L
                                        while (input.read(buffer).also { read = it } != -1) {
                                            output.write(buffer, 0, read)
                                            downloaded += read
                                            if (totalBytes > 0L) {
                                                val pct = (downloaded.toFloat() / totalBytes).coerceIn(0.05f, 0.99f)
                                                updateProgress(track.id, pct, force = false)
                                            }
                                        }
                                        output.flush()
                                    }
                                }
                                if (partFile.length() > 24_000L) {
                                    if (targetFile.exists()) targetFile.delete()
                                    val moved = partFile.renameTo(targetFile)
                                    if (!moved) {
                                        partFile.copyTo(targetFile, overwrite = true)
                                        partFile.delete()
                                    }
                                    true
                                } else {
                                    partFile.delete()
                                    false
                                }
                            }
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Exception) {
                        runCatching { if (partFile.exists()) partFile.delete() }
                        false
                    }
                    if (downloadedOk) break
                }

                if (downloadedOk && targetFile.exists()) {
                    // Also save a visible copy into Phone Storage -> Music/SoundLoop
                    runCatching { exportToPhoneMusicStorage(track, targetFile, ext) }
                    Result.success(targetFile)
                } else {
                    runCatching { if (partFile.exists()) partFile.delete() }
                    Result.failure(IllegalStateException("Stream download failed"))
                }
            }
        } catch (ce: CancellationException) {
            runCatching { tempFile?.takeIf { it.exists() }?.delete() }
            throw ce
        } catch (e: Exception) {
            runCatching { tempFile?.takeIf { it.exists() }?.delete() }
            Result.failure(e)
        } finally {
            activeDownloads.remove(track.id)
            clearProgress(track.id)
        }
    }

    fun cleanupOrphanTempFiles(maxAgeMs: Long = 10 * 60_000L) {
        runCatching {
            val cutoff = System.currentTimeMillis() - maxAgeMs
            downloadsDir.listFiles()?.forEach { file ->
                if (file.name.endsWith(".part") && file.lastModified() < cutoff) {
                    val baseId = file.name.substringBefore('.')
                    if (!activeDownloads.contains(baseId)) {
                        runCatching { file.delete() }
                    }
                }
            }
            streamCacheDir.listFiles()?.forEach { file ->
                if (file.name.endsWith(".wav", ignoreCase = true)) {
                    runCatching { file.delete() }
                }
            }
            File(context.cacheDir, "offline_audio").listFiles()?.forEach { file ->
                if (file.name.endsWith(".wav", ignoreCase = true)) {
                    runCatching { file.delete() }
                }
            }
        }
    }

    private fun findExistingDownloadFile(trackId: String): File? {
        return listOf("m4a", "mp3", "flac")
            .map { File(downloadsDir, "$trackId.$it") }
            .firstOrNull { it.exists() && it.length() > 24_000L }
    }

    suspend fun getOrSynthesizePlayableFallback(track: Track): File = withContext(Dispatchers.IO) {
        val target = File(streamCacheDir, "${track.id}.wav")
        LocalAudioSynthesizer.ensureSynthesizedWav(
            targetFile = target,
            seed = track.synthSeed,
            bpm = track.bpm,
            durationSeconds = (track.durationMs / 1000L).toInt().coerceIn(30, 60)
        )
    }

    fun deleteDownloadedFile(localPath: String?) {
        if (!localPath.isNullOrBlank()) {
            runCatching { File(localPath).delete() }
        }
    }

    private fun updateProgress(trackId: String, progress: Float, force: Boolean) {
        val now = android.os.SystemClock.elapsedRealtime()
        val prevTime = lastProgressEmitMs[trackId] ?: 0L
        val prevPct = lastProgressValue[trackId] ?: -1f
        if (!force && (progress - prevPct) < 0.05f && (now - prevTime) < 200L) {
            return
        }
        lastProgressEmitMs[trackId] = now
        lastProgressValue[trackId] = progress
        _progressMap.update { current ->
            if (current[trackId] == progress) current else current + (trackId to progress)
        }
    }

    private fun exportToPhoneMusicStorage(track: Track, sourceFile: File, ext: String) {
        val cleanTitle = track.title.replace(Regex("[^a-zA-Z0-9._\\- ]"), "").trim().take(48).ifBlank { "Song" }
        val cleanArtist = track.artist.replace(Regex("[^a-zA-Z0-9._\\- ]"), "").trim().take(32)
        val baseName = if (cleanArtist.isNotBlank()) "$cleanTitle - $cleanArtist" else cleanTitle
        val displayName = "$baseName.$ext"
        val mimeType = when (ext.lowercase()) {
            "flac" -> "audio/flac"
            "m4a", "mp4" -> "audio/mp4"
            else -> "audio/mpeg"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val uniqueName = "${baseName}_${System.currentTimeMillis() % 10000}.$ext"
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, uniqueName)
                put(MediaStore.Audio.Media.TITLE, track.title)
                put(MediaStore.Audio.Media.ARTIST, track.artist)
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/SoundLoop")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return
            val wroteOk = resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                }
                true
            } ?: false
            if (!wroteOk) {
                runCatching { resolver.delete(uri, null, null) }
                return
            }
            values.clear()
            values.put(MediaStore.Audio.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "SoundLoop").apply { mkdirs() }
            val dest = File(dir, displayName)
            sourceFile.copyTo(dest, overwrite = true)
            android.media.MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf(mimeType), null)
        }
    }

    private fun clearProgress(trackId: String) {
        lastProgressEmitMs.remove(trackId)
        lastProgressValue.remove(trackId)
        _progressMap.update { current ->
            if (!current.containsKey(trackId)) current else current - trackId
        }
    }
}
