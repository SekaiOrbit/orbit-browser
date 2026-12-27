package com.sekaiorbit.browser.data

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

enum class AdmStatus {
    QUEUED,
    SCHEDULED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELED,
}

data class AdmTask(
    val id: String,
    val url: String,
    val fileName: String,
    val mimeType: String,
    val totalBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val threads: Int = 4,
    val status: AdmStatus = AdmStatus.QUEUED,
    val scheduledAtMs: Long? = null,
    val destinationUri: String? = null,
    val localPath: String? = null,
    val error: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class AdmConfig(
    val defaultThreads: Int = 4,
    val speedLimitKbps: Int = 0,
    val customFolderUri: String? = null,
    val wifiOnly: Boolean = false,
)

data class AdmByteRange(
    val partIndex: Int,
    val start: Long,
    val end: Long,
) {
    val length: Long get() = (end - start + 1L).coerceAtLeast(0L)
}

internal interface AdmStore {
    fun loadTasks(): List<AdmTask>
    fun saveTasks(tasks: List<AdmTask>)
    fun loadConfig(): AdmConfig
    fun saveConfig(config: AdmConfig)
}

private class SharedPrefsAdmStore(context: Context) : AdmStore {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadTasks(): List<AdmTask> {
        val raw = prefs.getString(KEY_TASKS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val statusName = obj.optString("status", AdmStatus.QUEUED.name)
                    val status = runCatching { AdmStatus.valueOf(statusName) }.getOrDefault(AdmStatus.QUEUED)
                    val normalizedStatus = if (status == AdmStatus.DOWNLOADING) AdmStatus.PAUSED else status
                    add(
                        AdmTask(
                            id = obj.getString("id"),
                            url = obj.getString("url"),
                            fileName = obj.getString("fileName"),
                            mimeType = obj.optString("mimeType", ""),
                            totalBytes = obj.optLong("totalBytes", -1L),
                            downloadedBytes = obj.optLong("downloadedBytes", 0L),
                            speedBytesPerSec = 0L,
                            threads = obj.optInt("threads", 4).coerceIn(1, AdmDownloadManager.MAX_THREADS),
                            status = normalizedStatus,
                            scheduledAtMs = if (obj.isNull("scheduledAtMs")) null else obj.optLong("scheduledAtMs"),
                            destinationUri = obj.optString("destinationUri", "").ifBlank { null },
                            localPath = obj.optString("localPath", "").ifBlank { null },
                            error = obj.optString("error", "").ifBlank { null },
                            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    override fun saveTasks(tasks: List<AdmTask>) {
        val array = JSONArray()
        tasks.forEach { task ->
            array.put(
                JSONObject().apply {
                    put("id", task.id)
                    put("url", task.url)
                    put("fileName", task.fileName)
                    put("mimeType", task.mimeType)
                    put("totalBytes", task.totalBytes)
                    put("downloadedBytes", task.downloadedBytes)
                    put("speedBytesPerSec", task.speedBytesPerSec)
                    put("threads", task.threads)
                    put("status", task.status.name)
                    if (task.scheduledAtMs != null) put("scheduledAtMs", task.scheduledAtMs) else put("scheduledAtMs", JSONObject.NULL)
                    put("destinationUri", task.destinationUri ?: JSONObject.NULL)
                    put("localPath", task.localPath ?: JSONObject.NULL)
                    put("error", task.error ?: JSONObject.NULL)
                    put("createdAtMs", task.createdAtMs)
                }
            )
        }
        prefs.edit().putString(KEY_TASKS, array.toString()).apply()
    }

    override fun loadConfig(): AdmConfig {
        val raw = prefs.getString(KEY_CONFIG, null) ?: return AdmConfig()
        return runCatching {
            val obj = JSONObject(raw)
            AdmConfig(
                defaultThreads = obj.optInt("defaultThreads", 4).coerceIn(1, AdmDownloadManager.MAX_THREADS),
                speedLimitKbps = obj.optInt("speedLimitKbps", 0).coerceAtLeast(0),
                customFolderUri = obj.optString("customFolderUri", "").ifBlank { null },
                wifiOnly = obj.optBoolean("wifiOnly", false),
            )
        }.getOrDefault(AdmConfig())
    }

    override fun saveConfig(config: AdmConfig) {
        val obj = JSONObject().apply {
            put("defaultThreads", config.defaultThreads.coerceIn(1, AdmDownloadManager.MAX_THREADS))
            put("speedLimitKbps", config.speedLimitKbps.coerceAtLeast(0))
            put("customFolderUri", config.customFolderUri ?: JSONObject.NULL)
            put("wifiOnly", config.wifiOnly)
        }
        prefs.edit().putString(KEY_CONFIG, obj.toString()).apply()
    }

    private companion object {
        const val PREFS_NAME = "orbit_adm_prefs"
        const val KEY_TASKS = "adm_tasks_json"
        const val KEY_CONFIG = "adm_config_json"
    }
}

/**
 * Advanced Download Manager (ADM) core supporting multi-part parallel downloads,
 * pause/resume via HTTP Range requests, speed throttling, scheduled starts, and
 * categorized Orbit/Downloads or SAF custom folder output.
 */
class AdmDownloadManager internal constructor(
    private val store: AdmStore,
    private val appContext: Context?,
    private val autoStartDownloads: Boolean,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    constructor(context: Context) : this(
        store = SharedPrefsAdmStore(context.applicationContext),
        appContext = context.applicationContext,
        autoStartDownloads = true,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val stateLock = Any()

    private val _config = MutableStateFlow(store.loadConfig())
    val config: StateFlow<AdmConfig> = _config.asStateFlow()

    private val _tasks = MutableStateFlow(store.loadTasks())
    val tasks: StateFlow<List<AdmTask>> = _tasks.asStateFlow()

    init {
        if (autoStartDownloads) {
            _tasks.value.forEach { task ->
                when (task.status) {
                    AdmStatus.QUEUED -> launchTaskJob(task.id, delayMs = 0L)
                    AdmStatus.SCHEDULED -> {
                        val targetMs = task.scheduledAtMs ?: clockMs()
                        launchTaskJob(task.id, delayMs = (targetMs - clockMs()).coerceAtLeast(0L))
                    }
                    else -> Unit
                }
            }
        }
    }

    fun release() {
        scope.cancel()
    }

    fun updateConfig(transform: (AdmConfig) -> AdmConfig) {
        synchronized(stateLock) {
            _config.update { current ->
                val updated = transform(current).let { cfg ->
                    cfg.copy(
                        defaultThreads = cfg.defaultThreads.coerceIn(1, MAX_THREADS),
                        speedLimitKbps = cfg.speedLimitKbps.coerceAtLeast(0),
                        customFolderUri = cfg.customFolderUri?.takeIf { it.isNotBlank() },
                    )
                }
                store.saveConfig(updated)
                updated
            }
        }
    }

    fun enqueue(
        url: String,
        fileName: String? = null,
        mimeType: String? = null,
        threads: Int = _config.value.defaultThreads,
        startPaused: Boolean = false,
        scheduledDelayMinutes: Int = 0,
    ): String {
        val trimmedUrl = url.trim()
        val id = UUID.randomUUID().toString()
        val resolvedName = DownloadRepository.sanitizeFileName(
            fileName?.takeIf { it.isNotBlank() } ?: deriveFileNameFromUrl(trimmedUrl)
        )
        val clampedThreads = threads.coerceIn(1, MAX_THREADS)
        val now = clockMs()

        val initialStatus: AdmStatus
        val scheduledAt: Long?
        when {
            !isSupportedHttpUrl(trimmedUrl) -> {
                initialStatus = AdmStatus.FAILED
                scheduledAt = null
            }
            startPaused -> {
                initialStatus = AdmStatus.PAUSED
                scheduledAt = null
            }
            scheduledDelayMinutes > 0 -> {
                initialStatus = AdmStatus.SCHEDULED
                scheduledAt = now + scheduledDelayMinutes * 60_000L
            }
            else -> {
                initialStatus = AdmStatus.QUEUED
                scheduledAt = null
            }
        }

        val task = AdmTask(
            id = id,
            url = trimmedUrl,
            fileName = resolvedName,
            mimeType = mimeType.orEmpty().trim(),
            threads = clampedThreads,
            status = initialStatus,
            scheduledAtMs = scheduledAt,
            error = if (!isSupportedHttpUrl(trimmedUrl)) "Unsupported URL scheme" else null,
            createdAtMs = now,
        )

        updateTasks { current -> listOf(task) + current }

        if (autoStartDownloads && (initialStatus == AdmStatus.QUEUED || initialStatus == AdmStatus.SCHEDULED)) {
            val delayMs = if (scheduledAt != null) (scheduledAt - now).coerceAtLeast(0L) else 0L
            launchTaskJob(id, delayMs)
        }

        return id
    }

    fun pause(taskId: String) {
        activeJobs.remove(taskId)?.cancel(CancellationException(REASON_PAUSED))
        updateTask(taskId) { task ->
            if (task.status == AdmStatus.COMPLETED || task.status == AdmStatus.CANCELED) {
                task
            } else {
                task.copy(status = AdmStatus.PAUSED, speedBytesPerSec = 0L)
            }
        }
    }

    fun resume(taskId: String) {
        val current = _tasks.value.firstOrNull { it.id == taskId } ?: return
        if (current.status != AdmStatus.PAUSED &&
            current.status != AdmStatus.FAILED &&
            current.status != AdmStatus.QUEUED
        ) {
            return
        }
        updateTask(taskId) { task ->
            task.copy(
                status = AdmStatus.QUEUED,
                scheduledAtMs = null,
                speedBytesPerSec = 0L,
                error = null,
            )
        }
        if (autoStartDownloads) {
            launchTaskJob(taskId, delayMs = 0L)
        }
    }

    fun cancel(taskId: String) {
        activeJobs.remove(taskId)?.cancel(CancellationException(REASON_CANCELED))
        cleanupPartDir(taskId)
        updateTask(taskId) { task ->
            if (task.status == AdmStatus.COMPLETED) {
                task
            } else {
                task.copy(
                    status = AdmStatus.CANCELED,
                    speedBytesPerSec = 0L,
                    scheduledAtMs = null,
                )
            }
        }
    }

    fun remove(taskId: String) {
        activeJobs.remove(taskId)?.cancel(CancellationException(REASON_CANCELED))
        cleanupPartDir(taskId)
        updateTasks { current -> current.filterNot { it.id == taskId } }
    }

    fun openTask(taskId: String): Boolean {
        val context = appContext ?: return false
        val task = _tasks.value.firstOrNull { it.id == taskId } ?: return false
        val targetUri = task.destinationUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
        if (targetUri != null) {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(targetUri, task.mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(viewIntent) }.isSuccess) {
                return true
            }
        }
        val fallbackIntent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(fallbackIntent) }.isSuccess
    }

    private fun launchTaskJob(taskId: String, delayMs: Long) {
        activeJobs.remove(taskId)?.cancel()
        val job = scope.launch {
            try {
                if (delayMs > 0L) {
                    delay(delayMs)
                }
                executeDownload(taskId)
            } catch (ce: CancellationException) {
                val reason = ce.message
                if (reason != REASON_PAUSED && reason != REASON_CANCELED) {
                    // External cancellation; leave state as-is or paused
                    updateTask(taskId) { task ->
                        if (task.status == AdmStatus.DOWNLOADING) {
                            task.copy(status = AdmStatus.PAUSED, speedBytesPerSec = 0L)
                        } else {
                            task
                        }
                    }
                }
            } catch (t: Throwable) {
                updateTask(taskId) { task ->
                    if (task.status == AdmStatus.PAUSED || task.status == AdmStatus.CANCELED) {
                        task
                    } else {
                        task.copy(
                            status = AdmStatus.FAILED,
                            speedBytesPerSec = 0L,
                            error = t.message ?: t.javaClass.simpleName,
                        )
                    }
                }
            } finally {
                activeJobs.remove(taskId)
            }
        }
        activeJobs[taskId] = job
    }

    private suspend fun executeDownload(taskId: String) {
        val task = _tasks.value.firstOrNull { it.id == taskId } ?: return
        if (task.status == AdmStatus.PAUSED || task.status == AdmStatus.CANCELED || task.status == AdmStatus.COMPLETED) {
            return
        }

        if (_config.value.wifiOnly && !isWifiConnected()) {
            updateTask(taskId) {
                it.copy(
                    status = AdmStatus.PAUSED,
                    speedBytesPerSec = 0L,
                    error = "Waiting for Wi-Fi connection",
                )
            }
            return
        }

        val probe = probeRemoteFile(task.url)
        val resolvedMime = task.mimeType.ifBlank { probe.mimeType }
        updateTask(taskId) {
            it.copy(
                status = AdmStatus.DOWNLOADING,
                totalBytes = probe.totalBytes,
                mimeType = resolvedMime,
                scheduledAtMs = null,
                error = null,
            )
        }

        val partDir = ensurePartDir(taskId)
        val useMultipart = probe.totalBytes > MULTIPART_THRESHOLD_BYTES &&
            probe.acceptRanges &&
            task.threads > 1

        val mergedTempFile = if (useMultipart) {
            downloadMultipart(taskId, task.url, probe.totalBytes, task.threads, partDir)
        } else {
            downloadSingleStream(taskId, task.url, probe.totalBytes, probe.acceptRanges, partDir)
        }

        currentCoroutineContext().ensureActive()
        val savedTarget = saveCompletedFile(
            sourceFile = mergedTempFile,
            fileName = task.fileName,
            mimeType = resolvedMime,
        )

        cleanupPartDir(taskId)

        val finalSize = probe.totalBytes.takeIf { it > 0L } ?: mergedTempFile.length()
        updateTask(taskId) {
            it.copy(
                status = AdmStatus.COMPLETED,
                totalBytes = finalSize,
                downloadedBytes = finalSize,
                speedBytesPerSec = 0L,
                destinationUri = savedTarget.destinationUri,
                localPath = savedTarget.localPath,
                error = null,
            )
        }
    }

    private data class ProbeResult(
        val totalBytes: Long,
        val acceptRanges: Boolean,
        val mimeType: String,
    )

    private fun probeRemoteFile(urlString: String): ProbeResult {
        val headConn = openConnection(urlString, method = "HEAD")
        try {
            val code = headConn.responseCode
            if (code in 200..399) {
                val len = headConn.contentLengthLong
                val acceptRanges = headConn.getHeaderField("Accept-Ranges")
                    ?.contains("bytes", ignoreCase = true) == true
                val mime = cleanMimeType(headConn.contentType)
                if (len > 0L) {
                    return ProbeResult(totalBytes = len, acceptRanges = acceptRanges, mimeType = mime)
                }
            }
        } finally {
            headConn.disconnect()
        }

        // Fallback probe with GET Range: bytes=0-0
        val rangeConn = openConnection(urlString, method = "GET") {
            setRequestProperty("Range", "bytes=0-0")
        }
        try {
            val code = rangeConn.responseCode
            val mime = cleanMimeType(rangeConn.contentType)
            if (code == HttpURLConnection.HTTP_PARTIAL) {
                val contentRange = rangeConn.getHeaderField("Content-Range").orEmpty()
                val total = contentRange.substringAfterLast('/', "").toLongOrNull() ?: -1L
                return ProbeResult(totalBytes = total, acceptRanges = true, mimeType = mime)
            }
            val len = rangeConn.contentLengthLong
            val acceptRanges = rangeConn.getHeaderField("Accept-Ranges")
                ?.contains("bytes", ignoreCase = true) == true
            return ProbeResult(totalBytes = len, acceptRanges = acceptRanges, mimeType = mime)
        } finally {
            rangeConn.disconnect()
        }
    }

    private suspend fun downloadMultipart(
        taskId: String,
        urlString: String,
        totalBytes: Long,
        threads: Int,
        partDir: File,
    ): File {
        val ranges = calculateChunkRanges(totalBytes, threads)
        val totalDownloaded = AtomicLong(0L)
        val rateLimiter = SpeedLimiter { _config.value.speedLimitKbps }

        // Seed already-downloaded bytes from existing part files for resume
        val initialBytes = ranges.sumOf { range ->
            val partFile = File(partDir, "part_${range.partIndex}.tmp")
            if (partFile.exists()) partFile.length().coerceAtMost(range.length) else 0L
        }
        totalDownloaded.set(initialBytes)

        val progressJob = scope.launchProgressReporter(taskId, totalDownloaded)
        try {
            coroutineScope {
                ranges.map { range ->
                    async(Dispatchers.IO) {
                        val partFile = File(partDir, "part_${range.partIndex}.tmp")
                        val existing = if (partFile.exists()) partFile.length() else 0L
                        if (existing >= range.length) {
                            return@async
                        }
                        val requestStart = range.start + existing
                        val conn = openConnection(urlString, method = "GET") {
                            setRequestProperty("Range", "bytes=$requestStart-${range.end}")
                        }
                        try {
                            val code = conn.responseCode
                            if (code != HttpURLConnection.HTTP_PARTIAL && code != HttpURLConnection.HTTP_OK) {
                                error("HTTP $code for part ${range.partIndex}")
                            }
                            val append = code == HttpURLConnection.HTTP_PARTIAL && existing > 0L
                            if (!append && existing > 0L) {
                                totalDownloaded.addAndGet(-existing)
                            }
                            BufferedInputStream(conn.inputStream, BUFFER_SIZE).use { input ->
                                BufferedOutputStream(FileOutputStream(partFile, append), BUFFER_SIZE).use { output ->
                                    val buffer = ByteArray(BUFFER_SIZE)
                                    while (true) {
                                        ensureActive()
                                        val read = input.read(buffer)
                                        if (read <= 0) break
                                        output.write(buffer, 0, read)
                                        totalDownloaded.addAndGet(read.toLong())
                                        rateLimiter.consume(read)
                                    }
                                    output.flush()
                                }
                            }
                        } finally {
                            conn.disconnect()
                        }
                    }
                }.awaitAll()
            }
        } finally {
            progressJob.cancel()
        }

        currentCoroutineContext().ensureActive()
        val mergedFile = File(partDir, "merged.tmp")
        BufferedOutputStream(FileOutputStream(mergedFile), BUFFER_SIZE).use { out ->
            val buffer = ByteArray(BUFFER_SIZE)
            for (range in ranges) {
                val partFile = File(partDir, "part_${range.partIndex}.tmp")
                BufferedInputStream(FileInputStream(partFile), BUFFER_SIZE).use { input ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                    }
                }
            }
            out.flush()
        }
        return mergedFile
    }

    private suspend fun downloadSingleStream(
        taskId: String,
        urlString: String,
        totalBytes: Long,
        acceptRanges: Boolean,
        partDir: File,
    ): File = coroutineScope {
        val tempFile = File(partDir, "single.tmp")
        val existing = if (tempFile.exists()) tempFile.length() else 0L
        val canResume = acceptRanges && existing > 0L && (totalBytes <= 0L || existing < totalBytes)

        val totalDownloaded = AtomicLong(if (canResume) existing else 0L)
        val rateLimiter = SpeedLimiter { _config.value.speedLimitKbps }
        val progressJob = scope.launchProgressReporter(taskId, totalDownloaded)

        try {
            val conn = openConnection(urlString, method = "GET") {
                if (canResume) {
                    setRequestProperty("Range", "bytes=$existing-")
                }
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("HTTP $code")
                }
                val append = canResume && code == HttpURLConnection.HTTP_PARTIAL
                if (!append && existing > 0L) {
                    totalDownloaded.set(0L)
                }
                BufferedInputStream(conn.inputStream, BUFFER_SIZE).use { input ->
                    BufferedOutputStream(FileOutputStream(tempFile, append), BUFFER_SIZE).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            totalDownloaded.addAndGet(read.toLong())
                            rateLimiter.consume(read)
                        }
                        output.flush()
                    }
                }
            } finally {
                conn.disconnect()
            }
        } finally {
            progressJob.cancel()
        }
        tempFile
    }

    private fun CoroutineScope.launchProgressReporter(
        taskId: String,
        downloadedCounter: AtomicLong,
    ): Job = launch {
        var lastBytes = downloadedCounter.get()
        var lastTimeMs = System.currentTimeMillis()
        while (isActive) {
            delay(PROGRESS_INTERVAL_MS)
            val nowMs = System.currentTimeMillis()
            val currentBytes = downloadedCounter.get()
            val elapsedMs = (nowMs - lastTimeMs).coerceAtLeast(1L)
            val deltaBytes = (currentBytes - lastBytes).coerceAtLeast(0L)
            val speed = (deltaBytes * 1000L) / elapsedMs
            lastBytes = currentBytes
            lastTimeMs = nowMs

            updateTask(taskId) { task ->
                if (task.status == AdmStatus.DOWNLOADING) {
                    task.copy(downloadedBytes = currentBytes, speedBytesPerSec = speed)
                } else {
                    task
                }
            }
        }
    }

    private data class SavedTarget(
        val destinationUri: String?,
        val localPath: String?,
    )

    private fun saveCompletedFile(
        sourceFile: File,
        fileName: String,
        mimeType: String,
    ): SavedTarget {
        val context = appContext ?: return SavedTarget(null, sourceFile.absolutePath)
        val safeMime = mimeType.ifBlank { "application/octet-stream" }
        val customFolder = _config.value.customFolderUri

        if (!customFolder.isNullOrBlank()) {
            val treeUri = runCatching { Uri.parse(customFolder) }.getOrNull()
            if (treeUri != null) {
                val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(
                    treeUri,
                    DocumentsContract.getTreeDocumentId(treeUri),
                )
                val createdUri = runCatching {
                    DocumentsContract.createDocument(context.contentResolver, parentDocUri, safeMime, fileName)
                }.getOrNull()
                if (createdUri != null) {
                    val copied = runCatching {
                        val out = context.contentResolver.openOutputStream(createdUri, "w") ?: return@runCatching false
                        out.use { stream ->
                            FileInputStream(sourceFile).use { input -> copyStream(input, stream) }
                        }
                        true
                    }.getOrDefault(false)
                    if (copied) {
                        return SavedTarget(destinationUri = createdUri.toString(), localPath = null)
                    } else {
                        runCatching { DocumentsContract.deleteDocument(context.contentResolver, createdUri) }
                    }
                }
            }
        }

        val category = DownloadRepository.resolveSubfolder(fileName, safeMime)

        // Prefer MediaStore.Downloads on Android 10+ (minSdk 29)
        val mediaValues = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, safeMime)
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$category")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val insertedUri = runCatching {
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, mediaValues)
        }.getOrNull()

        if (insertedUri != null) {
            val copied = runCatching {
                resolver.openOutputStream(insertedUri, "w")?.use { out ->
                    FileInputStream(sourceFile).use { input -> copyStream(input, out) }
                }
                val doneValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(insertedUri, doneValues, null, null)
                true
            }.getOrDefault(false)

            if (copied) {
                return SavedTarget(destinationUri = insertedUri.toString(), localPath = null)
            } else {
                runCatching { resolver.delete(insertedUri, null, null) }
            }
        }

        // Fallback to app-specific external Downloads directory
        val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val targetDir = File(baseDir, category).apply { mkdirs() }
        val targetFile = uniqueFile(targetDir, fileName)
        FileInputStream(sourceFile).use { input ->
            FileOutputStream(targetFile).use { out -> copyStream(input, out) }
        }
        return SavedTarget(destinationUri = Uri.fromFile(targetFile).toString(), localPath = targetFile.absolutePath)
    }

    private fun isWifiConnected(): Boolean {
        val context = appContext ?: return true
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return@runCatching true
            val network = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        }.getOrDefault(true)
    }

    private fun ensurePartDir(taskId: String): File {
        val root = appContext?.cacheDir ?: File(System.getProperty("java.io.tmpdir") ?: "/tmp")
        return File(root, "adm_parts/$taskId").apply { mkdirs() }
    }

    private fun cleanupPartDir(taskId: String) {
        val root = appContext?.cacheDir ?: return
        runCatching { File(root, "adm_parts/$taskId").deleteRecursively() }
    }

    private fun openConnection(
        urlString: String,
        method: String,
        configure: HttpURLConnection.() -> Unit = {},
    ): HttpURLConnection {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "OrbitBrowser/1.0")
            configure()
        }
        conn.connect()
        return conn
    }

    private fun updateTasks(transform: (List<AdmTask>) -> List<AdmTask>) {
        synchronized(stateLock) {
            _tasks.update { current ->
                val updated = transform(current)
                store.saveTasks(updated)
                updated
            }
        }
    }

    private fun updateTask(taskId: String, transform: (AdmTask) -> AdmTask) {
        updateTasks { current ->
            current.map { if (it.id == taskId) transform(it) else it }
        }
    }

    private class SpeedLimiter(
        private val limitKbpsProvider: () -> Int,
    ) {
        private val lock = Any()
        private var windowStartMs = System.currentTimeMillis()
        private var bytesInWindow = 0L

        suspend fun consume(bytes: Int) {
            val kbps = limitKbpsProvider()
            if (kbps <= 0) return
            val maxBytesPerSec = kbps * 1024L
            var sleepMs = 0L
            synchronized(lock) {
                val now = System.currentTimeMillis()
                val elapsed = now - windowStartMs
                if (elapsed >= 1000L) {
                    windowStartMs = now
                    bytesInWindow = 0L
                }
                bytesInWindow += bytes
                if (bytesInWindow > maxBytesPerSec) {
                    sleepMs = (1000L - elapsed).coerceAtLeast(10L)
                }
            }
            if (sleepMs > 0L) {
                delay(sleepMs)
            }
        }
    }

    companion object {
        const val MAX_THREADS = 8
        const val MULTIPART_THRESHOLD_BYTES = 512_000L
        private const val BUFFER_SIZE = 16 * 1024
        private const val PROGRESS_INTERVAL_MS = 400L
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 20_000
        private const val REASON_PAUSED = "ADM_PAUSED"
        private const val REASON_CANCELED = "ADM_CANCELED"

        /**
         * Splits [totalBytes] into up to [threads] (clamped 1..8) contiguous inclusive byte ranges.
         */
        fun calculateChunkRanges(totalBytes: Long, threads: Int): List<AdmByteRange> {
            if (totalBytes <= 0L) return emptyList()
            val count = minOf(threads.coerceIn(1, MAX_THREADS).toLong(), totalBytes).toInt()
            val baseSize = totalBytes / count
            var offset = 0L
            return buildList(count) {
                for (i in 0 until count) {
                    val end = if (i == count - 1) totalBytes - 1L else offset + baseSize - 1L
                    add(AdmByteRange(partIndex = i, start = offset, end = end))
                    offset = end + 1L
                }
            }
        }

        internal fun isSupportedHttpUrl(url: String): Boolean {
            val lower = url.trim().lowercase()
            return lower.startsWith("https://") || lower.startsWith("http://")
        }

        internal fun deriveFileNameFromUrl(url: String): String {
            val path = runCatching { URL(url).path }.getOrNull().orEmpty()
            val candidate = path.substringAfterLast('/', "").substringBefore('?').substringBefore('#')
            return candidate.ifBlank { "download" }
        }

        private fun cleanMimeType(raw: String?): String =
            raw?.substringBefore(';')?.trim().orEmpty()

        private fun copyStream(input: InputStream, output: OutputStream) {
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                output.write(buffer, 0, read)
            }
            output.flush()
        }

        private fun uniqueFile(dir: File, fileName: String): File {
            var candidate = File(dir, fileName)
            if (!candidate.exists()) return candidate
            val base = fileName.substringBeforeLast('.', fileName)
            val ext = fileName.substringAfterLast('.', "")
            var index = 1
            while (candidate.exists()) {
                val nextName = if (ext.isNotEmpty()) "$base ($index).$ext" else "$base ($index)"
                candidate = File(dir, nextName)
                index++
            }
            return candidate
        }
    }
}
