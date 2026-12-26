package com.sekaiorbit.browser.data

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.UUID

/**
 * A user-saved bookmark entry.
 */
data class BookmarkItem(
    val url: String,
    val title: String,
    val createdAt: Long,
    val folderId: String? = null,
)

/**
 * A user-created folder for organizing bookmarks.
 */
data class BookmarkFolder(
    val id: String,
    val name: String,
    val createdAtMs: Long = System.currentTimeMillis(),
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
 * Curated color palettes for Orbit Browser when Dynamic Color is off or overridden.
 */
enum class ColorPalette(val label: String) {
    DEFAULT("Orbit Blue"),
    OCEAN("Ocean Teal"),
    FOREST("Forest Green"),
    SUNSET("Sunset Amber"),
    ROSE("Roseberry"),
}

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
 * A user-defined custom search engine template (e.g. `https://example.com/search?q=%s`).
 */
data class CustomSearchEngine(
    val id: String,
    val name: String,
    val queryUrlTemplate: String,
)

/**
 * Per-site cookie storage policy.
 */
enum class SiteCookiePolicy(val label: String) {
    DEFAULT("Default"),
    ALLOW("Allow"),
    BLOCK("Block"),
    SESSION_ONLY("Session only"),
}

/**
 * Default policy for a website permission, matching Brave-style site settings.
 */
enum class SitePermissionMode(val label: String) {
    BLOCKED("Not allowed"),
    ASK("Ask first"),
    ALLOWED("Allowed"),
}

/**
 * DNS-over-HTTPS (DoH) resolver presets.
 */
enum class DohProvider(val label: String, val url: String) {
    OFF("Off", ""),
    CLOUDFLARE("Cloudflare", "https://cloudflare-dns.com/dns-query"),
    GOOGLE("Google", "https://dns.google/dns-query"),
    QUAD9("Quad9", "https://dns.quad9.net/dns-query"),
    CUSTOM("Custom", ""),
}

data class HomeShortcut(
    val id: String,
    val title: String,
    val url: String
)

/**
 * Persistent privacy, engine, and UI customization settings.
 */
data class BrowserSettings(
    val httpsOnly: Boolean = true,
    val trackerBlocking: Boolean = false,
    val javaScriptEnabled: Boolean = true,
    val desktopMode: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorPalette: ColorPalette = ColorPalette.DEFAULT,
    val accentColorIndex: Int = 0,
    val surfaceIntensity: Int = 2,
    val useCustomTheme: Boolean = false,
    val customLightPrimaryHex: Long = 0xFF315DA8L,
    val customLightSurfaceHex: Long = 0xFFF8F9FFL,
    val customDarkPrimaryHex: Long = 0xFFADC6FFL,
    val customDarkSurfaceHex: Long = 0xFF11131AL,
    val selectedAppIconId: String = "default",
    val amoledDark: Boolean = false,
    val dynamicColor: Boolean = true,
    val toolbarAtBottom: Boolean = false,
    val compactToolbar: Boolean = false,
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val customSearchEngines: List<CustomSearchEngine> = emptyList(),
    val selectedCustomSearchId: String? = null,
    val showTabStrip: Boolean = false,
    val homePageUrl: String = DEFAULT_HOME_PAGE,
    val homepageImagePath: String? = null,
    val homepageDimming: Float = 0.35f,
    val homepageBlurDp: Float = 0f,
    val homepageFullBrightness: Boolean = false,
    val showHomeShortcuts: Boolean = true,
    val showHomeQuickActions: Boolean = true,
    val showHomeGreeting: Boolean = true,
    val stripTrackingParams: Boolean = true,
    val blockScreenshots: Boolean = false,
    val clearDataOnExit: Boolean = false,
    val automaticFontSize: Boolean = true,
    val fontSizePercent: Int = 100,
    val forceZoom: Boolean = false,
    val quickDownload: Boolean = false,
    val downloadWifiOnly: Boolean = false,
    val keepScreenOnDownloads: Boolean = false,
    val categorizeDownloads: Boolean = false,
    val dataSaver: Boolean = false,
    val disableImages: Boolean = false,
    val disableAutoplay: Boolean = false,
    val videoPlayerEnabled: Boolean = true,
    val backgroundPlayback: Boolean = true,
    val autoPip: Boolean = true,
    val videoDoubleTapSeek: Boolean = true,
    val videoHoldSpeed2x: Boolean = true,
    val offerToTranslate: Boolean = true,
    val translationTargetLang: String = "en",
    val proxyEnabled: Boolean = false,
    val proxyHost: String = "",
    val proxyPort: Int = 8080,
    val proxyType: String = "HTTP",
    val developerModeExtensions: Boolean = false,
    val autoUpdateExtensions: Boolean = true,
    val wifiOnlyExtensionUpdates: Boolean = true,
    // Site permissions (Brave defaults: Location/Camera/Mic/Motion/NFC/VR/AR = Not allowed; others = Ask first)
    val permLocation: SitePermissionMode = SitePermissionMode.BLOCKED,
    val permCamera: SitePermissionMode = SitePermissionMode.BLOCKED,
    val permMicrophone: SitePermissionMode = SitePermissionMode.BLOCKED,
    val permNotifications: SitePermissionMode = SitePermissionMode.ASK,
    val permMotionSensors: SitePermissionMode = SitePermissionMode.BLOCKED,
    val permNfc: SitePermissionMode = SitePermissionMode.BLOCKED,
    val permUsb: SitePermissionMode = SitePermissionMode.ASK,
    val permSerialPort: SitePermissionMode = SitePermissionMode.ASK,
    val permHidDevices: SitePermissionMode = SitePermissionMode.ASK,
    val permFileEditing: SitePermissionMode = SitePermissionMode.ASK,
    val permClipboard: SitePermissionMode = SitePermissionMode.ASK,
    val permVirtualReality: SitePermissionMode = SitePermissionMode.BLOCKED,
    val permAugmentedReality: SitePermissionMode = SitePermissionMode.BLOCKED,
    val permLocalNetwork: SitePermissionMode = SitePermissionMode.ASK,
    val permAppsOnDevice: SitePermissionMode = SitePermissionMode.ASK,
    // Site content (Brave defaults)
    val blockThirdPartyCookies: Boolean = true,
    val allowPopupsAndRedirects: Boolean = false,
    val allowSound: Boolean = true,
    val allowProtectedContent: Boolean = true,
    val allowOnDeviceSiteData: Boolean = true,
    val jsOptimizationEnabled: Boolean = true,
    val autoRemoveUnusedPermissions: Boolean = true,
    // Security & Privacy (DoH, GPC, Fingerprinting, WebRTC, App Lock, Incognito Keyboard, Clipboard)
    val dohProvider: DohProvider = DohProvider.OFF,
    val dohCustomUrl: String = "",
    val globalPrivacyControl: Boolean = true,
    val fingerprintingProtection: Boolean = true,
    val webrtcLeakProtection: Boolean = true,
    val appLockEnabled: Boolean = false,
    val incognitoKeyboard: Boolean = true,
    val autoClearClipboard: Boolean = false,
) {
    companion object {
        const val DEFAULT_HOME_PAGE = "about:blank"
    }
}

/**
 * Local Orbit Profile metadata and usage level (100 active minutes = 1 level).
 */
data class OrbitProfile(
    val name: String = "Orbit User",
    val avatarPath: String? = null,
    val activeMinutes: Long = 0L,
    val lastActiveMs: Long = System.currentTimeMillis(),
    val backupCount: Int = 0,
) {
    val level: Int get() = (activeMinutes / 100L).toInt() + 1
    val minutesToNextLevel: Long get() = 100L - (activeMinutes % 100L)
}

/**
 * Configuration for manual and scheduled local backups.
 */
data class BackupSettings(
    val autoBackupEnabled: Boolean = false,
    val backupFolderUri: String? = null,
    val backupFolderLabel: String = "Download/Orbit Browser Backup",
    val overwritePrevious: Boolean = false,
    val frequencyDays: Int = 10,
    val lastAutoBackupMs: Long = 0L,
) {
    companion object {
        val FREQUENCY_STOPS = listOf(0, 1, 3, 5, 10, 15, 20, 30)
    }
}

/**
 * Local persistence for bookmarks, browsing history, and privacy settings backed by
 * [SharedPreferences] and JSON serialization.
 */
class BrowserStorage(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = appContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _bookmarks = MutableStateFlow(loadBookmarks())
    val bookmarks: StateFlow<List<BookmarkItem>> = _bookmarks.asStateFlow()

    private val _bookmarkFolders = MutableStateFlow(loadBookmarkFolders())
    val bookmarkFolders: StateFlow<List<BookmarkFolder>> = _bookmarkFolders.asStateFlow()

    private val _history = MutableStateFlow(loadHistory())
    val history: StateFlow<List<HistoryItem>> = _history.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<BrowserSettings> = _settings.asStateFlow()

    private val _shortcuts = MutableStateFlow(loadShortcuts())
    val shortcuts: StateFlow<List<HomeShortcut>> = _shortcuts.asStateFlow()

    private val _profile = MutableStateFlow(loadProfile())
    val profile: StateFlow<OrbitProfile> = _profile.asStateFlow()

    private val _backupSettings = MutableStateFlow(loadBackupSettings())
    val backupSettings: StateFlow<BackupSettings> = _backupSettings.asStateFlow()

    private val _siteCookiePolicies = MutableStateFlow(loadSiteCookiePolicies())
    val siteCookiePolicies: StateFlow<Map<String, SiteCookiePolicy>> = _siteCookiePolicies.asStateFlow()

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
     * Creates and persists a new [BookmarkFolder].
     */
    fun addBookmarkFolder(name: String): BookmarkFolder {
        val cleanName = name.trim().ifBlank { "New Folder" }
        val folder = BookmarkFolder(
            id = UUID.randomUUID().toString(),
            name = cleanName,
        )
        var updatedList: List<BookmarkFolder>? = null
        _bookmarkFolders.update { current ->
            (current + folder).also { updatedList = it }
        }
        updatedList?.let(::saveBookmarkFolders)
        return folder
    }

    /**
     * Deletes the folder matching [folderId] and moves its child bookmarks back to root (`folderId = null`).
     */
    fun deleteBookmarkFolder(folderId: String) {
        val target = folderId.trim()
        if (target.isBlank()) return
        var foldersChanged = false
        var updatedFolders: List<BookmarkFolder>? = null
        _bookmarkFolders.update { current ->
            val next = current.filterNot { it.id == target }
            if (next.size != current.size) {
                foldersChanged = true
                updatedFolders = next
            }
            next
        }
        if (foldersChanged) {
            updatedFolders?.let(::saveBookmarkFolders)
        }

        var bookmarksChanged = false
        var updatedBookmarks: List<BookmarkItem>? = null
        _bookmarks.update { current ->
            val next = clearBookmarkFolderInList(current, target)
            if (next !== current) {
                bookmarksChanged = true
                updatedBookmarks = next
            }
            next
        }
        if (bookmarksChanged) {
            updatedBookmarks?.let(::saveBookmarks)
        }
    }

    /**
     * Moves any bookmark matching [url] into [folderId] (or root when `null`).
     */
    fun moveBookmarkToFolder(url: String, folderId: String?) {
        var updatedList: List<BookmarkItem>? = null
        _bookmarks.update { current ->
            val next = moveBookmarkToFolderInList(current, url, folderId)
            if (next !== current) {
                updatedList = next
            }
            next
        }
        updatedList?.let(::saveBookmarks)
    }

    /**
     * Exports all bookmarks and folders in standard Netscape Bookmark HTML format.
     */
    fun exportBookmarksHtml(): String {
        return exportBookmarksToHtml(_bookmarks.value, _bookmarkFolders.value)
    }

    /**
     * Imports safe `http`/`https` bookmarks from Netscape Bookmark HTML and returns the imported count.
     */
    fun importBookmarksHtml(html: String): Int {
        var importedCount = 0
        var updatedList: List<BookmarkItem>? = null
        _bookmarks.update { current ->
            val (merged, count) = mergeImportedBookmarks(current, html)
            importedCount = count
            if (count > 0) {
                updatedList = merged
            }
            merged
        }
        updatedList?.let(::saveBookmarks)
        return importedCount
    }

    /**
     * Sets the per-site cookie policy for [host] (normalized). Setting [SiteCookiePolicy.DEFAULT]
     * removes any explicit override for that host.
     */
    fun setSiteCookiePolicy(host: String, policy: SiteCookiePolicy) {
        var updatedMap: Map<String, SiteCookiePolicy>? = null
        _siteCookiePolicies.update { current ->
            val next = updateSiteCookiePoliciesMap(current, host, policy)
            if (next !== current) {
                updatedMap = next
            }
            next
        }
        updatedMap?.let(::saveSiteCookiePolicies)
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
     * Updates and persists the local [OrbitProfile].
     */
    fun updateProfile(transform: (OrbitProfile) -> OrbitProfile) {
        var updated: OrbitProfile? = null
        _profile.update { current ->
            transform(current).also { updated = it }
        }
        updated?.let(::saveProfile)
    }

    /**
     * Saves a custom profile avatar image from [sourceUri] into app-private storage.
     */
    fun saveProfileAvatar(sourceUri: Uri): Boolean {
        return runCatching {
            val destFile = File(appContext.filesDir, AVATAR_FILE_NAME)
            appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return false
            updateProfile { it.copy(avatarPath = destFile.absolutePath) }
            true
        }.getOrDefault(false)
    }

    /**
     * Clears any custom profile avatar so the default Orbit logo is shown.
     */
    fun clearProfileAvatar() {
        runCatching { File(appContext.filesDir, AVATAR_FILE_NAME).delete() }
        updateProfile { it.copy(avatarPath = null) }
    }

    /**
     * Updates and persists [BackupSettings].
     */
    fun updateBackupSettings(transform: (BackupSettings) -> BackupSettings) {
        var updated: BackupSettings? = null
        _backupSettings.update { current ->
            transform(current).also { updated = it }
        }
        updated?.let(::saveBackupSettings)
    }

    /**
     * Exports all local preferences (settings, profile, bookmarks, shortcuts, history)
     * as a JSON object for portable backup.
     */
    fun exportRawPrefsJson(): JSONObject {
        val obj = JSONObject()
        prefs.getString(KEY_SETTINGS, null)?.let { obj.put(KEY_SETTINGS, it) }
        prefs.getString(KEY_BOOKMARKS, null)?.let { obj.put(KEY_BOOKMARKS, it) }
        prefs.getString(KEY_BOOKMARK_FOLDERS, null)?.let { obj.put(KEY_BOOKMARK_FOLDERS, it) }
        prefs.getString(KEY_HISTORY, null)?.let { obj.put(KEY_HISTORY, it) }
        prefs.getString(KEY_SHORTCUTS, null)?.let { obj.put(KEY_SHORTCUTS, it) }
        prefs.getString(KEY_PROFILE, null)?.let { obj.put(KEY_PROFILE, it) }
        prefs.getString(KEY_BACKUP_SETTINGS, null)?.let { obj.put(KEY_BACKUP_SETTINGS, it) }
        prefs.getString(KEY_SITE_COOKIE_POLICIES, null)?.let { obj.put(KEY_SITE_COOKIE_POLICIES, it) }
        return obj
    }

    /**
     * Restores local preferences from an exported JSON object and reloads StateFlows.
     */
    fun restoreRawPrefsJson(obj: JSONObject) {
        val editor = prefs.edit()
        listOf(
            KEY_SETTINGS,
            KEY_BOOKMARKS,
            KEY_BOOKMARK_FOLDERS,
            KEY_HISTORY,
            KEY_SHORTCUTS,
            KEY_PROFILE,
            KEY_BACKUP_SETTINGS,
            KEY_SITE_COOKIE_POLICIES,
        ).forEach { key ->
            if (obj.has(key)) {
                editor.putString(key, obj.optString(key))
            }
        }
        editor.apply()
        _settings.value = loadSettings()
        _bookmarks.value = loadBookmarks()
        _bookmarkFolders.value = loadBookmarkFolders()
        _history.value = loadHistory()
        _shortcuts.value = loadShortcuts()
        _profile.value = loadProfile()
        _backupSettings.value = loadBackupSettings()
        _siteCookiePolicies.value = loadSiteCookiePolicies()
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

    /**
     * Adds a custom speed-dial shortcut to the Home page.
     */
    fun addShortcut(title: String, url: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return
        val cleanTitle = title.trim().ifBlank { cleanUrl }
        val entry = HomeShortcut(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            url = cleanUrl
        )
        var updatedList: List<HomeShortcut>? = null
        _shortcuts.update { current ->
            (current + entry).also { updatedList = it }
        }
        updatedList?.let(::saveShortcuts)
    }

    /**
     * Removes a speed-dial shortcut by [id].
     */
    fun removeShortcut(id: String) {
        var updatedList: List<HomeShortcut>? = null
        _shortcuts.update { current ->
            current.filterNot { it.id == id }.also { updatedList = it }
        }
        updatedList?.let(::saveShortcuts)
    }

    /**
     * Copies a user-selected gallery image into internal app storage for the Home page wallpaper.
     */
    fun saveHomepageWallpaper(uri: Uri): Boolean {
        return runCatching {
            val outFile = File(appContext.filesDir, WALLPAPER_FILE_NAME)
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return false
            updateSettings { it.copy(homepageImagePath = outFile.absolutePath) }
            true
        }.getOrDefault(false)
    }

    /**
     * Removes any custom Home page wallpaper image.
     */
    fun clearHomepageWallpaper() {
        runCatching {
            File(appContext.filesDir, WALLPAPER_FILE_NAME).delete()
        }
        updateSettings { it.copy(homepageImagePath = null) }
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
                                createdAt = obj.optLong(FIELD_CREATED_AT, 0L),
                                folderId = obj.optString(FIELD_FOLDER_ID, "").ifBlank { null },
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
                    put(FIELD_FOLDER_ID, item.folderId ?: "")
                }
            )
        }
        prefs.edit().putString(KEY_BOOKMARKS, array.toString()).apply()
    }

    private fun loadBookmarkFolders(): List<BookmarkFolder> {
        val raw = prefs.getString(KEY_BOOKMARK_FOLDERS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString(FIELD_ID, "").trim()
                    val name = obj.optString(FIELD_NAME, "").trim()
                    if (id.isNotBlank() && name.isNotBlank()) {
                        add(
                            BookmarkFolder(
                                id = id,
                                name = name,
                                createdAtMs = obj.optLong(FIELD_CREATED_AT_MS, 0L),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveBookmarkFolders(folders: List<BookmarkFolder>) {
        val array = JSONArray()
        for (folder in folders) {
            array.put(
                JSONObject().apply {
                    put(FIELD_ID, folder.id)
                    put(FIELD_NAME, folder.name)
                    put(FIELD_CREATED_AT_MS, folder.createdAtMs)
                }
            )
        }
        prefs.edit().putString(KEY_BOOKMARK_FOLDERS, array.toString()).apply()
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
                val colorPalette = runCatching {
                    ColorPalette.valueOf(
                        obj.optString(FIELD_COLOR_PALETTE, ColorPalette.DEFAULT.name)
                    )
                }.getOrDefault(ColorPalette.DEFAULT)
                val searchEngine = runCatching {
                    SearchEngine.valueOf(
                        obj.optString(FIELD_SEARCH_ENGINE, SearchEngine.DUCKDUCKGO.name)
                    )
                }.getOrDefault(SearchEngine.DUCKDUCKGO)
                val dohProvider = runCatching {
                    DohProvider.valueOf(
                        obj.optString(FIELD_DOH_PROVIDER, DohProvider.OFF.name)
                    )
                }.getOrDefault(DohProvider.OFF)
                val rawHomePage = obj
                    .optString(FIELD_HOME_PAGE_URL, BrowserSettings.DEFAULT_HOME_PAGE)
                    .trim()
                val homePageUrl = when {
                    rawHomePage.isBlank() -> BrowserSettings.DEFAULT_HOME_PAGE
                    rawHomePage == LEGACY_DEFAULT_HOME_PAGE -> BrowserSettings.DEFAULT_HOME_PAGE
                    else -> rawHomePage
                }
                val wallpaperPath = obj.optString(FIELD_HOMEPAGE_IMAGE_PATH, "")
                    .takeIf { it.isNotBlank() && File(it).exists() }
                val customSearchEngines = parseCustomSearchEngines(
                    obj.optJSONArray(FIELD_CUSTOM_SEARCH_ENGINES)
                )
                val selectedCustomSearchId = obj.optString(FIELD_SELECTED_CUSTOM_SEARCH_ID, "")
                    .ifBlank { null }

                BrowserSettings(
                    httpsOnly = obj.optBoolean(FIELD_HTTPS_ONLY, true),
                    trackerBlocking = obj.optBoolean(FIELD_TRACKER_BLOCKING, false),
                    javaScriptEnabled = obj.optBoolean(FIELD_JAVASCRIPT_ENABLED, true),
                    desktopMode = obj.optBoolean(FIELD_DESKTOP_MODE, false),
                    themeMode = themeMode,
                    colorPalette = colorPalette,
                    accentColorIndex = obj.optInt(FIELD_ACCENT_COLOR_INDEX, 0).coerceIn(0, 49),
                    surfaceIntensity = obj.optInt(FIELD_SURFACE_INTENSITY, 2).coerceIn(0, 4),
                    useCustomTheme = obj.optBoolean(FIELD_USE_CUSTOM_THEME, false),
                    customLightPrimaryHex = obj.optLong(FIELD_CUSTOM_LIGHT_PRIMARY_HEX, 0xFF315DA8L),
                    customLightSurfaceHex = obj.optLong(FIELD_CUSTOM_LIGHT_SURFACE_HEX, 0xFFF8F9FFL),
                    customDarkPrimaryHex = obj.optLong(FIELD_CUSTOM_DARK_PRIMARY_HEX, 0xFFADC6FFL),
                    customDarkSurfaceHex = obj.optLong(FIELD_CUSTOM_DARK_SURFACE_HEX, 0xFF11131AL),
                    selectedAppIconId = obj.optString(FIELD_SELECTED_APP_ICON_ID, "default").ifBlank { "default" },
                    amoledDark = obj.optBoolean(FIELD_AMOLED_DARK, false),
                    dynamicColor = obj.optBoolean(FIELD_DYNAMIC_COLOR, true),
                    toolbarAtBottom = obj.optBoolean(FIELD_TOOLBAR_AT_BOTTOM, false),
                    compactToolbar = obj.optBoolean(FIELD_COMPACT_TOOLBAR, false),
                    searchEngine = searchEngine,
                    customSearchEngines = customSearchEngines,
                    selectedCustomSearchId = selectedCustomSearchId,
                    showTabStrip = obj.optBoolean(FIELD_SHOW_TAB_STRIP, false),
                    homePageUrl = homePageUrl,
                    homepageImagePath = wallpaperPath,
                    homepageDimming = obj.optDouble(FIELD_HOMEPAGE_DIMMING, 0.35).toFloat().coerceIn(0f, 0.85f),
                    homepageBlurDp = obj.optDouble(FIELD_HOMEPAGE_BLUR_DP, 0.0).toFloat().coerceIn(0f, 24f),
                    homepageFullBrightness = obj.optBoolean(FIELD_HOMEPAGE_FULL_BRIGHTNESS, false),
                    showHomeShortcuts = obj.optBoolean(FIELD_SHOW_HOME_SHORTCUTS, true),
                    showHomeQuickActions = obj.optBoolean(FIELD_SHOW_HOME_QUICK_ACTIONS, true),
                    showHomeGreeting = obj.optBoolean(FIELD_SHOW_HOME_GREETING, true),
                    stripTrackingParams = obj.optBoolean(FIELD_STRIP_TRACKING_PARAMS, true),
                    blockScreenshots = obj.optBoolean(FIELD_BLOCK_SCREENSHOTS, false),
                    clearDataOnExit = obj.optBoolean(FIELD_CLEAR_DATA_ON_EXIT, false),
                    automaticFontSize = obj.optBoolean(FIELD_AUTOMATIC_FONT_SIZE, true),
                    fontSizePercent = obj.optInt(FIELD_FONT_SIZE_PERCENT, 100).coerceIn(50, 200),
                    forceZoom = obj.optBoolean(FIELD_FORCE_ZOOM, false),
                    quickDownload = obj.optBoolean(FIELD_QUICK_DOWNLOAD, false),
                    downloadWifiOnly = obj.optBoolean(FIELD_DOWNLOAD_WIFI_ONLY, false),
                    keepScreenOnDownloads = obj.optBoolean(FIELD_KEEP_SCREEN_ON_DOWNLOADS, false),
                    categorizeDownloads = obj.optBoolean(FIELD_CATEGORIZE_DOWNLOADS, false),
                    dataSaver = obj.optBoolean(FIELD_DATA_SAVER, false),
                    disableImages = obj.optBoolean(FIELD_DISABLE_IMAGES, false),
                    disableAutoplay = obj.optBoolean(FIELD_DISABLE_AUTOPLAY, false),
                    videoPlayerEnabled = obj.optBoolean(FIELD_VIDEO_PLAYER_ENABLED, true),
                    backgroundPlayback = obj.optBoolean(FIELD_BACKGROUND_PLAYBACK, true),
                    autoPip = obj.optBoolean(FIELD_AUTO_PIP, true),
                    videoDoubleTapSeek = obj.optBoolean(FIELD_VIDEO_DOUBLE_TAP_SEEK, true),
                    videoHoldSpeed2x = obj.optBoolean(FIELD_VIDEO_HOLD_SPEED_2X, true),
                    offerToTranslate = obj.optBoolean(FIELD_OFFER_TO_TRANSLATE, true),
                    translationTargetLang = obj.optString(FIELD_TRANSLATION_TARGET_LANG, "en"),
                    proxyEnabled = obj.optBoolean(FIELD_PROXY_ENABLED, false),
                    proxyHost = obj.optString(FIELD_PROXY_HOST, ""),
                    proxyPort = obj.optInt(FIELD_PROXY_PORT, 8080).coerceIn(1, 65535),
                    proxyType = obj.optString(FIELD_PROXY_TYPE, "HTTP"),
                    developerModeExtensions = obj.optBoolean(FIELD_DEVELOPER_MODE_EXTENSIONS, false),
                    autoUpdateExtensions = obj.optBoolean(FIELD_AUTO_UPDATE_EXTENSIONS, true),
                    wifiOnlyExtensionUpdates = obj.optBoolean(FIELD_WIFI_ONLY_EXTENSION_UPDATES, true),
                    permLocation = parsePermissionMode(obj, FIELD_PERM_LOCATION, SitePermissionMode.BLOCKED),
                    permCamera = parsePermissionMode(obj, FIELD_PERM_CAMERA, SitePermissionMode.BLOCKED),
                    permMicrophone = parsePermissionMode(obj, FIELD_PERM_MICROPHONE, SitePermissionMode.BLOCKED),
                    permNotifications = parsePermissionMode(obj, FIELD_PERM_NOTIFICATIONS, SitePermissionMode.ASK),
                    permMotionSensors = parsePermissionMode(obj, FIELD_PERM_MOTION_SENSORS, SitePermissionMode.BLOCKED),
                    permNfc = parsePermissionMode(obj, FIELD_PERM_NFC, SitePermissionMode.BLOCKED),
                    permUsb = parsePermissionMode(obj, FIELD_PERM_USB, SitePermissionMode.ASK),
                    permSerialPort = parsePermissionMode(obj, FIELD_PERM_SERIAL_PORT, SitePermissionMode.ASK),
                    permHidDevices = parsePermissionMode(obj, FIELD_PERM_HID, SitePermissionMode.ASK),
                    permFileEditing = parsePermissionMode(obj, FIELD_PERM_FILE_EDITING, SitePermissionMode.ASK),
                    permClipboard = parsePermissionMode(obj, FIELD_PERM_CLIPBOARD, SitePermissionMode.ASK),
                    permVirtualReality = parsePermissionMode(obj, FIELD_PERM_VR, SitePermissionMode.BLOCKED),
                    permAugmentedReality = parsePermissionMode(obj, FIELD_PERM_AR, SitePermissionMode.BLOCKED),
                    permLocalNetwork = parsePermissionMode(obj, FIELD_PERM_LOCAL_NETWORK, SitePermissionMode.ASK),
                    permAppsOnDevice = parsePermissionMode(obj, FIELD_PERM_APPS_ON_DEVICE, SitePermissionMode.ASK),
                    blockThirdPartyCookies = obj.optBoolean(FIELD_BLOCK_THIRD_PARTY_COOKIES, true),
                    allowPopupsAndRedirects = obj.optBoolean(FIELD_ALLOW_POPUPS, false),
                    allowSound = obj.optBoolean(FIELD_ALLOW_SOUND, true),
                    allowProtectedContent = obj.optBoolean(FIELD_ALLOW_PROTECTED_CONTENT, true),
                    allowOnDeviceSiteData = obj.optBoolean(FIELD_ALLOW_SITE_DATA, true),
                    jsOptimizationEnabled = obj.optBoolean(FIELD_JS_OPTIMIZATION, true),
                    autoRemoveUnusedPermissions = obj.optBoolean(FIELD_AUTO_REMOVE_PERMS, true),
                    dohProvider = dohProvider,
                    dohCustomUrl = obj.optString(FIELD_DOH_CUSTOM_URL, ""),
                    globalPrivacyControl = obj.optBoolean(FIELD_GLOBAL_PRIVACY_CONTROL, true),
                    fingerprintingProtection = obj.optBoolean(FIELD_FINGERPRINTING_PROTECTION, true),
                    webrtcLeakProtection = obj.optBoolean(FIELD_WEBRTC_LEAK_PROTECTION, true),
                    appLockEnabled = obj.optBoolean(FIELD_APP_LOCK_ENABLED, false),
                    incognitoKeyboard = obj.optBoolean(FIELD_INCOGNITO_KEYBOARD, true),
                    autoClearClipboard = obj.optBoolean(FIELD_AUTO_CLEAR_CLIPBOARD, false),
                )
            }.getOrDefault(BrowserSettings())
        }

        return BrowserSettings(
            httpsOnly = prefs.getBoolean(KEY_HTTPS_ONLY, true),
            trackerBlocking = prefs.getBoolean(KEY_TRACKER_BLOCKING, false)
        )
    }

    private fun saveSettings(settings: BrowserSettings) {
        val json = JSONObject().apply {
            put(FIELD_HTTPS_ONLY, settings.httpsOnly)
            put(FIELD_TRACKER_BLOCKING, settings.trackerBlocking)
            put(FIELD_JAVASCRIPT_ENABLED, settings.javaScriptEnabled)
            put(FIELD_DESKTOP_MODE, settings.desktopMode)
            put(FIELD_THEME_MODE, settings.themeMode.name)
            put(FIELD_COLOR_PALETTE, settings.colorPalette.name)
            put(FIELD_ACCENT_COLOR_INDEX, settings.accentColorIndex)
            put(FIELD_SURFACE_INTENSITY, settings.surfaceIntensity)
            put(FIELD_USE_CUSTOM_THEME, settings.useCustomTheme)
            put(FIELD_CUSTOM_LIGHT_PRIMARY_HEX, settings.customLightPrimaryHex)
            put(FIELD_CUSTOM_LIGHT_SURFACE_HEX, settings.customLightSurfaceHex)
            put(FIELD_CUSTOM_DARK_PRIMARY_HEX, settings.customDarkPrimaryHex)
            put(FIELD_CUSTOM_DARK_SURFACE_HEX, settings.customDarkSurfaceHex)
            put(FIELD_SELECTED_APP_ICON_ID, settings.selectedAppIconId)
            put(FIELD_AMOLED_DARK, settings.amoledDark)
            put(FIELD_DYNAMIC_COLOR, settings.dynamicColor)
            put(FIELD_TOOLBAR_AT_BOTTOM, settings.toolbarAtBottom)
            put(FIELD_COMPACT_TOOLBAR, settings.compactToolbar)
            put(FIELD_SEARCH_ENGINE, settings.searchEngine.name)
            put(
                FIELD_CUSTOM_SEARCH_ENGINES,
                JSONArray().apply {
                    settings.customSearchEngines.forEach { engine ->
                        put(
                            JSONObject().apply {
                                put(FIELD_ID, engine.id)
                                put(FIELD_NAME, engine.name)
                                put(FIELD_QUERY_URL_TEMPLATE, engine.queryUrlTemplate)
                            }
                        )
                    }
                }
            )
            put(FIELD_SELECTED_CUSTOM_SEARCH_ID, settings.selectedCustomSearchId ?: "")
            put(FIELD_SHOW_TAB_STRIP, settings.showTabStrip)
            put(FIELD_HOME_PAGE_URL, settings.homePageUrl)
            put(FIELD_HOMEPAGE_IMAGE_PATH, settings.homepageImagePath ?: "")
            put(FIELD_HOMEPAGE_DIMMING, settings.homepageDimming.toDouble())
            put(FIELD_HOMEPAGE_BLUR_DP, settings.homepageBlurDp.toDouble())
            put(FIELD_HOMEPAGE_FULL_BRIGHTNESS, settings.homepageFullBrightness)
            put(FIELD_SHOW_HOME_SHORTCUTS, settings.showHomeShortcuts)
            put(FIELD_SHOW_HOME_QUICK_ACTIONS, settings.showHomeQuickActions)
            put(FIELD_SHOW_HOME_GREETING, settings.showHomeGreeting)
            put(FIELD_STRIP_TRACKING_PARAMS, settings.stripTrackingParams)
            put(FIELD_BLOCK_SCREENSHOTS, settings.blockScreenshots)
            put(FIELD_CLEAR_DATA_ON_EXIT, settings.clearDataOnExit)
            put(FIELD_AUTOMATIC_FONT_SIZE, settings.automaticFontSize)
            put(FIELD_FONT_SIZE_PERCENT, settings.fontSizePercent)
            put(FIELD_FORCE_ZOOM, settings.forceZoom)
            put(FIELD_QUICK_DOWNLOAD, settings.quickDownload)
            put(FIELD_DOWNLOAD_WIFI_ONLY, settings.downloadWifiOnly)
            put(FIELD_KEEP_SCREEN_ON_DOWNLOADS, settings.keepScreenOnDownloads)
            put(FIELD_CATEGORIZE_DOWNLOADS, settings.categorizeDownloads)
            put(FIELD_DATA_SAVER, settings.dataSaver)
            put(FIELD_DISABLE_IMAGES, settings.disableImages)
            put(FIELD_DISABLE_AUTOPLAY, settings.disableAutoplay)
            put(FIELD_VIDEO_PLAYER_ENABLED, settings.videoPlayerEnabled)
            put(FIELD_BACKGROUND_PLAYBACK, settings.backgroundPlayback)
            put(FIELD_AUTO_PIP, settings.autoPip)
            put(FIELD_VIDEO_DOUBLE_TAP_SEEK, settings.videoDoubleTapSeek)
            put(FIELD_VIDEO_HOLD_SPEED_2X, settings.videoHoldSpeed2x)
            put(FIELD_OFFER_TO_TRANSLATE, settings.offerToTranslate)
            put(FIELD_TRANSLATION_TARGET_LANG, settings.translationTargetLang)
            put(FIELD_PROXY_ENABLED, settings.proxyEnabled)
            put(FIELD_PROXY_HOST, settings.proxyHost)
            put(FIELD_PROXY_PORT, settings.proxyPort)
            put(FIELD_PROXY_TYPE, settings.proxyType)
            put(FIELD_DEVELOPER_MODE_EXTENSIONS, settings.developerModeExtensions)
            put(FIELD_AUTO_UPDATE_EXTENSIONS, settings.autoUpdateExtensions)
            put(FIELD_WIFI_ONLY_EXTENSION_UPDATES, settings.wifiOnlyExtensionUpdates)
            put(FIELD_PERM_LOCATION, settings.permLocation.name)
            put(FIELD_PERM_CAMERA, settings.permCamera.name)
            put(FIELD_PERM_MICROPHONE, settings.permMicrophone.name)
            put(FIELD_PERM_NOTIFICATIONS, settings.permNotifications.name)
            put(FIELD_PERM_MOTION_SENSORS, settings.permMotionSensors.name)
            put(FIELD_PERM_NFC, settings.permNfc.name)
            put(FIELD_PERM_USB, settings.permUsb.name)
            put(FIELD_PERM_SERIAL_PORT, settings.permSerialPort.name)
            put(FIELD_PERM_HID, settings.permHidDevices.name)
            put(FIELD_PERM_FILE_EDITING, settings.permFileEditing.name)
            put(FIELD_PERM_CLIPBOARD, settings.permClipboard.name)
            put(FIELD_PERM_VR, settings.permVirtualReality.name)
            put(FIELD_PERM_AR, settings.permAugmentedReality.name)
            put(FIELD_PERM_LOCAL_NETWORK, settings.permLocalNetwork.name)
            put(FIELD_PERM_APPS_ON_DEVICE, settings.permAppsOnDevice.name)
            put(FIELD_BLOCK_THIRD_PARTY_COOKIES, settings.blockThirdPartyCookies)
            put(FIELD_ALLOW_POPUPS, settings.allowPopupsAndRedirects)
            put(FIELD_ALLOW_SOUND, settings.allowSound)
            put(FIELD_ALLOW_PROTECTED_CONTENT, settings.allowProtectedContent)
            put(FIELD_ALLOW_SITE_DATA, settings.allowOnDeviceSiteData)
            put(FIELD_JS_OPTIMIZATION, settings.jsOptimizationEnabled)
            put(FIELD_AUTO_REMOVE_PERMS, settings.autoRemoveUnusedPermissions)
            put(FIELD_DOH_PROVIDER, settings.dohProvider.name)
            put(FIELD_DOH_CUSTOM_URL, settings.dohCustomUrl)
            put(FIELD_GLOBAL_PRIVACY_CONTROL, settings.globalPrivacyControl)
            put(FIELD_FINGERPRINTING_PROTECTION, settings.fingerprintingProtection)
            put(FIELD_WEBRTC_LEAK_PROTECTION, settings.webrtcLeakProtection)
            put(FIELD_APP_LOCK_ENABLED, settings.appLockEnabled)
            put(FIELD_INCOGNITO_KEYBOARD, settings.incognitoKeyboard)
            put(FIELD_AUTO_CLEAR_CLIPBOARD, settings.autoClearClipboard)
        }
        prefs.edit().putString(KEY_SETTINGS, json.toString()).apply()
    }

    private fun loadShortcuts(): List<HomeShortcut> {
        val raw = prefs.getString(KEY_SHORTCUTS, null) ?: return DEFAULT_SHORTCUTS
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString(FIELD_ID, "")
                    val url = obj.optString(FIELD_URL, "")
                    val title = obj.optString(FIELD_TITLE, url)
                    if (id.isNotBlank() && url.isNotBlank()) {
                        add(HomeShortcut(id = id, title = title, url = url))
                    }
                }
            }
        }.getOrDefault(DEFAULT_SHORTCUTS)
    }

    private fun saveShortcuts(items: List<HomeShortcut>) {
        val array = JSONArray()
        for (item in items) {
            array.put(
                JSONObject().apply {
                    put(FIELD_ID, item.id)
                    put(FIELD_TITLE, item.title)
                    put(FIELD_URL, item.url)
                }
            )
        }
        prefs.edit().putString(KEY_SHORTCUTS, array.toString()).apply()
    }

    private fun loadProfile(): OrbitProfile {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return OrbitProfile()
        return runCatching {
            val obj = JSONObject(raw)
            val avatarPath = obj.optString(FIELD_AVATAR_PATH, "")
                .takeIf { it.isNotBlank() && File(it).exists() }
            OrbitProfile(
                name = obj.optString(FIELD_NAME, "Orbit User").ifBlank { "Orbit User" },
                avatarPath = avatarPath,
                activeMinutes = obj.optLong(FIELD_ACTIVE_MINUTES, 0L).coerceAtLeast(0L),
                lastActiveMs = obj.optLong(FIELD_LAST_ACTIVE_MS, System.currentTimeMillis()),
                backupCount = obj.optInt(FIELD_BACKUP_COUNT, 0).coerceAtLeast(0),
            )
        }.getOrDefault(OrbitProfile())
    }

    private fun saveProfile(profile: OrbitProfile) {
        val obj = JSONObject().apply {
            put(FIELD_NAME, profile.name)
            put(FIELD_AVATAR_PATH, profile.avatarPath ?: "")
            put(FIELD_ACTIVE_MINUTES, profile.activeMinutes)
            put(FIELD_LAST_ACTIVE_MS, profile.lastActiveMs)
            put(FIELD_BACKUP_COUNT, profile.backupCount)
        }
        prefs.edit().putString(KEY_PROFILE, obj.toString()).apply()
    }

    private fun loadBackupSettings(): BackupSettings {
        val raw = prefs.getString(KEY_BACKUP_SETTINGS, null) ?: return BackupSettings()
        return runCatching {
            val obj = JSONObject(raw)
            BackupSettings(
                autoBackupEnabled = obj.optBoolean(FIELD_AUTO_BACKUP_ENABLED, false),
                backupFolderUri = obj.optString(FIELD_BACKUP_FOLDER_URI, "").ifBlank { null },
                backupFolderLabel = obj.optString(
                    FIELD_BACKUP_FOLDER_LABEL,
                    "Download/Orbit Browser Backup",
                ),
                overwritePrevious = obj.optBoolean(FIELD_OVERWRITE_PREVIOUS, false),
                frequencyDays = obj.optInt(FIELD_FREQUENCY_DAYS, 10).coerceIn(0, 30),
                lastAutoBackupMs = obj.optLong(FIELD_LAST_AUTO_BACKUP_MS, 0L),
            )
        }.getOrDefault(BackupSettings())
    }

    private fun saveBackupSettings(backup: BackupSettings) {
        val obj = JSONObject().apply {
            put(FIELD_AUTO_BACKUP_ENABLED, backup.autoBackupEnabled)
            put(FIELD_BACKUP_FOLDER_URI, backup.backupFolderUri ?: "")
            put(FIELD_BACKUP_FOLDER_LABEL, backup.backupFolderLabel)
            put(FIELD_OVERWRITE_PREVIOUS, backup.overwritePrevious)
            put(FIELD_FREQUENCY_DAYS, backup.frequencyDays)
            put(FIELD_LAST_AUTO_BACKUP_MS, backup.lastAutoBackupMs)
        }
        prefs.edit().putString(KEY_BACKUP_SETTINGS, obj.toString()).apply()
    }

    private fun loadSiteCookiePolicies(): Map<String, SiteCookiePolicy> {
        val raw = prefs.getString(KEY_SITE_COOKIE_POLICIES, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val rawKey = keys.next()
                    val host = normalizeSiteHost(rawKey)
                    if (host.isBlank()) continue
                    val policyName = obj.optString(rawKey, "")
                    val policy = runCatching { SiteCookiePolicy.valueOf(policyName) }.getOrNull()
                    if (policy != null && policy != SiteCookiePolicy.DEFAULT) {
                        put(host, policy)
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun saveSiteCookiePolicies(policies: Map<String, SiteCookiePolicy>) {
        val obj = JSONObject()
        for ((host, policy) in policies) {
            if (policy != SiteCookiePolicy.DEFAULT && host.isNotBlank()) {
                obj.put(host, policy.name)
            }
        }
        prefs.edit().putString(KEY_SITE_COOKIE_POLICIES, obj.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "orbit_browser_storage"
        private const val WALLPAPER_FILE_NAME = "homepage_wallpaper.jpg"
        private const val AVATAR_FILE_NAME = "orbit_profile_avatar.jpg"
        private const val LEGACY_DEFAULT_HOME_PAGE = "https://en.m.wikipedia.org"
        private const val KEY_BOOKMARKS = "bookmarks"
        private const val KEY_BOOKMARK_FOLDERS = "bookmark_folders"
        private const val KEY_HISTORY = "history"
        private const val KEY_SETTINGS = "settings"
        private const val KEY_SHORTCUTS = "home_shortcuts"
        private const val KEY_PROFILE = "orbit_profile"
        private const val KEY_BACKUP_SETTINGS = "orbit_backup_settings"
        private const val KEY_SITE_COOKIE_POLICIES = "site_cookie_policies"
        private const val KEY_HTTPS_ONLY = "https_only"
        private const val KEY_TRACKER_BLOCKING = "tracker_blocking"

        private const val FIELD_ID = "id"
        private const val FIELD_URL = "url"
        private const val FIELD_TITLE = "title"
        private const val FIELD_CREATED_AT = "createdAt"
        private const val FIELD_CREATED_AT_MS = "createdAtMs"
        private const val FIELD_FOLDER_ID = "folderId"
        private const val FIELD_VISITED_AT = "visitedAt"

        private const val FIELD_HTTPS_ONLY = "httpsOnly"
        private const val FIELD_COLOR_PALETTE = "colorPalette"
        private const val FIELD_ACCENT_COLOR_INDEX = "accentColorIndex"
        private const val FIELD_SURFACE_INTENSITY = "surfaceIntensity"
        private const val FIELD_USE_CUSTOM_THEME = "useCustomTheme"
        private const val FIELD_CUSTOM_LIGHT_PRIMARY_HEX = "customLightPrimaryHex"
        private const val FIELD_CUSTOM_LIGHT_SURFACE_HEX = "customLightSurfaceHex"
        private const val FIELD_CUSTOM_DARK_PRIMARY_HEX = "customDarkPrimaryHex"
        private const val FIELD_CUSTOM_DARK_SURFACE_HEX = "customDarkSurfaceHex"
        private const val FIELD_SELECTED_APP_ICON_ID = "selectedAppIconId"
        private const val FIELD_CATEGORIZE_DOWNLOADS = "categorizeDownloads"
        private const val FIELD_DATA_SAVER = "dataSaver"
        private const val FIELD_DISABLE_IMAGES = "disableImages"
        private const val FIELD_DISABLE_AUTOPLAY = "disableAutoplay"
        private const val FIELD_VIDEO_PLAYER_ENABLED = "videoPlayerEnabled"
        private const val FIELD_BACKGROUND_PLAYBACK = "backgroundPlayback"
        private const val FIELD_AUTO_PIP = "autoPip"
        private const val FIELD_VIDEO_DOUBLE_TAP_SEEK = "videoDoubleTapSeek"
        private const val FIELD_VIDEO_HOLD_SPEED_2X = "videoHoldSpeed2x"
        private const val FIELD_OFFER_TO_TRANSLATE = "offerToTranslate"
        private const val FIELD_TRANSLATION_TARGET_LANG = "translationTargetLang"
        private const val FIELD_PROXY_ENABLED = "proxyEnabled"
        private const val FIELD_PROXY_HOST = "proxyHost"
        private const val FIELD_PROXY_PORT = "proxyPort"
        private const val FIELD_PROXY_TYPE = "proxyType"
        private const val FIELD_DEVELOPER_MODE_EXTENSIONS = "developerModeExtensions"
        private const val FIELD_AUTO_UPDATE_EXTENSIONS = "autoUpdateExtensions"
        private const val FIELD_WIFI_ONLY_EXTENSION_UPDATES = "wifiOnlyExtensionUpdates"
        private const val FIELD_NAME = "name"
        private const val FIELD_AVATAR_PATH = "avatarPath"
        private const val FIELD_ACTIVE_MINUTES = "activeMinutes"
        private const val FIELD_LAST_ACTIVE_MS = "lastActiveMs"
        private const val FIELD_BACKUP_COUNT = "backupCount"
        private const val FIELD_AUTO_BACKUP_ENABLED = "autoBackupEnabled"
        private const val FIELD_BACKUP_FOLDER_URI = "backupFolderUri"
        private const val FIELD_BACKUP_FOLDER_LABEL = "backupFolderLabel"
        private const val FIELD_OVERWRITE_PREVIOUS = "overwritePrevious"
        private const val FIELD_FREQUENCY_DAYS = "frequencyDays"
        private const val FIELD_LAST_AUTO_BACKUP_MS = "lastAutoBackupMs"
        private const val FIELD_TRACKER_BLOCKING = "trackerBlocking"
        private const val FIELD_JAVASCRIPT_ENABLED = "javaScriptEnabled"
        private const val FIELD_DESKTOP_MODE = "desktopMode"
        private const val FIELD_THEME_MODE = "themeMode"
        private const val FIELD_AMOLED_DARK = "amoled_dark"
        private const val FIELD_DYNAMIC_COLOR = "dynamicColor"
        private const val FIELD_TOOLBAR_AT_BOTTOM = "toolbarAtBottom"
        private const val FIELD_COMPACT_TOOLBAR = "compactToolbar"
        private const val FIELD_SEARCH_ENGINE = "searchEngine"
        private const val FIELD_CUSTOM_SEARCH_ENGINES = "customSearchEngines"
        private const val FIELD_SELECTED_CUSTOM_SEARCH_ID = "selectedCustomSearchId"
        private const val FIELD_SHOW_TAB_STRIP = "showTabStrip"
        private const val FIELD_QUERY_URL_TEMPLATE = "queryUrlTemplate"
        private const val FIELD_HOME_PAGE_URL = "homePageUrl"
        private const val FIELD_HOMEPAGE_IMAGE_PATH = "homepageImagePath"
        private const val FIELD_HOMEPAGE_DIMMING = "homepageDimming"
        private const val FIELD_HOMEPAGE_BLUR_DP = "homepageBlurDp"
        private const val FIELD_HOMEPAGE_FULL_BRIGHTNESS = "homepageFullBrightness"
        private const val FIELD_SHOW_HOME_SHORTCUTS = "showHomeShortcuts"
        private const val FIELD_SHOW_HOME_QUICK_ACTIONS = "showHomeQuickActions"
        private const val FIELD_SHOW_HOME_GREETING = "showHomeGreeting"
        private const val FIELD_STRIP_TRACKING_PARAMS = "stripTrackingParams"
        private const val FIELD_BLOCK_SCREENSHOTS = "blockScreenshots"
        private const val FIELD_CLEAR_DATA_ON_EXIT = "clearDataOnExit"
        private const val FIELD_AUTOMATIC_FONT_SIZE = "automaticFontSize"
        private const val FIELD_FONT_SIZE_PERCENT = "fontSizePercent"
        private const val FIELD_FORCE_ZOOM = "forceZoom"
        private const val FIELD_QUICK_DOWNLOAD = "quickDownload"
        private const val FIELD_DOWNLOAD_WIFI_ONLY = "downloadWifiOnly"
        private const val FIELD_KEEP_SCREEN_ON_DOWNLOADS = "keepScreenOnDownloads"
        private const val FIELD_PERM_LOCATION = "permLocation"
        private const val FIELD_PERM_CAMERA = "permCamera"
        private const val FIELD_PERM_MICROPHONE = "permMicrophone"
        private const val FIELD_PERM_NOTIFICATIONS = "permNotifications"
        private const val FIELD_PERM_MOTION_SENSORS = "permMotionSensors"
        private const val FIELD_PERM_NFC = "permNfc"
        private const val FIELD_PERM_USB = "permUsb"
        private const val FIELD_PERM_SERIAL_PORT = "permSerialPort"
        private const val FIELD_PERM_HID = "permHidDevices"
        private const val FIELD_PERM_FILE_EDITING = "permFileEditing"
        private const val FIELD_PERM_CLIPBOARD = "permClipboard"
        private const val FIELD_PERM_VR = "permVirtualReality"
        private const val FIELD_PERM_AR = "permAugmentedReality"
        private const val FIELD_PERM_LOCAL_NETWORK = "permLocalNetwork"
        private const val FIELD_PERM_APPS_ON_DEVICE = "permAppsOnDevice"
        private const val FIELD_BLOCK_THIRD_PARTY_COOKIES = "blockThirdPartyCookies"
        private const val FIELD_ALLOW_POPUPS = "allowPopupsAndRedirects"
        private const val FIELD_ALLOW_SOUND = "allowSound"
        private const val FIELD_ALLOW_PROTECTED_CONTENT = "allowProtectedContent"
        private const val FIELD_ALLOW_SITE_DATA = "allowOnDeviceSiteData"
        private const val FIELD_JS_OPTIMIZATION = "jsOptimizationEnabled"
        private const val FIELD_AUTO_REMOVE_PERMS = "autoRemoveUnusedPermissions"
        private const val FIELD_DOH_PROVIDER = "dohProvider"
        private const val FIELD_DOH_CUSTOM_URL = "dohCustomUrl"
        private const val FIELD_GLOBAL_PRIVACY_CONTROL = "globalPrivacyControl"
        private const val FIELD_FINGERPRINTING_PROTECTION = "fingerprintingProtection"
        private const val FIELD_WEBRTC_LEAK_PROTECTION = "webrtcLeakProtection"
        private const val FIELD_APP_LOCK_ENABLED = "appLockEnabled"
        private const val FIELD_INCOGNITO_KEYBOARD = "incognitoKeyboard"
        private const val FIELD_AUTO_CLEAR_CLIPBOARD = "autoClearClipboard"

        private fun parsePermissionMode(
            obj: JSONObject,
            field: String,
            default: SitePermissionMode,
        ): SitePermissionMode {
            val raw = obj.optString(field, default.name)
            return runCatching { SitePermissionMode.valueOf(raw) }.getOrDefault(default)
        }

        private fun parseCustomSearchEngines(array: JSONArray?): List<CustomSearchEngine> {
            if (array == null) return emptyList()
            return buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString(FIELD_ID, "").trim()
                    val name = obj.optString(FIELD_NAME, "").trim()
                    val template = obj.optString(FIELD_QUERY_URL_TEMPLATE, "").trim()
                    if (id.isNotBlank() && name.isNotBlank() && isSafeHttpUrl(template)) {
                        add(
                            CustomSearchEngine(
                                id = id,
                                name = name,
                                queryUrlTemplate = template,
                            )
                        )
                    }
                }
            }
        }

        private val DEFAULT_SHORTCUTS = listOf(
            HomeShortcut("default-ddg", "DuckDuckGo", "https://duckduckgo.com"),
            HomeShortcut("default-github", "GitHub", "https://github.com"),
            HomeShortcut("default-yt", "YouTube", "https://m.youtube.com"),
            HomeShortcut("default-wiki", "Wikipedia", "https://en.m.wikipedia.org"),
        )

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

        private val BOOKMARK_LINK_REGEX = Regex(
            pattern = """<a\b[^>]*\bhref\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))[^>]*>(.*?)</a>""",
            options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        )
        private val HTML_TAG_REGEX = Regex("<[^>]+>")

        /**
         * Pure helper that clears [folderId] from any [BookmarkItem] referencing it,
         * moving those bookmarks back to root (`folderId = null`).
         */
        fun clearBookmarkFolderInList(
            list: List<BookmarkItem>,
            folderId: String,
        ): List<BookmarkItem> {
            val target = folderId.trim()
            if (target.isBlank() || list.none { it.folderId == target }) return list
            return list.map { item ->
                if (item.folderId == target) item.copy(folderId = null) else item
            }
        }

        /**
         * Pure helper that moves any bookmark matching [url] into [folderId] (or root when `null`).
         */
        fun moveBookmarkToFolderInList(
            list: List<BookmarkItem>,
            url: String,
            folderId: String?,
        ): List<BookmarkItem> {
            val targetUrl = url.trim()
            if (targetUrl.isBlank()) return list
            val normalizedFolderId = folderId?.trim()?.ifBlank { null }
            var changed = false
            val updated = list.map { item ->
                if (item.url == targetUrl && item.folderId != normalizedFolderId) {
                    changed = true
                    item.copy(folderId = normalizedFolderId)
                } else {
                    item
                }
            }
            return if (changed) updated else list
        }

        /**
         * Exports [bookmarks] and [folders] to standard Netscape Bookmark HTML format.
         */
        fun exportBookmarksToHtml(
            bookmarks: List<BookmarkItem>,
            folders: List<BookmarkFolder> = emptyList(),
        ): String {
            val folderIds = folders.mapTo(HashSet()) { it.id }
            val byFolder = bookmarks.groupBy { item ->
                item.folderId?.takeIf { it in folderIds }
            }

            return buildString {
                appendLine("<!DOCTYPE NETSCAPE-Bookmark-file-1>")
                appendLine("<!-- This is an automatically generated file.")
                appendLine("     It will be read and overwritten.")
                appendLine("     DO NOT EDIT! -->")
                appendLine("""<META HTTP-EQUIV="Content-Type" CONTENT="text/html; charset=UTF-8">""")
                appendLine("<TITLE>Bookmarks</TITLE>")
                appendLine("<H1>Bookmarks</H1>")
                appendLine("<DL><p>")

                for (item in byFolder[null].orEmpty()) {
                    appendBookmarkAnchor(this, item, indent = "    ")
                }

                for (folder in folders) {
                    val addDateSec = (folder.createdAtMs / 1000L).coerceAtLeast(0L)
                    appendLine("""    <DT><H3 ADD_DATE="$addDateSec">${escapeHtml(folder.name)}</H3>""")
                    appendLine("    <DL><p>")
                    for (item in byFolder[folder.id].orEmpty()) {
                        appendBookmarkAnchor(this, item, indent = "        ")
                    }
                    appendLine("    </DL><p>")
                }

                append("</DL><p>")
            }
        }

        /**
         * Parses `<A HREF="...">Title</A>` links from Netscape Bookmark HTML,
         * allowing only safe `http` and `https` URLs.
         */
        fun parseBookmarksHtml(
            html: String,
            timestamp: Long = System.currentTimeMillis(),
        ): List<BookmarkItem> {
            if (html.isBlank()) return emptyList()
            val seenUrls = HashSet<String>()
            return buildList {
                for (match in BOOKMARK_LINK_REGEX.findAll(html)) {
                    val rawHref = match.groupValues[1]
                        .ifEmpty { match.groupValues[2] }
                        .ifEmpty { match.groupValues[3] }
                    val url = decodeHtmlEntities(rawHref).trim()
                    if (!isSafeHttpUrl(url) || !seenUrls.add(url)) continue

                    val rawTitle = match.groupValues[4].replace(HTML_TAG_REGEX, "")
                    val title = decodeHtmlEntities(rawTitle).trim().ifBlank { url }
                    add(
                        BookmarkItem(
                            url = url,
                            title = title,
                            createdAt = timestamp,
                        )
                    )
                }
            }
        }

        /**
         * Merges safe `http`/`https` bookmarks parsed from [html] into [existing],
         * skipping URLs already present, and returns the updated list and imported count.
         */
        fun mergeImportedBookmarks(
            existing: List<BookmarkItem>,
            html: String,
            timestamp: Long = System.currentTimeMillis(),
        ): Pair<List<BookmarkItem>, Int> {
            val parsed = parseBookmarksHtml(html, timestamp)
            if (parsed.isEmpty()) return existing to 0

            val existingUrls = existing.mapTo(HashSet()) { it.url }
            val newItems = parsed.filter { it.url !in existingUrls }
            if (newItems.isEmpty()) return existing to 0

            return (newItems + existing) to newItems.size
        }

        /**
         * Normalizes a host or URL string to a lowercase host key without scheme, port, or path.
         */
        fun normalizeSiteHost(host: String): String {
            val trimmed = host.trim().lowercase(Locale.ROOT)
            if (trimmed.isBlank()) return ""
            val withoutScheme = if ("://" in trimmed) trimmed.substringAfter("://") else trimmed
            val authority = withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#')
            val withoutUserInfo = authority.substringAfterLast('@')
            val withoutPort = if (withoutUserInfo.startsWith("[")) {
                withoutUserInfo.substringBefore(']') + "]"
            } else {
                withoutUserInfo.substringBefore(':')
            }
            return withoutPort.trim('.')
        }

        /**
         * Pure helper that updates a per-site cookie policy map for [host].
         * Setting [SiteCookiePolicy.DEFAULT] removes any explicit override for that host.
         */
        fun updateSiteCookiePoliciesMap(
            current: Map<String, SiteCookiePolicy>,
            host: String,
            policy: SiteCookiePolicy,
        ): Map<String, SiteCookiePolicy> {
            val normalizedHost = normalizeSiteHost(host)
            if (normalizedHost.isBlank()) return current

            val existing = current[normalizedHost]
            if (policy == SiteCookiePolicy.DEFAULT) {
                return if (existing == null) current else current - normalizedHost
            }
            if (existing == policy) return current
            return current + (normalizedHost to policy)
        }

        private fun appendBookmarkAnchor(sb: StringBuilder, item: BookmarkItem, indent: String) {
            val addDateSec = (item.createdAt / 1000L).coerceAtLeast(0L)
            sb.appendLine(
                """$indent<DT><A HREF="${escapeHtml(item.url)}" ADD_DATE="$addDateSec">${escapeHtml(item.title)}</A>"""
            )
        }

        private fun isSafeHttpUrl(url: String): Boolean {
            if (url.isBlank() || url.any { it.isISOControl() }) return false
            val lower = url.lowercase(Locale.ROOT)
            val afterScheme = when {
                lower.startsWith("https://") -> url.substring(8)
                lower.startsWith("http://") -> url.substring(7)
                else -> return false
            }
            return afterScheme.isNotBlank() && !afterScheme.startsWith("/")
        }

        private fun escapeHtml(text: String): String = buildString(text.length) {
            for (ch in text) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&#39;")
                    else -> append(ch)
                }
            }
        }

        private fun decodeHtmlEntities(text: String): String {
            return text
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
        }
    }
}
