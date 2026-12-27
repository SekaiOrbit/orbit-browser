package com.sekaiorbit.browser.data

import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class GrabberCategory(val label: String) {
    ALL("All"),
    VIDEO("Video"),
    IMAGE("Image"),
    AUDIO("Audio"),
    DOCUMENT("Docs"),
    ARCHIVE("Archives"),
    OTHER("Other"),
}

data class GrabbedItem(
    val url: String,
    val fileName: String,
    val extension: String,
    val category: GrabberCategory,
    val sizeBytes: Long = -1L,
    val sourcePageUrl: String,
)

data class GrabberState(
    val rootUrl: String = "",
    val isScanning: Boolean = false,
    val depth: Int = 1,
    val pagesScanned: Int = 0,
    val items: List<GrabbedItem> = emptyList(),
    val error: String? = null,
)

/**
 * Crawls same-host HTML pages up to a bounded depth and discovers downloadable media/resources.
 */
class WebGrabberRepository(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private var scanJob: Job? = null

    private val _state = MutableStateFlow(GrabberState())
    val state: StateFlow<GrabberState> = _state.asStateFlow()

    fun scan(startUrl: String, maxDepth: Int = 1) {
        val trimmedUrl = startUrl.trim()
        val clampedDepth = maxDepth.coerceIn(MIN_DEPTH, MAX_DEPTH)

        scanJob?.cancel()
        scanJob = null

        if (!isValidHttpUrl(trimmedUrl)) {
            _state.value = GrabberState(
                rootUrl = trimmedUrl,
                isScanning = false,
                depth = clampedDepth,
                pagesScanned = 0,
                items = emptyList(),
                error = "Only http:// and https:// URLs can be scanned.",
            )
            return
        }

        _state.value = GrabberState(
            rootUrl = trimmedUrl,
            isScanning = true,
            depth = clampedDepth,
            pagesScanned = 0,
            items = emptyList(),
            error = null,
        )

        scanJob = scope.launch {
            try {
                runScan(trimmedUrl, clampedDepth)
            } catch (e: CancellationException) {
                _state.update { it.copy(isScanning = false) }
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isScanning = false,
                        error = e.message ?: "Scan failed.",
                    )
                }
            }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        _state.update { it.copy(isScanning = false) }
    }

    fun clear() {
        scanJob?.cancel()
        scanJob = null
        _state.value = GrabberState()
    }

    private suspend fun runScan(startUrl: String, maxDepth: Int) = withContext(ioDispatcher) {
        val queue = ArrayDeque<Pair<String, Int>>()
        val visitedPages = LinkedHashSet<String>()
        val discoveredItems = LinkedHashMap<String, GrabbedItem>()

        queue.addLast(startUrl to 1)
        visitedPages.add(startUrl)

        var pagesScanned = 0

        while (queue.isNotEmpty() && pagesScanned < MAX_PAGES) {
            ensureActive()
            val (pageUrl, currentDepth) = queue.removeFirst()
            val html = fetchHtml(pageUrl) ?: continue
            pagesScanned++

            val extractedUrls = extractResourceUrls(html, pageUrl)
            for (resourceUrl in extractedUrls) {
                val ext = extractExtension(resourceUrl)
                if (ext in SUPPORTED_EXTENSIONS) {
                    if (!discoveredItems.containsKey(resourceUrl)) {
                        discoveredItems[resourceUrl] = GrabbedItem(
                            url = resourceUrl,
                            fileName = extractFileName(resourceUrl),
                            extension = ext,
                            category = classifyExtension(ext),
                            sizeBytes = -1L,
                            sourcePageUrl = pageUrl,
                        )
                    }
                } else if (
                    currentDepth < maxDepth &&
                    isSameHost(startUrl, resourceUrl) &&
                    !visitedPages.contains(resourceUrl) &&
                    visitedPages.size < MAX_PAGES * 2
                ) {
                    visitedPages.add(resourceUrl)
                    queue.addLast(resourceUrl to (currentDepth + 1))
                }
            }

            _state.update {
                it.copy(
                    pagesScanned = pagesScanned,
                    items = discoveredItems.values.toList(),
                )
            }
        }

        // Probe Content-Length via HEAD for up to the first 30 discovered items.
        val keysToProbe = discoveredItems.keys.take(MAX_HEAD_PROBES)
        for (url in keysToProbe) {
            ensureActive()
            val size = probeContentLength(url)
            if (size > 0L) {
                val existing = discoveredItems[url] ?: continue
                discoveredItems[url] = existing.copy(sizeBytes = size)
            }
        }

        _state.update {
            it.copy(
                isScanning = false,
                pagesScanned = pagesScanned,
                items = discoveredItems.values.toList(),
            )
        }
    }

    private fun fetchHtml(pageUrl: String): String? {
        return runCatching {
            val conn = (URL(pageUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val contentType = conn.contentType?.lowercase().orEmpty()
                if (contentType.isNotEmpty() && !contentType.contains("html") && !contentType.contains("text/plain")) {
                    return@runCatching null
                }
                conn.inputStream.bufferedReader().use { reader ->
                    val sb = StringBuilder()
                    val buffer = CharArray(8192)
                    while (sb.length < MAX_HTML_CHARS) {
                        val toRead = minOf(buffer.size, MAX_HTML_CHARS - sb.length)
                        val read = reader.read(buffer, 0, toRead)
                        if (read <= 0) break
                        sb.append(buffer, 0, read)
                    }
                    sb.toString()
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun probeContentLength(resourceUrl: String): Long {
        return runCatching {
            val conn = (URL(resourceUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = HEAD_TIMEOUT_MS
                readTimeout = HEAD_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                if (conn.responseCode in 200..299) {
                    conn.contentLengthLong.takeIf { it > 0L } ?: -1L
                } else {
                    -1L
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(-1L)
    }

    companion object {
        private const val MIN_DEPTH = 1
        private const val MAX_DEPTH = 3
        private const val MAX_PAGES = 25
        private const val MAX_HEAD_PROBES = 30
        private const val CONNECT_TIMEOUT_MS = 8_000
        private const val READ_TIMEOUT_MS = 10_000
        private const val HEAD_TIMEOUT_MS = 4_000
        private const val MAX_HTML_CHARS = 512_000
        private const val USER_AGENT = "Mozilla/5.0 (Android 10; Mobile) OrbitBrowser/1.0"

        private val VIDEO_EXTENSIONS = setOf("mp4", "webm", "mkv", "m4v", "mov", "m3u8", "mpd")
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "gif", "webp", "svg", "avif")
        private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "aac", "ogg", "opus", "flac", "wav")
        private val DOCUMENT_EXTENSIONS = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "epub", "csv")
        private val ARCHIVE_EXTENSIONS = setOf("zip", "rar", "7z", "tar", "gz", "apk")
        private val SUBTITLE_EXTENSIONS = setOf("vtt", "srt")

        private val SUPPORTED_EXTENSIONS =
            VIDEO_EXTENSIONS + IMAGE_EXTENSIONS + AUDIO_EXTENSIONS + DOCUMENT_EXTENSIONS + ARCHIVE_EXTENSIONS + SUBTITLE_EXTENSIONS

        private val BLOCKED_RAW_SCHEMES = listOf(
            "javascript:",
            "data:",
            "mailto:",
            "tel:",
            "blob:",
            "about:",
            "intent:",
            "file:",
        )

        private val ATTRIBUTE_URL_REGEX = Regex(
            pattern = """\b(?:href|src|poster|data-src)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'=<>`]+))""",
            options = setOf(RegexOption.IGNORE_CASE),
        )

        fun classifyExtension(ext: String): GrabberCategory {
            val normalized = ext.trim().lowercase().removePrefix(".")
            return when (normalized) {
                in VIDEO_EXTENSIONS -> GrabberCategory.VIDEO
                in IMAGE_EXTENSIONS -> GrabberCategory.IMAGE
                in AUDIO_EXTENSIONS -> GrabberCategory.AUDIO
                in DOCUMENT_EXTENSIONS -> GrabberCategory.DOCUMENT
                in ARCHIVE_EXTENSIONS -> GrabberCategory.ARCHIVE
                else -> GrabberCategory.OTHER
            }
        }

        fun extractResourceUrls(html: String, baseUrl: String): List<String> {
            val baseUri = runCatching { URI(baseUrl.trim()) }.getOrNull() ?: return emptyList()
            val results = LinkedHashSet<String>()

            for (match in ATTRIBUTE_URL_REGEX.findAll(html)) {
                val rawValue = (match.groupValues[1].ifEmpty {
                    match.groupValues[2].ifEmpty { match.groupValues[3] }
                }).trim()

                if (rawValue.isEmpty() || rawValue.startsWith("#")) continue
                val lower = rawValue.lowercase()
                if (BLOCKED_RAW_SCHEMES.any { lower.startsWith(it) }) continue

                val resolved = runCatching { baseUri.resolve(rawValue) }.getOrNull() ?: continue
                val scheme = resolved.scheme?.lowercase() ?: continue
                if ((scheme == "http" || scheme == "https") && !resolved.host.isNullOrBlank()) {
                    val clean = runCatching {
                        URI(
                            scheme,
                            resolved.rawAuthority,
                            resolved.rawPath,
                            resolved.rawQuery,
                            null,
                        ).toASCIIString()
                    }.getOrElse { resolved.toString().substringBefore('#') }
                    results.add(clean)
                }
            }

            return results.toList()
        }

        fun isSameHost(a: String, b: String): Boolean {
            val hostA = runCatching { URI(a.trim()).host }.getOrNull()?.lowercase()
            val hostB = runCatching { URI(b.trim()).host }.getOrNull()?.lowercase()
            return !hostA.isNullOrBlank() && !hostB.isNullOrBlank() && hostA == hostB
        }

        internal fun isValidHttpUrl(url: String): Boolean {
            val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return false
            val scheme = uri.scheme?.lowercase() ?: return false
            return (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        }

        private fun extractExtension(url: String): String {
            val path = runCatching { URI(url).path }.getOrNull()
                ?: url.substringBefore('?').substringBefore('#')
            val lastSegment = path.substringAfterLast('/', "")
            val dotIndex = lastSegment.lastIndexOf('.')
            if (dotIndex <= 0 || dotIndex == lastSegment.length - 1) return ""
            return lastSegment.substring(dotIndex + 1).lowercase()
        }

        private fun extractFileName(url: String): String {
            val path = runCatching { URI(url).path }.getOrNull()
                ?: url.substringBefore('?').substringBefore('#')
            val segment = path.substringAfterLast('/', "").trim()
            return segment.ifEmpty { "resource" }
        }
    }
}
