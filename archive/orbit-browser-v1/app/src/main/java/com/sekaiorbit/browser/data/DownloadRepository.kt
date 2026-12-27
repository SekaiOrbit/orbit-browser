package com.sekaiorbit.browser.data

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Represents a single download enqueued during the current app session.
 */
data class DownloadEntry(
    val id: Long,
    val fileName: String,
    val url: String,
    val mimeType: String
)

/**
 * Thin wrapper around Android's [DownloadManager] that tracks enqueued downloads
 * and opens completed files only on explicit user action.
 */
class DownloadRepository(context: Context) {

    private val appContext: Context = context.applicationContext
    private val downloadManager: DownloadManager =
        appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

    private val _downloads = MutableStateFlow<List<DownloadEntry>>(emptyList())
    val downloads: StateFlow<List<DownloadEntry>> = _downloads.asStateFlow()

    /**
     * Enqueues a download via [DownloadManager] into the public Downloads directory.
     * Never auto-opens the downloaded file.
     */
    fun enqueueDownload(
        url: String,
        fileName: String,
        mimeType: String?,
        wifiOnly: Boolean = false,
        categorize: Boolean = false,
    ): Long {
        val safeName = sanitizeFileName(fileName)
        val destinationSubPath = if (categorize) {
            "${resolveSubfolder(safeName, mimeType)}/$safeName"
        } else {
            safeName
        }
        val request = DownloadManager.Request(Uri.parse(url)).apply {
            setTitle(safeName)
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, destinationSubPath)
            setAllowedOverMetered(!wifiOnly)
            if (!mimeType.isNullOrBlank()) {
                setMimeType(mimeType)
            }
        }

        val id = downloadManager.enqueue(request)
        val entry = DownloadEntry(
            id = id,
            fileName = safeName,
            url = url,
            mimeType = mimeType.orEmpty()
        )
        _downloads.update { current -> listOf(entry) + current }
        return id
    }

    /**
     * Opens a downloaded file on explicit user request, falling back to the system Downloads UI
     * if the file URI is unavailable or no viewer handles its MIME type.
     */
    fun openDownloadedFile(entry: DownloadEntry): Boolean {
        val uri = runCatching { downloadManager.getUriForDownloadedFile(entry.id) }.getOrNull()
        if (uri != null) {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, entry.mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { appContext.startActivity(viewIntent) }.isSuccess) {
                return true
            }
        }

        val fallbackIntent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { appContext.startActivity(fallbackIntent) }.isSuccess
    }

    companion object {
        /**
         * Strips path separators and trims whitespace, falling back to `"download"` if empty.
         */
        fun sanitizeFileName(raw: String): String {
            val sanitized = raw
                .replace("/", "")
                .replace("\\", "")
                .trim()
            return if (sanitized.isBlank() || sanitized == "." || sanitized == "..") {
                "download"
            } else {
                sanitized
            }
        }

        /**
         * Maps a filename and optional MIME type to an organized `Orbit/<Category>` subfolder.
         */
        fun resolveSubfolder(fileName: String, mimeType: String?): String {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            val mime = mimeType?.lowercase().orEmpty()
            return when {
                mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "svg") ->
                    "Orbit/Images"
                mime.startsWith("video/") || ext in setOf("mp4", "mkv", "webm", "mov", "avi") ->
                    "Orbit/Videos"
                mime.startsWith("audio/") || ext in setOf("mp3", "wav", "flac", "ogg", "m4a") ->
                    "Orbit/Audio"
                mime == "application/pdf" || mime.startsWith("text/") ||
                    ext in setOf("pdf", "doc", "docx", "txt", "epub", "csv") ->
                    "Orbit/Documents"
                ext in setOf("zip", "rar", "7z", "tar", "gz") ->
                    "Orbit/Archives"
                mime == "application/vnd.android.package-archive" || ext == "apk" ->
                    "Orbit/Apps"
                else -> "Orbit/Other"
            }
        }
    }
}
