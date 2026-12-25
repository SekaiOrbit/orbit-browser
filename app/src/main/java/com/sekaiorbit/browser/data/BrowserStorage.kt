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
 * App color theme preference.
 */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * Supported default search engines and their query URL prefixes.
 */
enum class SearchEngine(val label: String, val searchUrlTemplate: String) {
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
    STARTPAGE("Startpage", "https://www.startpage.com/sp/search?query="),
    BRAVE("Brave", "https://search.brave.com/search?q="),
    GOOGLE("Google", "https://www.google.com/search?q="),
}

/**
 * Persistent privacy, engine, and UI customization settings.
 */
data class BrowserSettings(
    val httpsOnly: Boolean = true,
    val trackerBlocking: Boolean = true,
    val javaScriptEnabled: Boolean = true,
    val desktopMode: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoledDark: Boolean = false,
    val dynamicColor: Boolean = true,
    val toolbarAtBottom: Boolean = false,
    val compactToolbar: Boolean = false,
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val homePageUrl: String = DEFAULT_HOME_PAGE,
) {
    companion object {
        const val DEFAULT_HOME_PAGE = "https://en.m.wikipedia.org"
    }
}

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
     * Updates and persists settings using [transform].
     */
    fun updateSettings(transform: (BrowserSettings) -> BrowserSettings) {
        var updated: BrowserSettings? = null
        _settings.update { current ->
            transform(current).also { updated = it }
        }
        updated?.let(::saveSettings)
    }

    /**
     * Updates and persists privacy settings.
     */
    fun updateSettings(httpsOnly: Boolean, trackerBlocking: Boolean) {
        updateSettings { current ->
            current.copy(
                httpsOnly = httpsOnly,
                trackerBlocking = trackerBlocking
            )
        }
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
        val raw = prefs.getString(KEY_SETTINGS, null)
        if (raw != null) {
            return runCatching {
                val obj = JSONObject(raw)
                val themeMode = runCatching {
                    ThemeMode.valueOf(obj.optString(FIELD_THEME_MODE, ThemeMode.SYSTEM.name))
                }.getOrDefault(ThemeMode.SYSTEM)
                val searchEngine = runCatching {
                    SearchEngine.valueOf(
                        obj.optString(FIELD_SEARCH_ENGINE, SearchEngine.DUCKDUCKGO.name)
                    )
                }.getOrDefault(SearchEngine.DUCKDUCKGO)
                val homePageUrl = obj
                    .optString(FIELD_HOME_PAGE_URL, BrowserSettings.DEFAULT_HOME_PAGE)
                    .trim()
                    .ifBlank { BrowserSettings.DEFAULT_HOME_PAGE }

                BrowserSettings(
                    httpsOnly = obj.optBoolean(FIELD_HTTPS_ONLY, true),
                    trackerBlocking = obj.optBoolean(FIELD_TRACKER_BLOCKING, true),
                    javaScriptEnabled = obj.optBoolean(FIELD_JAVASCRIPT_ENABLED, true),
                    desktopMode = obj.optBoolean(FIELD_DESKTOP_MODE, false),
                    themeMode = themeMode,
                    amoledDark = obj.optBoolean(FIELD_AMOLED_DARK, false),
                    dynamicColor = obj.optBoolean(FIELD_DYNAMIC_COLOR, true),
                    toolbarAtBottom = obj.optBoolean(FIELD_TOOLBAR_AT_BOTTOM, false),
                    compactToolbar = obj.optBoolean(FIELD_COMPACT_TOOLBAR, false),
                    searchEngine = searchEngine,
                    homePageUrl = homePageUrl,
                )
            }.getOrDefault(BrowserSettings())
        }

        return BrowserSettings(
            httpsOnly = prefs.getBoolean(KEY_HTTPS_ONLY, true),
            trackerBlocking = prefs.getBoolean(KEY_TRACKER_BLOCKING, true)
        )
    }

    private fun saveSettings(settings: BrowserSettings) {
        val json = JSONObject().apply {
            put(FIELD_HTTPS_ONLY, settings.httpsOnly)
            put(FIELD_TRACKER_BLOCKING, settings.trackerBlocking)
            put(FIELD_JAVASCRIPT_ENABLED, settings.javaScriptEnabled)
            put(FIELD_DESKTOP_MODE, settings.desktopMode)
            put(FIELD_THEME_MODE, settings.themeMode.name)
            put(FIELD_AMOLED_DARK, settings.amoledDark)
            put(FIELD_DYNAMIC_COLOR, settings.dynamicColor)
            put(FIELD_TOOLBAR_AT_BOTTOM, settings.toolbarAtBottom)
            put(FIELD_COMPACT_TOOLBAR, settings.compactToolbar)
            put(FIELD_SEARCH_ENGINE, settings.searchEngine.name)
            put(FIELD_HOME_PAGE_URL, settings.homePageUrl)
        }
        prefs.edit().putString(KEY_SETTINGS, json.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "orbit_browser_storage"
        private const val KEY_BOOKMARKS = "bookmarks"
        private const val KEY_HISTORY = "history"
        private const val KEY_SETTINGS = "settings"
        private const val KEY_HTTPS_ONLY = "https_only"
        private const val KEY_TRACKER_BLOCKING = "tracker_blocking"

        private const val FIELD_URL = "url"
        private const val FIELD_TITLE = "title"
        private const val FIELD_CREATED_AT = "createdAt"
        private const val FIELD_VISITED_AT = "visitedAt"

        private const val FIELD_HTTPS_ONLY = "httpsOnly"
        private const val FIELD_TRACKER_BLOCKING = "trackerBlocking"
        private const val FIELD_JAVASCRIPT_ENABLED = "javaScriptEnabled"
        private const val FIELD_DESKTOP_MODE = "desktopMode"
        private const val FIELD_THEME_MODE = "themeMode"
        private const val FIELD_AMOLED_DARK = "amoled_dark"
        private const val FIELD_DYNAMIC_COLOR = "dynamicColor"
        private const val FIELD_TOOLBAR_AT_BOTTOM = "toolbarAtBottom"
        private const val FIELD_COMPACT_TOOLBAR = "compactToolbar"
        private const val FIELD_SEARCH_ENGINE = "searchEngine"
        private const val FIELD_HOME_PAGE_URL = "homePageUrl"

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
