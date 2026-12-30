package com.sekaiorbit.browser.downloads

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Environment
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import com.sekaiorbit.browser.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.coroutineContext

class OrbitDownloadManager(context: Context) {
    private val appContext = context.applicationContext
    private val dbHelper = DownloadDatabase(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val notificationManager =
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _tasks = MutableStateFlow(dbHelper.loadAll())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

    fun enqueue(
        url: String,
        fileName: String? = null,
        mimeType: String = "application/octet-stream",
        segments: Int = 4,
        maxSpeedBytesPerSec: Long = 0L,
        scheduledAtMillis: Long? = null
    ): DownloadTask {
        val resolvedName = sanitizeFileName(fileName ?: guessFileName(url))
        val task = DownloadTask(
            url = url,
            fileName = resolvedName,
            mimeType = mimeType,
            segments = segments.coerceIn(1, 8),
            maxSpeedBytesPerSec = maxSpeedBytesPerSec,
            scheduledAtMillis = scheduledAtMillis,
            status = DownloadStatus.QUEUED
        )
        upsertTask(task)
        startJob(task.id)
        return task
    }

    fun pause(id: String) {
        activeJobs.remove(id)?.cancel()
        updateTask(id) { it.copy(status = DownloadStatus.PAUSED, speedBytesPerSec = 0L) }
    }

    fun resume(id: String) {
        val existing = _tasks.value.firstOrNull { it.id == id } ?: return
        if (existing.status == DownloadStatus.COMPLETED) return
        updateTask(id) { it.copy(status = DownloadStatus.QUEUED, errorMessage = null) }
        startJob(id)
    }

    fun cancel(id: String) {
        activeJobs.remove(id)?.cancel()
        partDir(id).deleteRecursively()
        updateTask(id) { it.copy(status = DownloadStatus.CANCELLED, speedBytesPerSec = 0L) }
    }

    fun remove(id: String) {
        activeJobs.remove(id)?.cancel()
        partDir(id).deleteRecursively()
        dbHelper.delete(id)
        _tasks.update { list -> list.filterNot { it.id == id } }
    }

    private fun startJob(id: String) {
        if (activeJobs.containsKey(id)) return
        activeJobs[id] = scope.launch {
            runCatching {
                executeDownload(id)
            }.onFailure { err ->
                if (err !is kotlinx.coroutines.CancellationException) {
                    updateTask(id) {
                        it.copy(
                            status = DownloadStatus.FAILED,
                            speedBytesPerSec = 0L,
                            errorMessage = err.message ?: "Download failed"
                        )
                    }
                    val failedName = _tasks.value.firstOrNull { it.id == id }?.fileName ?: "Download"
                    postNotification(id, failedName, "Download failed", ongoing = false)
                }
            }
            activeJobs.remove(id)
        }
    }

    private suspend fun executeDownload(id: String) {
        val initial = _tasks.value.firstOrNull { it.id == id } ?: return
        initial.scheduledAtMillis?.let { target ->
            val wait = target - System.currentTimeMillis()
            if (wait > 0L) delay(wait)
        }

        val probe = probeRemote(initial.url)
        val total = probe.first
        val rangeSupported = probe.second && total > 256 * 1024L && initial.segments > 1

        updateTask(id) {
            it.copy(
                status = DownloadStatus.DOWNLOADING,
                totalBytes = total,
                supportsRange = rangeSupported,
                errorMessage = null
            )
        }

        val dir = partDir(id).apply { mkdirs() }
        val targetFile = File(dir, initial.fileName)
        postNotification(id, initial.fileName, "Downloading…", ongoing = true)

        if (rangeSupported) {
            try {
                downloadSegmented(id, initial.url, targetFile, total, initial.segments)
            } catch (_: RangeIgnoredException) {
                downloadSingleStream(id, initial.url, targetFile, total)
            }
        } else {
            downloadSingleStream(id, initial.url, targetFile, total)
        }

        coroutineContext.ensureActive()
        val exportedPath = exportToPublicDownloads(targetFile, initial.fileName, initial.mimeType)
        partDir(id).deleteRecursively()

        updateTask(id) {
            it.copy(
                status = DownloadStatus.COMPLETED,
                downloadedBytes = if (total > 0L) total else targetFile.length(),
                speedBytesPerSec = 0L,
                localPath = exportedPath
            )
        }
        postNotification(id, initial.fileName, "Download complete", ongoing = false)
    }

    private fun probeRemote(url: String): Pair<Long, Boolean> {
        val req = Request.Builder().url(url).head().build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use -1L to false
                val len = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                val acceptRanges = resp.header("Accept-Ranges")?.equals("bytes", ignoreCase = true) == true
                len to acceptRanges
            }
        }.getOrDefault(-1L to false)
    }

    private suspend fun downloadSegmented(
        id: String,
        url: String,
        output: File,
        totalBytes: Long,
        segments: Int
    ) = coroutineScope {
        RandomAccessFile(output, "rw").use { raf -> raf.setLength(totalBytes) }
        val downloaded = AtomicLong(0L)
        val chunkSize = totalBytes / segments
        val progressJob = launch {
            var lastBytes = 0L
            while (isActive) {
                delay(500L)
                val nowBytes = downloaded.get()
                val speed = ((nowBytes - lastBytes) * 2L).coerceAtLeast(0L)
                lastBytes = nowBytes
                updateTask(id) { it.copy(downloadedBytes = nowBytes, speedBytesPerSec = speed) }
            }
        }
        try {
            (0 until segments).map { idx ->
                val start = idx * chunkSize
                val end = if (idx == segments - 1) totalBytes - 1 else (start + chunkSize - 1)
                async {
                    val req = Request.Builder()
                        .url(url)
                        .addHeader("Range", "bytes=$start-$end")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.code != 206) {
                            if (resp.code == 200) throw RangeIgnoredException()
                            error("HTTP ${resp.code}")
                        }
                        val body = resp.body ?: error("Empty response body")
                        body.byteStream().use { input ->
                            RandomAccessFile(output, "rw").use { raf ->
                                raf.seek(start)
                                val buf = ByteArray(16 * 1024)
                                while (isActive) {
                                    val read = input.read(buf)
                                    if (read <= 0) break
                                    raf.write(buf, 0, read)
                                    downloaded.addAndGet(read.toLong())
                                }
                            }
                        }
                    }
                }
            }.awaitAll()
        } finally {
            progressJob.cancel()
        }
    }

    private suspend fun downloadSingleStream(
        id: String,
        url: String,
        output: File,
        totalBytes: Long
    ) = coroutineScope {
        val existingLen = if (output.exists()) output.length() else 0L
        val reqBuilder = Request.Builder().url(url)
        if (existingLen > 0L && totalBytes > existingLen) {
            reqBuilder.addHeader("Range", "bytes=$existingLen-")
        }
        client.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = resp.body ?: error("Empty response body")
            val append = resp.code == 206 && existingLen > 0L
            var current = if (append) existingLen else 0L
            var lastTick = System.currentTimeMillis()
            var lastBytes = current
            RandomAccessFile(output, "rw").use { raf ->
                if (append) raf.seek(existingLen) else raf.setLength(0L)
                body.byteStream().use { input ->
                    val buf = ByteArray(16 * 1024)
                    while (isActive) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        raf.write(buf, 0, read)
                        current += read
                        val now = System.currentTimeMillis()
                        if (now - lastTick >= 500L) {
                            val speed = ((current - lastBytes) * 1000L / (now - lastTick).coerceAtLeast(1L))
                            lastTick = now
                            lastBytes = current
                            updateTask(id) { it.copy(downloadedBytes = current, speedBytesPerSec = speed) }
                        }
                    }
                }
            }
            updateTask(id) { it.copy(downloadedBytes = current) }
        }
    }

    private fun exportToPublicDownloads(source: File, fileName: String, mimeType: String): String {
        val resolver = appContext.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Orbit")
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
            resolver.openOutputStream(uri)?.use { out ->
                source.inputStream().use { it.copyTo(out) }
            }
            return uri.toString()
        }
        val fallback = File(appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)
        source.copyTo(fallback, overwrite = true)
        return fallback.absolutePath
    }

    private fun partDir(id: String): File = File(appContext.cacheDir, "adm_parts/$id")

    private fun upsertTask(task: DownloadTask) {
        dbHelper.upsert(task)
        _tasks.update { list -> listOf(task) + list.filterNot { it.id == task.id } }
    }

    private fun updateTask(id: String, transform: (DownloadTask) -> DownloadTask) {
        var updated: DownloadTask? = null
        _tasks.update { list ->
            list.map {
                if (it.id == id) transform(it).also { next -> updated = next } else it
            }
        }
        updated?.let { dbHelper.upsert(it) }
    }

    private fun postNotification(id: String, title: String, text: String, ongoing: Boolean) {
        val nm = notificationManager ?: return
        runCatching {
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "Downloads", NotificationManager.IMPORTANCE_LOW)
                )
            }
            val notif = NotificationCompat.Builder(appContext, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(text)
                .setOngoing(ongoing)
                .setAutoCancel(!ongoing)
                .build()
            nm.notify(id.hashCode(), notif)
        }
    }

    private class RangeIgnoredException : Exception()

    companion object {
        private const val CHANNEL_ID = "orbit_downloads"

        @Volatile
        private var instance: OrbitDownloadManager? = null

        fun getInstance(context: Context): OrbitDownloadManager {
            return instance ?: synchronized(this) {
                instance ?: OrbitDownloadManager(context.applicationContext).also { instance = it }
            }
        }

        fun guessFileName(url: String): String {
            val path = url.substringBefore('?').substringBefore('#')
            val last = path.substringAfterLast('/').trim()
            return if (last.contains('.')) last else "download_${System.currentTimeMillis()}.bin"
        }

        fun sanitizeFileName(raw: String): String =
            raw.replace(Regex("""[\\/:*?"<>|]"""), "_").ifBlank { "download.bin" }
    }
}

private class DownloadDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "orbit_downloads.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE $TABLE (
                id TEXT PRIMARY KEY,
                url TEXT NOT NULL,
                file_name TEXT NOT NULL,
                mime_type TEXT NOT NULL,
                total_bytes INTEGER NOT NULL,
                downloaded_bytes INTEGER NOT NULL,
                status TEXT NOT NULL,
                segments INTEGER NOT NULL,
                supports_range INTEGER NOT NULL,
                local_path TEXT,
                error_message TEXT,
                created_at INTEGER NOT NULL
            )"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun loadAll(): List<DownloadTask> {
        val result = mutableListOf<DownloadTask>()
        readableDatabase.query(TABLE, null, null, null, null, null, "created_at DESC").use { c ->
            while (c.moveToNext()) {
                val rawStatus = c.getString(c.getColumnIndexOrThrow("status"))
                val status = runCatching { DownloadStatus.valueOf(rawStatus) }.getOrDefault(DownloadStatus.FAILED)
                val normalizedStatus = if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED) {
                    DownloadStatus.PAUSED
                } else status
                result += DownloadTask(
                    id = c.getString(c.getColumnIndexOrThrow("id")),
                    url = c.getString(c.getColumnIndexOrThrow("url")),
                    fileName = c.getString(c.getColumnIndexOrThrow("file_name")),
                    mimeType = c.getString(c.getColumnIndexOrThrow("mime_type")),
                    totalBytes = c.getLong(c.getColumnIndexOrThrow("total_bytes")),
                    downloadedBytes = c.getLong(c.getColumnIndexOrThrow("downloaded_bytes")),
                    status = normalizedStatus,
                    segments = c.getInt(c.getColumnIndexOrThrow("segments")),
                    supportsRange = c.getInt(c.getColumnIndexOrThrow("supports_range")) == 1,
                    localPath = c.getString(c.getColumnIndexOrThrow("local_path")),
                    errorMessage = c.getString(c.getColumnIndexOrThrow("error_message")),
                    createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
                )
            }
        }
        return result
    }

    fun upsert(task: DownloadTask) {
        val cv = ContentValues().apply {
            put("id", task.id)
            put("url", task.url)
            put("file_name", task.fileName)
            put("mime_type", task.mimeType)
            put("total_bytes", task.totalBytes)
            put("downloaded_bytes", task.downloadedBytes)
            put("status", task.status.name)
            put("segments", task.segments)
            put("supports_range", if (task.supportsRange) 1 else 0)
            put("local_path", task.localPath)
            put("error_message", task.errorMessage)
            put("created_at", task.createdAt)
        }
        writableDatabase.insertWithOnConflict(TABLE, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun delete(id: String) {
        writableDatabase.delete(TABLE, "id = ?", arrayOf(id))
    }

    companion object {
        const val TABLE = "downloads"
    }
}
