package com.example.data.remote

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URI
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap

/**
 * Downloads real HD videos (both progressive MP4 and HLS VOD .m3u8 playlists, including
 * split audio+video HLS) straight to phone storage inside Movies/SoundLoop via MediaStore
 * (zero broad storage permissions needed on Android 10+). Automatically remuxes HLS .ts into
 * standard playable .mp4 so every video opens cleanly in Phone Gallery and Files apps.
 */
object VideoDownloader {

    private val activeIds = ConcurrentHashMap.newKeySet<String>()
    private val _progressMap = MutableStateFlow<Map<String, Float>>(emptyMap())
    val progressMap: StateFlow<Map<String, Float>> = _progressMap.asStateFlow()

    private val _savedVideoIds = MutableStateFlow<Set<String>>(emptySet())
    val savedVideoIds: StateFlow<Set<String>> = _savedVideoIds.asStateFlow()

    private val savedUriMap = ConcurrentHashMap<String, String>()
    @Volatile
    private var loadedFromDisk = false

    private fun ensureLoaded(context: Context) {
        if (loadedFromDisk) return
        synchronized(this) {
            if (loadedFromDisk) return
            runCatching {
                val prefs = context.applicationContext.getSharedPreferences("soundloop_saved_videos", Context.MODE_PRIVATE)
                val raw = prefs.getString("entries", "[]") ?: "[]"
                val arr = JSONArray(raw)
                val keys = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val k = obj.optString("key")
                    val u = obj.optString("uri")
                    if (k.isNotBlank() && u.isNotBlank()) {
                        savedUriMap[k] = u
                        keys.add(k)
                    }
                }
                _savedVideoIds.value = keys
            }
            loadedFromDisk = true
        }
    }

    private fun recordSavedVideo(context: Context, key: String, uriString: String) {
        ensureLoaded(context)
        savedUriMap[key] = uriString
        _savedVideoIds.update { it + key }
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences("soundloop_saved_videos", Context.MODE_PRIVATE)
            val arr = JSONArray()
            savedUriMap.forEach { (k, u) ->
                arr.put(JSONObject().put("key", k).put("uri", u))
            }
            prefs.edit().putString("entries", arr.toString()).apply()
        }
    }

    fun resolveOfflineVideoUri(context: Context, item: WorldVideoItem): Uri? {
        ensureLoaded(context)
        val key = "${item.source}_${item.videoId}"
        val raw = savedUriMap[key] ?: return null
        return runCatching {
            if (raw.startsWith("content://")) {
                val uri = Uri.parse(raw)
                context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: return null
                uri
            } else {
                val file = File(raw)
                if (file.exists() && file.length() > 16_000L) Uri.fromFile(file) else null
            }
        }.getOrNull()
    }

    fun hydrateSavedVideos(context: Context) {
        ensureLoaded(context)
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._\\- ]"), "")
            .trim()
            .replace(Regex("\\s+"), " ")
            .take(64)
            .ifBlank { "SoundLoop_Video" }

    suspend fun downloadVideoToPhoneStorage(
        context: Context,
        item: WorldVideoItem,
        destination: VideoSaveMode = VideoSaveMode.GALLERY_MOVIES,
        customFolderTreeUri: Uri? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        ensureLoaded(context)
        val key = "${item.source}_${item.videoId}"
        if (!activeIds.add(key)) {
            return@withContext Result.failure(IllegalStateException("Already downloading"))
        }

        val tempDir = File(context.cacheDir, "video_dl_tmp").apply { mkdirs() }
        val tsNonce = System.currentTimeMillis()
        val tempFile = File(tempDir, "${key}_${tsNonce}.tmp")
        val tempAudioFile = File(tempDir, "${key}_${tsNonce}_aud.tmp")
        val tempMp4File = File(tempDir, "${key}_${tsNonce}_mux.mp4")

        try {
            _progressMap.update { it + (key to 0.03f) }
            val streams = WorldVideosApi.resolvePlayableStreams(item, allowTitleFallback = true)
            if (streams.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("No downloadable stream found"))
            }

            // Prefer muxed progressive MP4 first, HLS VOD second, and adaptive split MP4+audio third
            val orderedStreams = streams.sortedBy { s ->
                val hls = s.isHls || s.url.contains(".m3u8", ignoreCase = true) || s.url.contains("manifest/hls", ignoreCase = true)
                when {
                    !hls && s.audioUrl.isNullOrBlank() -> 0
                    hls -> 1
                    else -> 2
                }
            }

            var finalFileToSave: File? = null
            var savedDisplayName = ""
            var savedMimeType = "video/mp4"
            val cleanBaseName = sanitizeFileName(item.title)

            for (stream in orderedStreams) {
                val isHls = stream.isHls ||
                    stream.url.contains(".m3u8", ignoreCase = true) ||
                    stream.url.contains("manifest/hls", ignoreCase = true)
                runCatching {
                    if (tempFile.exists()) tempFile.delete()
                    if (tempAudioFile.exists()) tempAudioFile.delete()
                    if (tempMp4File.exists()) tempMp4File.delete()
                }
                if (!isHls && stream.audioUrl.isNullOrBlank()) {
                    if (downloadProgressiveToFile(stream, tempFile, key) &&
                        tempFile.exists() && tempFile.length() >= 32_000L
                    ) {
                        finalFileToSave = tempFile
                        savedDisplayName = "$cleanBaseName.mp4"
                        savedMimeType = "video/mp4"
                        break
                    }
                } else if (!isHls && !stream.audioUrl.isNullOrBlank()) {
                    val vOk = downloadProgressiveToFile(stream, tempFile, key)
                    val aStream = stream.copy(url = stream.audioUrl, audioUrl = null)
                    val aOk = if (vOk) downloadProgressiveToFile(aStream, tempAudioFile, key) else false
                    if (vOk && aOk &&
                        tempFile.exists() && tempFile.length() >= 32_000L &&
                        tempAudioFile.exists() && tempAudioFile.length() >= 4_000L &&
                        remuxToMp4(tempFile, tempAudioFile, tempMp4File) &&
                        tempMp4File.exists() && tempMp4File.length() >= 32_000L
                    ) {
                        finalFileToSave = tempMp4File
                        savedDisplayName = "$cleanBaseName.mp4"
                        savedMimeType = "video/mp4"
                        break
                    }
                } else {
                    val hasSeparateAudio = downloadHlsVodToFiles(stream, tempFile, tempAudioFile, key)
                    if (tempFile.exists() && tempFile.length() >= 32_000L) {
                        val audioInput = if (hasSeparateAudio && tempAudioFile.exists() && tempAudioFile.length() >= 4_000L) {
                            tempAudioFile
                        } else null
                        val muxedOk = remuxToMp4(tempFile, audioInput, tempMp4File)
                        if (muxedOk && tempMp4File.exists() && tempMp4File.length() >= 32_000L) {
                            finalFileToSave = tempMp4File
                            savedDisplayName = "$cleanBaseName.mp4"
                            savedMimeType = "video/mp4"
                        } else {
                            finalFileToSave = tempFile
                            savedDisplayName = "$cleanBaseName.ts"
                            savedMimeType = "video/mp2t"
                        }
                        break
                    }
                }
            }

            // Cross-source direct MP4 fallback if HLS download failed
            if (finalFileToSave == null && item.title.isNotBlank()) {
                val odyFallback = runCatching {
                    WorldVideosApi.searchOdyseeVideos(item.title, item.category, limit = 2)
                }.getOrDefault(emptyList())
                for (fb in odyFallback) {
                    val fbStreams = runCatching { WorldVideosApi.resolvePlayableStreams(fb, allowTitleFallback = false) }
                        .getOrDefault(emptyList())
                    val mp4 = fbStreams.firstOrNull { !it.isHls } ?: continue
                    runCatching { if (tempFile.exists()) tempFile.delete() }
                    if (downloadProgressiveToFile(mp4, tempFile, key) &&
                        tempFile.exists() && tempFile.length() >= 32_000L
                    ) {
                        finalFileToSave = tempFile
                        savedDisplayName = "$cleanBaseName.mp4"
                        savedMimeType = "video/mp4"
                        break
                    }
                }
            }

            val readyFile = finalFileToSave
                ?: return@withContext Result.failure(IllegalStateException("Video download failed"))

            val savedPair: Pair<String, String>? = when (destination) {
                VideoSaveMode.CUSTOM_FOLDER -> {
                    val tree = customFolderTreeUri
                    if (tree != null) {
                        saveVideoToCustomFolder(
                            context = context.applicationContext,
                            treeUri = tree,
                            sourceFile = readyFile,
                            displayName = savedDisplayName,
                            mimeType = savedMimeType
                        )
                    } else {
                        saveVideoToPhoneMediaStoreWithUri(
                            context = context.applicationContext,
                            sourceFile = readyFile,
                            displayName = savedDisplayName,
                            mimeType = savedMimeType
                        )
                    }
                }
                VideoSaveMode.APP_INTERNAL -> {
                    saveVideoInsideApp(
                        context = context.applicationContext,
                        key = key,
                        sourceFile = readyFile,
                        displayName = savedDisplayName
                    )
                }
                VideoSaveMode.GALLERY_MOVIES -> {
                    saveVideoToPhoneMediaStoreWithUri(
                        context = context.applicationContext,
                        sourceFile = readyFile,
                        displayName = savedDisplayName,
                        mimeType = savedMimeType
                    )
                }
            }

            if (savedPair != null) {
                val (label, uriStr) = savedPair
                recordSavedVideo(context, key, uriStr)
                Result.success(label)
            } else {
                Result.failure(IllegalStateException("Couldn't save video to selected location"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching {
                if (tempFile.exists()) tempFile.delete()
                if (tempAudioFile.exists()) tempAudioFile.delete()
                if (tempMp4File.exists()) tempMp4File.delete()
            }
            activeIds.remove(key)
            _progressMap.update { it - key }
        }
    }

    private fun downloadProgressiveToFile(
        stream: ResolvedVideoStream,
        target: File,
        key: String
    ): Boolean = runCatching {
        val reqBuilder = Request.Builder()
            .url(stream.url)
            .header("User-Agent", stream.userAgent)
            .header("Accept-Encoding", "identity")
        stream.referer?.takeIf { it.isNotBlank() }?.let { reqBuilder.header("Referer", it) }
        stream.origin?.takeIf { it.isNotBlank() }?.let { reqBuilder.header("Origin", it) }

        WorldVideosApi.streamingHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) return false
            val body = resp.body ?: return false
            val total = body.contentLength()
            body.byteStream().use { input ->
                BufferedOutputStream(FileOutputStream(target), 64 * 1024).use { out ->
                    val buf = ByteArray(64 * 1024)
                    var read: Int
                    var done = 0L
                    while (input.read(buf).also { read = it } != -1) {
                        out.write(buf, 0, read)
                        done += read
                        if (total > 0L) {
                            val pct = (done.toFloat() / total).coerceIn(0.05f, 0.96f)
                            _progressMap.update { it + (key to pct) }
                        }
                    }
                    out.flush()
                }
            }
            true
        }
    }.getOrDefault(false)

    /**
     * Downloads HLS master/variant video segments (and optional separate AAC audio playlist if present).
     * Returns true when a separate audio track file was also populated.
     */
    private suspend fun downloadHlsVodToFiles(
        stream: ResolvedVideoStream,
        videoTarget: File,
        audioTarget: File,
        key: String
    ): Boolean = coroutineScope {
        val (resolvedMasterUrl, masterText) = fetchPlaylistText(stream.url, stream)
            ?: return@coroutineScope false

        val (variantUrl, audioPlaylistUrl) = pickBestVariantAndAudio(resolvedMasterUrl, masterText)
        val mediaPlaylistUrl = variantUrl ?: resolvedMasterUrl
        val (finalMediaUrl, mediaText) = if (variantUrl == null || variantUrl == resolvedMasterUrl) {
            resolvedMasterUrl to masterText
        } else {
            fetchPlaylistText(mediaPlaylistUrl, stream) ?: return@coroutineScope false
        }

        val videoSegments = parseSegmentUrls(finalMediaUrl, mediaText)
        if (videoSegments.isEmpty()) return@coroutineScope false

        val audioSegments = if (!audioPlaylistUrl.isNullOrBlank()) {
            fetchPlaylistText(audioPlaylistUrl, stream)?.let { (audUrl, audText) ->
                parseSegmentUrls(audUrl, audText)
            }.orEmpty()
        } else emptyList()

        val totalCount = (videoSegments.size + audioSegments.size).coerceAtLeast(1)
        var completed = 0

        suspend fun fetchSegmentsToFile(urls: List<String>, outFile: File): Boolean {
            BufferedOutputStream(FileOutputStream(outFile), 64 * 1024).use { out ->
                val chunks = urls.withIndex().chunked(4)
                for (chunk in chunks) {
                    val fetchedBytes = chunk.map { indexed ->
                        async(Dispatchers.IO) {
                            indexed.index to downloadRawBytes(indexed.value, stream)
                        }
                    }.awaitAll().sortedBy { it.first }

                    for ((_, bytes) in fetchedBytes) {
                        if (bytes == null || bytes.isEmpty()) return false
                        out.write(bytes)
                        completed += 1
                    }
                    val pct = (completed.toFloat() / totalCount).coerceIn(0.05f, 0.94f)
                    _progressMap.update { it + (key to pct) }
                }
                out.flush()
            }
            return true
        }

        if (!fetchSegmentsToFile(videoSegments, videoTarget)) return@coroutineScope false
        if (audioSegments.isNotEmpty()) {
            val audioOk = runCatching { fetchSegmentsToFile(audioSegments, audioTarget) }.getOrDefault(false)
            return@coroutineScope audioOk
        }
        false
    }

    /**
     * Lossless container remux from MPEG-TS / AAC into standard .mp4 via Android MediaMuxer.
     */
    private fun remuxToMp4(videoTs: File, separateAudio: File?, outMp4: File): Boolean {
        var videoExtractor: MediaExtractor? = null
        var audioExtractor: MediaExtractor? = null
        var muxer: MediaMuxer? = null
        return runCatching {
            videoExtractor = MediaExtractor().apply { setDataSource(videoTs.absolutePath) }
            muxer = MediaMuxer(outMp4.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val trackPairs = mutableListOf<Triple<MediaExtractor, Int, Int>>() // (extractor, srcTrack, dstTrack)
            var foundAudio = false

            for (i in 0 until videoExtractor!!.trackCount) {
                val fmt = videoExtractor!!.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    val dst = muxer!!.addTrack(fmt)
                    videoExtractor!!.selectTrack(i)
                    trackPairs.add(Triple(videoExtractor!!, i, dst))
                    if (mime.startsWith("audio/")) foundAudio = true
                }
            }

            if (!foundAudio && separateAudio != null && separateAudio.exists()) {
                audioExtractor = MediaExtractor().apply { setDataSource(separateAudio.absolutePath) }
                for (i in 0 until audioExtractor!!.trackCount) {
                    val fmt = audioExtractor!!.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        val dst = muxer!!.addTrack(fmt)
                        audioExtractor!!.selectTrack(i)
                        trackPairs.add(Triple(audioExtractor!!, i, dst))
                        foundAudio = true
                        break
                    }
                }
            }

            if (trackPairs.isEmpty()) return false
            muxer!!.start()

            val buffer = ByteBuffer.allocate(512 * 1024)
            val info = MediaCodec.BufferInfo()

            fun pumpExtractor(ext: MediaExtractor) {
                val trackMap = trackPairs.filter { it.first === ext }.associate { it.second to it.third }
                while (true) {
                    val sampleTrack = ext.sampleTrackIndex
                    if (sampleTrack < 0) break
                    val dstTrack = trackMap[sampleTrack]
                    if (dstTrack == null) {
                        ext.advance()
                        continue
                    }
                    buffer.clear()
                    val size = ext.readSampleData(buffer, 0)
                    if (size < 0) break
                    info.offset = 0
                    info.size = size
                    info.presentationTimeUs = ext.sampleTime.coerceAtLeast(0L)
                    @Suppress("WrongConstant")
                    info.flags = ext.sampleFlags
                    muxer!!.writeSampleData(dstTrack, buffer, info)
                    ext.advance()
                }
            }

            pumpExtractor(videoExtractor!!)
            audioExtractor?.let { pumpExtractor(it) }

            muxer!!.stop()
            outMp4.exists() && outMp4.length() >= 32_000L
        }.getOrDefault(false).also {
            runCatching { muxer?.release() }
            runCatching { videoExtractor?.release() }
            runCatching { audioExtractor?.release() }
        }
    }

    private fun fetchPlaylistText(url: String, stream: ResolvedVideoStream): Pair<String, String>? = runCatching {
        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", stream.userAgent)
        stream.referer?.takeIf { it.isNotBlank() }?.let { reqBuilder.header("Referer", it) }
        stream.origin?.takeIf { it.isNotBlank() }?.let { reqBuilder.header("Origin", it) }
        WorldVideosApi.streamingHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) null
            else {
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) null else (resp.request.url.toString() to body)
            }
        }
    }.getOrNull()

    private suspend fun downloadRawBytes(url: String, stream: ResolvedVideoStream): ByteArray? {
        repeat(3) { attempt ->
            val data = runCatching {
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("User-Agent", stream.userAgent)
                stream.referer?.takeIf { it.isNotBlank() }?.let { reqBuilder.header("Referer", it) }
                stream.origin?.takeIf { it.isNotBlank() }?.let { reqBuilder.header("Origin", it) }
                WorldVideosApi.streamingHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) null else resp.body?.bytes()
                }
            }.getOrNull()
            if (data != null && data.isNotEmpty()) return data
            if (attempt < 2) delay(350L * (attempt + 1))
        }
        return null
    }

    private fun pickBestVariantAndAudio(masterUrl: String, text: String): Pair<String?, String?> {
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        var bestBandwidth = -1L
        var bestUrl: String? = null
        var pendingBandwidth = -1L
        var audioUri: String? = null
        val baseUri = runCatching { URI(masterUrl) }.getOrNull()
        for (line in lines) {
            if (line.startsWith("#EXT-X-MEDIA") && line.contains("TYPE=AUDIO", ignoreCase = true) && audioUri == null) {
                val rawAudio = Regex("URI=\"([^\"]+)\"").find(line)?.groupValues?.get(1)
                if (!rawAudio.isNullOrBlank()) {
                    audioUri = runCatching { baseUri?.resolve(rawAudio)?.toString() ?: rawAudio }.getOrDefault(rawAudio)
                }
            } else if (line.startsWith("#EXT-X-STREAM-INF")) {
                pendingBandwidth = Regex("BANDWIDTH=(\\d+)").find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
            } else if (!line.startsWith("#") && pendingBandwidth >= 0L) {
                val resolved = runCatching { baseUri?.resolve(line)?.toString() ?: line }.getOrDefault(line)
                if (pendingBandwidth >= bestBandwidth) {
                    bestBandwidth = pendingBandwidth
                    bestUrl = resolved
                }
                pendingBandwidth = -1L
            }
        }
        return bestUrl to audioUri
    }

    private fun parseSegmentUrls(playlistUrl: String, text: String): List<String> {
        val baseUri = runCatching { URI(playlistUrl) }.getOrNull()
        return text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { line -> runCatching { baseUri?.resolve(line)?.toString() ?: line }.getOrDefault(line) }
            .toList()
    }

    private fun saveVideoToCustomFolder(
        context: Context,
        treeUri: Uri,
        sourceFile: File,
        displayName: String,
        mimeType: String
    ): Pair<String, String>? = runCatching {
        val resolver = context.contentResolver
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
        val dot = displayName.lastIndexOf('.')
        val base = if (dot > 0) displayName.substring(0, dot) else displayName
        val ext = if (dot > 0) displayName.substring(dot) else ".mp4"
        val uniqueName = "${base}_${System.currentTimeMillis() % 10000}$ext"
        val createdUri = DocumentsContract.createDocument(resolver, parentDocUri, mimeType, uniqueName)
            ?: return@runCatching null
        val wroteOk = resolver.openOutputStream(createdUri)?.use { out ->
            FileInputStream(sourceFile).use { input ->
                input.copyTo(out, bufferSize = 64 * 1024)
            }
            true
        } ?: false
        if (!wroteOk) {
            runCatching { DocumentsContract.deleteDocument(resolver, createdUri) }
            return@runCatching null
        }
        "Saved to folder: $uniqueName" to createdUri.toString()
    }.getOrNull()

    private fun saveVideoInsideApp(
        context: Context,
        key: String,
        sourceFile: File,
        displayName: String
    ): Pair<String, String>? = runCatching {
        val safeKey = key.replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
        val ext = displayName.substringAfterLast('.', "mp4")
        val dir = File(context.filesDir, "saved_videos").apply { mkdirs() }
        val dest = File(dir, "$safeKey.$ext")
        sourceFile.copyTo(dest, overwrite = true)
        if (!dest.exists() || dest.length() < 16_000L) return@runCatching null
        "Saved inside SoundLoop app" to dest.absolutePath
    }.getOrNull()

    private fun saveVideoToPhoneMediaStoreWithUri(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String
    ): Pair<String, String>? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val uniqueName = run {
                val dot = displayName.lastIndexOf('.')
                val base = if (dot > 0) displayName.substring(0, dot) else displayName
                val ext = if (dot > 0) displayName.substring(dot) else ""
                "${base}_${System.currentTimeMillis() % 10000}$ext"
            }
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, uniqueName)
                put(MediaStore.Video.Media.MIME_TYPE, mimeType)
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/SoundLoop")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching null
            val wroteOk = resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                }
                true
            } ?: false
            if (!wroteOk) {
                runCatching { resolver.delete(uri, null, null) }
                return@runCatching null
            }

            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Movies/SoundLoop/$uniqueName" to uri.toString()
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "SoundLoop").apply { mkdirs() }
            val dest = File(dir, displayName)
            sourceFile.copyTo(dest, overwrite = true)
            MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf(mimeType), null)
            "Movies/SoundLoop/$displayName" to dest.absolutePath
        }
    }.getOrNull()
}
