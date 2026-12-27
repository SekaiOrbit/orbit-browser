package com.sekaiorbit.browser.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.sekaiorbit.browser.util.extractHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

object FaviconCache {
    private val memory = object : LruCache<String, Bitmap>(64) {}
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    suspend fun getOrFetch(context: Context, url: String): Bitmap? {
        val host = extractHost(url)
        if (host.isBlank()) return null
        memory.get(host)?.let { return it }

        return withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "favicons").apply { mkdirs() }
            val file = File(dir, "${host.hashCode()}.png")
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)?.let { bmp ->
                    memory.put(host, bmp)
                    return@withContext bmp
                }
            }
            val iconUrl = "https://$host/favicon.ico"
            runCatching {
                client.newCall(Request.Builder().url(iconUrl).build()).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val bytes = resp.body?.bytes() ?: return@use null
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@use null
                    memory.put(host, bmp)
                    FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 90, out) }
                    bmp
                }
            }.getOrNull()
        }
    }
}

@Composable
fun rememberOrbitFavicon(url: String): Bitmap? {
    val context = LocalContext.current
    var bitmap by remember(url) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(url) {
        bitmap = FaviconCache.getOrFetch(context, url)
    }
    return bitmap
}
