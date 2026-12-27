package com.sekaiorbit.browser.backup

import android.content.Context
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.bookmarks.BookmarkManager
import com.sekaiorbit.browser.browser.home.HomeTile
import com.sekaiorbit.browser.browser.home.HomeTilesStore
import org.json.JSONArray
import org.json.JSONObject

object BackupRepository {
    fun exportEncrypted(context: Context, password: String): ByteArray {
        val root = JSONObject()
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val prefsObj = JSONObject()
        prefs.all.forEach { (k, v) ->
            when (v) {
                is Boolean, is Int, is Long, is Float, is String -> prefsObj.put(k, v)
            }
        }
        root.put("prefs", prefsObj)

        val bookmarks = BookmarkManager(context).listBookmarks(includeAll = true)
        val bmArr = JSONArray()
        bookmarks.forEach { b ->
            bmArr.put(JSONObject().apply {
                put("url", b.url)
                put("title", b.title)
            })
        }
        root.put("bookmarks", bmArr)

        val tiles = HomeTilesStore.listTiles(context)
        val tileArr = JSONArray()
        tiles.forEach { t ->
            tileArr.put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("url", t.url)
            })
        }
        root.put("homeTiles", tileArr)

        return BackupCrypto.encrypt(root.toString().toByteArray(Charsets.UTF_8), password)
    }

    fun restoreEncrypted(context: Context, payload: ByteArray, password: String): Int {
        val json = BackupCrypto.decrypt(payload, password).toString(Charsets.UTF_8)
        val root = JSONObject(json)
        var restoredCount = 0

        root.optJSONObject("prefs")?.let { prefsObj ->
            val editor = PreferenceManager.getDefaultSharedPreferences(context).edit()
            prefsObj.keys().forEach { k ->
                when (val v = prefsObj.get(k)) {
                    is Boolean -> editor.putBoolean(k, v)
                    is Int -> editor.putInt(k, v)
                    is Long -> editor.putLong(k, v)
                    is Double -> editor.putFloat(k, v.toFloat())
                    is String -> editor.putString(k, v)
                }
                restoredCount++
            }
            editor.apply()
        }

        root.optJSONArray("bookmarks")?.let { bmArr ->
            val bm = BookmarkManager(context)
            for (i in 0 until bmArr.length()) {
                val item = bmArr.optJSONObject(i) ?: continue
                val url = item.optString("url")
                if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                    bm.addOrUpdateBookmark(url, item.optString("title"))
                    restoredCount++
                }
            }
        }

        root.optJSONArray("homeTiles")?.let { tileArr ->
            val tiles = (0 until tileArr.length()).mapNotNull { i ->
                val obj = tileArr.optJSONObject(i) ?: return@mapNotNull null
                val url = obj.optString("url")
                if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                    HomeTile(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        url = url
                    )
                } else null
            }
            if (tiles.isNotEmpty()) {
                HomeTilesStore.saveTiles(context, tiles)
            }
        }

        return restoredCount
    }
}
