package com.example.data.remote

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.net.URLDecoder

enum class VideoSaveMode(
    val title: String,
    val subtitle: String
) {
    GALLERY_MOVIES(
        title = "Movies / SoundLoop",
        subtitle = "Save in phone Gallery & Files"
    ),
    CUSTOM_FOLDER(
        title = "Phone Folder",
        subtitle = "Save to a folder you choose"
    ),
    APP_INTERNAL(
        title = "Inside SoundLoop App",
        subtitle = "Private offline storage inside app"
    )
}

@Stable
class VideoStorageStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("soundloop_video_storage", Context.MODE_PRIVATE)

    var hasCompletedLaunchPrompt by mutableStateOf(prefs.getBoolean(KEY_PROMPTED, false))
        private set

    var defaultMode by mutableStateOf(loadMode())
        private set

    var alwaysUseDefault by mutableStateOf(prefs.getBoolean(KEY_ALWAYS_DEFAULT, false))
        private set

    var customFolderUriString by mutableStateOf(prefs.getString(KEY_FOLDER_URI, null))
        private set

    var customFolderLabel by mutableStateOf(prefs.getString(KEY_FOLDER_LABEL, null))
        private set

    fun customFolderUri(): Uri? {
        val raw = customFolderUriString ?: return null
        return runCatching { Uri.parse(raw) }.getOrNull()
    }

    fun hasValidCustomFolder(): Boolean {
        val uri = customFolderUri() ?: return false
        return runCatching {
            appContext.contentResolver.persistedUriPermissions.any {
                it.uri == uri && it.isWritePermission
            }
        }.getOrDefault(false)
    }

    fun saveCustomFolder(uri: Uri) {
        val label = friendlyFolderName(uri)
        customFolderUriString = uri.toString()
        customFolderLabel = label
        defaultMode = VideoSaveMode.CUSTOM_FOLDER
        prefs.edit()
            .putString(KEY_FOLDER_URI, uri.toString())
            .putString(KEY_FOLDER_LABEL, label)
            .putString(KEY_MODE, VideoSaveMode.CUSTOM_FOLDER.name)
            .putBoolean(KEY_PROMPTED, true)
            .apply()
        hasCompletedLaunchPrompt = true
    }

    fun setMode(mode: VideoSaveMode, alwaysUse: Boolean = alwaysUseDefault) {
        defaultMode = mode
        alwaysUseDefault = alwaysUse
        prefs.edit()
            .putString(KEY_MODE, mode.name)
            .putBoolean(KEY_ALWAYS_DEFAULT, alwaysUse)
            .putBoolean(KEY_PROMPTED, true)
            .apply()
        hasCompletedLaunchPrompt = true
    }

    fun markPromptHandled() {
        hasCompletedLaunchPrompt = true
        prefs.edit().putBoolean(KEY_PROMPTED, true).apply()
    }

    fun currentSummary(): String = when (defaultMode) {
        VideoSaveMode.CUSTOM_FOLDER -> {
            val label = customFolderLabel?.takeIf { it.isNotBlank() } ?: "Selected folder"
            "Folder: $label"
        }
        VideoSaveMode.APP_INTERNAL -> "Saved inside SoundLoop"
        VideoSaveMode.GALLERY_MOVIES -> "Movies/SoundLoop (Gallery)"
    }

    private fun loadMode(): VideoSaveMode {
        val saved = prefs.getString(KEY_MODE, VideoSaveMode.GALLERY_MOVIES.name)
        return runCatching { VideoSaveMode.valueOf(saved ?: "") }
            .getOrDefault(VideoSaveMode.GALLERY_MOVIES)
    }

    private fun friendlyFolderName(uri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
        if (!docId.isNullOrBlank()) {
            val clean = docId.substringAfter(":", docId).trim('/')
            if (clean.isNotBlank()) return clean
        }
        val decoded = runCatching { URLDecoder.decode(uri.lastPathSegment.orEmpty(), "UTF-8") }.getOrDefault("")
        return decoded.substringAfterLast(':').substringAfterLast('/').ifBlank { "Selected Folder" }
    }

    companion object {
        private const val KEY_PROMPTED = "storage_prompted_v1"
        private const val KEY_MODE = "save_mode"
        private const val KEY_ALWAYS_DEFAULT = "always_use_default"
        private const val KEY_FOLDER_URI = "custom_folder_uri"
        private const val KEY_FOLDER_LABEL = "custom_folder_label"
    }
}
