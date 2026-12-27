package com.sekaiorbit.browser.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Memory + disk cache for website favicons/logos.
 */
object FaviconCache {
    private val memoryCache = LruCache<String, Bitmap>(128)

    fun extractHost(url: String): String? {
        val trimmed = url.trim()
        if (trimmed.isBlank() || trimmed.equals("about:blank", ignoreCase = true)) return null
        val host = runCatching { Uri.parse(trimmed).host }.getOrNull()
        return host?.lowercase()?.takeIf { it.isNotBlank() }
    }

    suspend fun getOrFetchFavicon(context: Context, url: String): Bitmap? {
        val host = extractHost(url) ?: return null
        memoryCache.get(host)?.let { return it }

        return withContext(Dispatchers.IO) {
            memoryCache.get(host)?.let { return@withContext it }

            val cacheDir = File(context.applicationContext.filesDir, "favicons").apply { mkdirs() }
            val safeFile = File(cacheDir, "${host.replace(Regex("[^a-z0-9._-]"), "_")}.png")
            if (safeFile.exists()) {
                val decoded = runCatching { BitmapFactory.decodeFile(safeFile.absolutePath) }.getOrNull()
                if (decoded != null) {
                    memoryCache.put(host, decoded)
                    return@withContext decoded
                }
            }

            val candidates = listOf(
                "https://www.google.com/s2/favicons?domain=${Uri.encode(host)}&sz=128",
                "https://$host/favicon.ico",
            )
            for (endpoint in candidates) {
                val bmp = downloadBitmap(endpoint)
                if (bmp != null) {
                    memoryCache.put(host, bmp)
                    runCatching {
                        safeFile.outputStream().use { out ->
                            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }
                    }
                    return@withContext bmp
                }
            }
            null
        }
    }

    private fun downloadBitmap(endpoint: String): Bitmap? {
        return runCatching {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
                instanceFollowRedirects = true
            }
            try {
                if (conn.responseCode in 200..299) {
                    conn.inputStream.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                } else {
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}
