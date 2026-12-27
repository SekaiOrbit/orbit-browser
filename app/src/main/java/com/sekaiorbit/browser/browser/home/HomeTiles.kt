package com.sekaiorbit.browser.browser.home

import android.content.Context
import androidx.preference.PreferenceManager
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class HomeTile(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String
)

object HomeTilesStore {
    private const val PREF_HOME_TILES = "home_tiles_json"

    private val defaultTiles = listOf(
        HomeTile("duck", "DuckDuckGo", "https://duckduckgo.com"),
        HomeTile("wiki", "Wikipedia", "https://www.wikipedia.org"),
        HomeTile("yt", "YouTube", "https://m.youtube.com"),
        HomeTile("gh", "GitHub", "https://github.com")
    )

    fun listTiles(context: Context): List<HomeTile> {
        val raw = PreferenceManager.getDefaultSharedPreferences(context)
            .getString(PREF_HOME_TILES, null) ?: return defaultTiles
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val title = obj.optString("title").trim()
                val url = obj.optString("url").trim()
                if (url.isEmpty()) null else HomeTile(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    title = title.ifBlank { url },
                    url = url
                )
            }
        }.getOrDefault(defaultTiles)
    }

    fun saveTiles(context: Context, tiles: List<HomeTile>) {
        val arr = JSONArray()
        tiles.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("url", t.url)
                }
            )
        }
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit()
            .putString(PREF_HOME_TILES, arr.toString())
            .apply()
    }
}
