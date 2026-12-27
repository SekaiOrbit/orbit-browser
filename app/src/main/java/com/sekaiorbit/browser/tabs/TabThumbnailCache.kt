package com.sekaiorbit.browser.tabs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream

class TabThumbnailCache(context: Context) {
    private val cacheDir = File(context.cacheDir, "tab_thumbs").apply { mkdirs() }
    private val memoryCache = object : LruCache<String, Bitmap>(24) {}

    fun get(tabId: String): Bitmap? {
        memoryCache.get(tabId)?.let { return it }
        val file = File(cacheDir, "$tabId.jpg")
        if (!file.exists()) return null
        return BitmapFactory.decodeFile(file.absolutePath)?.also { bmp ->
            memoryCache.put(tabId, bmp)
        }
    }

    fun put(tabId: String, bitmap: Bitmap) {
        memoryCache.put(tabId, bitmap)
        val file = File(cacheDir, "$tabId.jpg")
        runCatching {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 78, out)
            }
        }
    }

    fun remove(tabId: String) {
        memoryCache.remove(tabId)
        File(cacheDir, "$tabId.jpg").delete()
    }

    fun clear() {
        memoryCache.evictAll()
        cacheDir.listFiles()?.forEach { it.delete() }
    }
}
