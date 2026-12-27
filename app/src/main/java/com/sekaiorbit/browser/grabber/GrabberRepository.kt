package com.sekaiorbit.browser.grabber

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.ArrayDeque
import java.util.concurrent.TimeUnit

enum class GrabberCategory(val label: String) {
    ALL("All"),
    IMAGES("Images"),
    MEDIA("Media"),
    DOCUMENTS("Documents"),
    ARCHIVES("Archives"),
    PAGES("Pages")
}

data class GrabbedResource(
    val url: String,
    val title: String,
    val category: GrabberCategory,
    val sizeBytes: Long = -1L
)

object GrabberRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val linkRegex = Regex("""(?:href|src)\s*=\s*["']([^"'#]+)["']""", RegexOption.IGNORE_CASE)

    fun classifyUrl(url: String): GrabberCategory {
        val clean = url.substringBefore('?').substringBefore('#').lowercase()
        val ext = clean.substringAfterLast('.', "")
        return when (ext) {
            "jpg", "jpeg", "png", "gif", "webp", "svg", "bmp", "avif" -> GrabberCategory.IMAGES
            "mp4", "webm", "mkv", "mp3", "m4a", "wav", "ogg", "m3u8", "mpd" -> GrabberCategory.MEDIA
            "pdf", "doc", "docx", "txt", "md", "csv", "xls", "xlsx", "ppt", "pptx" -> GrabberCategory.DOCUMENTS
            "zip", "rar", "7z", "tar", "gz", "apk" -> GrabberCategory.ARCHIVES
            else -> GrabberCategory.PAGES
        }
    }

    fun extractLinks(baseUrl: String, html: String): List<String> {
        val base = baseUrl.toHttpUrlOrNull() ?: return emptyList()
        val results = linkedSetOf<String>()
        linkRegex.findAll(html).forEach { match ->
            val raw = match.groupValues[1].trim()
            if (raw.isEmpty() || raw.startsWith("javascript:", true) || raw.startsWith("data:", true)) return@forEach
            val resolved = base.resolve(raw) ?: return@forEach
            if (resolved.scheme == "http" || resolved.scheme == "https") {
                results += resolved.toString()
            }
        }
        return results.toList()
    }

    suspend fun crawl(startUrl: String, maxDepth: Int = 1, maxPages: Int = 25): List<GrabbedResource> =
        withContext(Dispatchers.IO) {
            val root = startUrl.toHttpUrlOrNull() ?: return@withContext emptyList()
            val rootHost = root.host
            val visitedPages = mutableSetOf<String>()
            val discovered = linkedMapOf<String, GrabbedResource>()
            val queue = ArrayDeque<Pair<String, Int>>()
            queue.add(startUrl to 0)

            while (queue.isNotEmpty() && visitedPages.size < maxPages) {
                val (pageUrl, depth) = queue.removeFirst()
                if (!visitedPages.add(pageUrl)) continue
                val html = runCatching {
                    client.newCall(Request.Builder().url(pageUrl).build()).execute().use { resp ->
                        val ctype = resp.header("Content-Type").orEmpty()
                        if (!ctype.contains("html", ignoreCase = true)) return@use ""
                        resp.body?.string().orEmpty()
                    }
                }.getOrDefault("")
                if (html.isEmpty()) continue

                extractLinks(pageUrl, html).forEach { link ->
                    val parsed = link.toHttpUrlOrNull() ?: return@forEach
                    val category = classifyUrl(link)
                    discovered.putIfAbsent(
                        link,
                        GrabbedResource(
                            url = link,
                            title = link.substringAfterLast('/').ifBlank { parsed.host },
                            category = category
                        )
                    )
                    if (depth + 1 < maxDepth && category == GrabberCategory.PAGES && parsed.host == rootHost) {
                        queue.add(link to depth + 1)
                    }
                }
            }
            discovered.values.toList()
        }
}
