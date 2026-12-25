package com.sekaiorbit.browser.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

/**
 * A user-saved bookmark entry.
 */
data class BookmarkItem(
    val url: String,
    val title: String,
    val createdAt: Long
)

/**
 * A single visited-page history entry.
 */
data class HistoryItem(
    val url: String,
    val title: String,
    val visitedAt: Long
)

/**
 * Persistent privacy and browsing settings.
 */
data class BrowserSettings(
    val httpsOnly: Boolean = true,
    val trackerBlocking: Boolean = true
)

/**
 * Local persistence for bookmarks, browsing history, and privacy settings backed by
 * [SharedPreferences] and JSON serialization.
 */
class BrowserStorage(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _bookmarks = MutableStateFlow(loadBookmarks())
    val bookmarks: StateFlow<List<BookmarkItem>> = _bookmarks.asStateFlow()

    private val _history = MutableStateFlow(loadHistory())
    val history: StateFlow<List<HistoryItem>> = _history.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<BrowserSettings> = _settings.asStateFlow()

    /**
     * Adds [url] to bookmarks if absent, or removes it if already present.
     * Blank URLs are ignored.
     */
    fun toggleBookmark(url: String, title: String) {
        var updatedList: List<BookmarkItem>? = null
        _bookmarks.update { current ->
            val next = toggleBookmarkInList(current, url, title)
            if (next !== current) {
                updatedList = next
            }
            next
        }
        updatedList?.let(::saveBookmarks)
    }

    /**
     * Removes any bookmark matching [url].
     */
    fun removeBookmark(url: String) {
        val target = url.trim()
        if (target.isBlank()) return
        var updatedList: List<BookmarkItem>? = null
        _bookmarks.update { current ->
            val next = current.filterNot { it.url == target }
            if (next.size != current.size) {
                updatedList = next
            }
            next
        }
        updatedList?.let(::saveBookmarks)
    }

    /**
     * Records a visit to [url] in history, ignoring blank URLs and `about:blank`,
     * deduplicating consecutive visits to the same URL, and capping at [MAX_HISTORY_ITEMS].
     */
    fun recordHistory(url: String, title: String) {
        var updatedList: List<HistoryItem>? = null
        _history.update { current ->
            val next = addOrUpdateHistory(current, url, title)
            if (next !== current) {
                updatedList = next
            }
            next
        }
        updatedList?.let(::saveHistory)
    }

    /**
     * Clears all stored browsing history.
     */
    fun clearHistory() {
        _history.value = emptyList()
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    /**
     * Updates and persists privacy settings.
     */
    fun updateSettings(httpsOnly: Boolean, trackerBlocking: Boolean) {
        val updated = BrowserSettings(
            httpsOnly = httpsOnly,
            trackerBlocking = trackerBlocking
        )
        _settings.value = updated
        prefs.edit()
            .putBoolean(KEY_HTTPS_ONLY, updated.httpsOnly)
            .putBoolean(KEY_TRACKER_BLOCKING, updated.trackerBlocking)
            .apply()
    }

    private fun loadBookmarks(): List<BookmarkItem> {
        val raw = prefs.getString(KEY_BOOKMARKS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val url = obj.optString(FIELD_URL)
                    if (url.isNotBlank()) {
                        add(
                            BookmarkItem(
                                url = url,
                                title = obj.optString(FIELD_TITLE, url),
                                createdAt = obj.optLong(FIELD_CREATED_AT, 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveBookmarks(items: List<BookmarkItem>) {
        val array = JSONArray()
        for (item in items) {
            array.put(
                JSONObject().apply {
                    put(FIELD_URL, item.url)
                    put(FIELD_TITLE, item.title)
                    put(FIELD_CREATED_AT, item.createdAt)
                }
            )
        }
        prefs.edit().putString(KEY_BOOKMARKS, array.toString()).apply()
    }

    private fun loadHistory(): List<HistoryItem> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(minOf(array.length(), MAX_HISTORY_ITEMS)) {
                for (i in 0 until array.length()) {
                    if (size >= MAX_HISTORY_ITEMS) break
                    val obj = array.optJSONObject(i) ?: continue
                    val url = obj.optString(FIELD_URL)
                    if (url.isNotBlank()) {
                        add(
                            HistoryItem(
                                url = url,
                                title = obj.optString(FIELD_TITLE, url),
                                visitedAt = obj.optLong(FIELD_VISITED_AT, 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveHistory(items: List<HistoryItem>) {
        val array = JSONArray()
        for (item in items) {
            array.put(
                JSONObject().apply {
                    put(FIELD_URL, item.url)
                    put(FIELD_TITLE, item.title)
                    put(FIELD_VISITED_AT, item.visitedAt)
                }
            )
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    private fun loadSettings(): BrowserSettings {
        return BrowserSettings(
            httpsOnly = prefs.getBoolean(KEY_HTTPS_ONLY, true),
            trackerBlocking = prefs.getBoolean(KEY_TRACKER_BLOCKING, true)
        )
    }

    companion object {
        private const val PREFS_NAME = "orbit_browser_storage"
        private const val KEY_BOOKMARKS = "bookmarks"
        private const val KEY_HISTORY = "history"
        private const val KEY_HTTPS_ONLY = "https_only"
        private const val KEY_TRACKER_BLOCKING = "tracker_blocking"

        private const val FIELD_URL = "url"
        private const val FIELD_TITLE = "title"
        private const val FIELD_CREATED_AT = "createdAt"
        private const val FIELD_VISITED_AT = "visitedAt"

        const val MAX_HISTORY_ITEMS = 200

        /**
         * Pure helper that toggles [url] in [list], ignoring blank URLs.
         */
        fun toggleBookmarkInList(
            list: List<BookmarkItem>,
            url: String,
            title: String,
            timestamp: Long = System.currentTimeMillis()
        ): List<BookmarkItem> {
            val normalizedUrl = url.trim()
            if (normalizedUrl.isBlank()) return list

            val exists = list.any { it.url == normalizedUrl }
            return if (exists) {
                list.filterNot { it.url == normalizedUrl }
            } else {
                val entry = BookmarkItem(
                    url = normalizedUrl,
                    title = title.trim().ifBlank { normalizedUrl },
                    createdAt = timestamp
                )
                listOf(entry) + list
            }
        }

        /**
         * Pure helper that records or updates a history visit in [list], ignoring blank
         * URLs and `about:blank`, deduplicating consecutive visits to the same URL,
         * and capping the resulting list at [maxSize].
         */
        fun addOrUpdateHistory(
            list: List<HistoryItem>,
            url: String,
            title: String,
            timestamp: Long = System.currentTimeMillis(),
            maxSize: Int = MAX_HISTORY_ITEMS
        ): List<HistoryItem> {
            val normalizedUrl = url.trim()
            if (normalizedUrl.isBlank() || normalizedUrl.equals("about:blank", ignoreCase = true)) {
                return list
            }
            if (maxSize <= 0) return emptyList()

            val first = list.firstOrNull()
            val resolvedTitle = title.trim().ifBlank {
                if (first?.url == normalizedUrl) first.title.ifBlank { normalizedUrl } else normalizedUrl
            }
            val updatedEntry = HistoryItem(
                url = normalizedUrl,
                title = resolvedTitle,
                visitedAt = timestamp
            )

            val updatedList = if (first?.url == normalizedUrl) {
                listOf(updatedEntry) + list.drop(1)
            } else {
                listOf(updatedEntry) + list
            }
            return updatedList.take(maxSize)
        }
    }
}
