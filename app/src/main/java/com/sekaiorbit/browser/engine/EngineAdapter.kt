package com.sekaiorbit.browser.engine

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import kotlinx.coroutines.flow.StateFlow

/**
 * Snapshot of the active page's loading and metadata state exposed by [EngineAdapter].
 */
data class EnginePageState(
    val currentUrl: String = "",
    val title: String = "",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isFullScreen: Boolean = false,
    val isCrashed: Boolean = false,
    val loadError: String? = null,
    val isSecure: Boolean = false,
    val isPrivate: Boolean = false,
)

/**
 * Represents a single browser tab managed by [EngineAdapter].
 */
data class EngineTab(
    val id: String,
    val state: EnginePageState = EnginePageState(),
    val isPrivate: Boolean = false,
)

/**
 * Snapshot of all open tabs and the currently active tab ID.
 */
data class EngineTabsState(
    val tabs: List<EngineTab> = emptyList(),
    val activeTabId: String? = null,
) {
    val activeTab: EngineTab?
        get() = tabs.firstOrNull { it.id == activeTabId }
}

/**
 * Engine-agnostic prompt and site-permission requests surfaced to the UI.
 */
sealed interface EnginePromptRequest {
    data class Alert(
        val title: String,
        val message: String,
        val onDismiss: () -> Unit,
    ) : EnginePromptRequest

    data class Confirm(
        val title: String,
        val message: String,
        val onConfirm: () -> Unit,
        val onCancel: () -> Unit,
    ) : EnginePromptRequest

    data class TextInput(
        val title: String,
        val message: String,
        val defaultValue: String,
        val onSubmit: (String) -> Unit,
        val onCancel: () -> Unit,
    ) : EnginePromptRequest

    data class ContentPermission(
        val origin: String,
        val permissionName: String,
        val onAllow: () -> Unit,
        val onDeny: () -> Unit,
    ) : EnginePromptRequest
}

/**
 * Request for Android runtime permissions needed by web content.
 */
data class AndroidPermissionRequest(
    val permissions: List<String>,
    val onResult: (Boolean) -> Unit,
)

/**
 * Request to pick one or more files for `<input type="file">`.
 */
data class FilePickerRequest(
    val mimeTypes: List<String>,
    val allowMultiple: Boolean,
    val onFilesSelected: (List<Uri>) -> Unit,
    val onCancel: () -> Unit,
)

/**
 * Request to download a file intercepted by the engine.
 */
data class EngineDownloadRequest(
    val url: String,
    val fileName: String,
    val mimeType: String?,
)

/**
 * Request to show a context menu for a long-pressed link or media element.
 */
data class EngineContextMenuRequest(
    val linkUrl: String? = null,
    val imageUrl: String? = null,
    val title: String = "",
)

/**
 * Snapshot of active Find-in-Page match state.
 */
data class EngineFindResult(
    val current: Int = 0,
    val total: Int = 0,
    val found: Boolean = false,
)

/**
 * Extracted article content for distraction-free Reader Mode.
 */
data class EngineReaderArticle(
    val url: String = "",
    val title: String = "",
    val byline: String = "",
    val siteName: String = "",
    val paragraphs: List<String> = emptyList(),
)

/**
 * Installed browser extension metadata.
 */
data class EngineExtension(
    val id: String,
    val name: String,
    val version: String,
    val description: String = "",
    val enabled: Boolean = true,
    val allowedInPrivateBrowsing: Boolean = false,
    val optionsPageUrl: String? = null,
)

/**
 * Toolbar browser or page action exposed by an installed WebExtension.
 */
data class EngineExtensionAction(
    val extensionId: String,
    val title: String,
    val badgeText: String? = null,
    val isPageAction: Boolean = false,
)

/**
 * Permission prompt emitted when installing a WebExtension.
 */
data class EngineExtensionInstallPrompt(
    val id: String,
    val name: String,
    val permissions: List<String>,
    val origins: List<String>,
    val onConfirm: (allowPrivate: Boolean) -> Unit,
    val onCancel: () -> Unit,
)

/**
 * Engine-level site permission & content policy.
 */
data class EngineSitePermissionPolicy(
    val locationMode: String = "BLOCKED",
    val cameraMode: String = "BLOCKED",
    val microphoneMode: String = "BLOCKED",
    val notificationsMode: String = "ASK",
    val allowSound: Boolean = true,
    val allowProtectedContent: Boolean = true,
    val allowOnDeviceSiteData: Boolean = true,
    val allowPopupsAndRedirects: Boolean = false,
)

/**
 * Engine-level privacy policy covering tracker blocking, fingerprinting protection,
 * Global Privacy Control (GPC), WebRTC leak protection, and DNS-over-HTTPS (TRR).
 */
data class EnginePrivacyPolicy(
    val trackerBlocking: Boolean = true,
    val fingerprintingProtection: Boolean = true,
    val globalPrivacyControl: Boolean = true,
    val webrtcLeakProtection: Boolean = true,
    val dohMode: Int = 0,
    val dohUri: String = "",
)

/**
 * Active HTML5/Web MediaSession state exposed by the engine.
 */
data class EngineMediaState(
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
)

/**
 * Classification of a media or subtitle resource detected by the engine.
 */
enum class CapturedMediaKind {
    VIDEO,
    AUDIO,
    STREAM,
    SUBTITLE,
}

/**
 * Metadata for a media, stream, or subtitle URL captured from network traffic or page DOM.
 */
data class EngineCapturedMedia(
    val url: String,
    val pageUrl: String,
    val title: String,
    val mimeType: String,
    val kind: CapturedMediaKind,
    val detectedAtMs: Long = System.currentTimeMillis(),
)

/**
 * Engine boundary for the browser. All code outside `engine/` talks to the
 * web engine exclusively through this interface.
 */
interface EngineAdapter {
    /** Underlying web engine version string (e.g. GeckoView version). */
    val engineVersion: String

    /** Observable state of the active page (URL, title, progress, loading status). */
    val pageState: StateFlow<EnginePageState>

    /** Observable state of all open tabs and the active tab selection. */
    val tabsState: StateFlow<EngineTabsState>

    /** Cached preview thumbnails keyed by tab ID. */
    val tabThumbnails: StateFlow<Map<String, Bitmap>>

    /** Active media playback state for background playback & PiP. */
    val mediaState: StateFlow<EngineMediaState>

    /** Media, stream, and subtitle URLs captured from network requests and DOM elements. */
    val capturedMedia: StateFlow<List<EngineCapturedMedia>>

    /** Clears all captured media items. */
    fun clearCapturedMedia()

    /** Enables or disables keeping active media tabs alive in the background. */
    fun setBackgroundPlaybackEnabled(enabled: Boolean)

    /** Resumes active media playback. */
    fun mediaPlay()

    /** Pauses active media playback. */
    fun mediaPause()

    /** Stops active media playback. */
    fun mediaStop()

    /** Captures a preview thumbnail of the currently visible tab. */
    fun captureActiveTabThumbnail()

    /** Currently active web prompt or site-permission dialog request, if any. */
    val activePrompt: StateFlow<EnginePromptRequest?>

    /** Currently pending Android runtime permission request, if any. */
    val androidPermissionRequest: StateFlow<AndroidPermissionRequest?>

    /** Currently pending file-picker request, if any. */
    val filePickerRequest: StateFlow<FilePickerRequest?>

    /** Currently pending file download request, if any. */
    val downloadRequest: StateFlow<EngineDownloadRequest?>

    /** Clears the pending download request once handled or dismissed. */
    fun clearDownloadRequest()

    /** Currently pending context menu request, if any. */
    val contextMenuRequest: StateFlow<EngineContextMenuRequest?>

    /** Clears the pending context menu request once handled or dismissed. */
    fun clearContextMenuRequest()

    /** Current Find-in-Page match result, if active. */
    val findResult: StateFlow<EngineFindResult?>

    /** Extracted Reader Mode article for the active page, if open. */
    val readerArticle: StateFlow<EngineReaderArticle?>

    /** Extracts readable article content from the active page into [readerArticle]. */
    fun extractReaderArticle()

    /** Closes Reader Mode by clearing [readerArticle]. */
    fun clearReaderArticle()

    /** Installed user WebExtensions. */
    val installedExtensions: StateFlow<List<EngineExtension>>

    /** Active extension install permission prompt, if any. */
    val extensionInstallPrompt: StateFlow<EngineExtensionInstallPrompt?>

    /** Toolbar actions (browser/page actions) registered by installed extensions. */
    val extensionActions: StateFlow<List<EngineExtensionAction>>

    /** Title of the currently open extension popup, or null when closed. */
    val extensionPopupTitle: StateFlow<String?>

    /** Refreshes [installedExtensions] from the engine. */
    fun refreshExtensions()

    /** Installs a WebExtension from an `.xpi` URL or `content://` URI. */
    fun installExtension(uriOrUrl: String)

    /** Enables or disables an installed extension by [id]. */
    fun setExtensionEnabled(id: String, enabled: Boolean)

    /** Allows or disallows an installed extension in Private tabs. */
    fun setExtensionPrivateAllowed(id: String, allowed: Boolean)

    /** Uninstalls an extension by [id]. */
    fun uninstallExtension(id: String)

    /** Opens the options page for an installed extension if it provides one. */
    fun openExtensionOptions(extensionId: String)

    /** Triggers the action/popup for an extension, falling back to its options page. */
    fun openExtensionPopup(extensionId: String)

    /** Closes any currently open extension popup session. */
    fun closeExtensionPopup()

    /** Creates and returns the Android View that renders the active extension popup session. */
    fun createExtensionPopupView(context: Context): View

    /** Checks for and applies updates for all installed extensions. */
    fun updateAllExtensions()

    /** Translates the active page from [fromLang] to [toLang]. */
    fun translateCurrentPage(fromLang: String, toLang: String)

    /** Restores the active translated page back to its original language. */
    fun restoreTranslatedPage()

    /** Searches for [query] in the active page. */
    fun findInPage(query: String)

    /** Advances to the next Find-in-Page match. */
    fun findNext()

    /** Moves to the previous Find-in-Page match. */
    fun findPrevious()

    /** Clears Find-in-Page highlights and resets state. */
    fun clearFindInPage()

    /** Applies HTTPS-Only and tracker-blocking privacy settings to the engine. */
    fun applyPrivacySettings(httpsOnly: Boolean, trackerBlocking: Boolean)

    /** Applies privacy, JavaScript, and desktop-mode settings to the engine. */
    fun applyAdvancedSettings(
        httpsOnly: Boolean,
        trackerBlocking: Boolean,
        javaScriptEnabled: Boolean,
        desktopMode: Boolean,
    )

    /** Applies accessibility font scaling and pinch-zoom settings to the engine. */
    fun applyAccessibilitySettings(
        automaticFontSize: Boolean,
        fontSizePercent: Int,
        forceZoom: Boolean,
    )

    /** Applies Data Saver, image blocking, and autoplay blocking settings. */
    fun applyDataSaverSettings(
        dataSaver: Boolean,
        disableImages: Boolean,
        disableAutoplay: Boolean,
    )

    /** Applies default site permission and content policies to the engine. */
    fun applySitePermissionPolicy(policy: EngineSitePermissionPolicy)

    /** Applies engine-level privacy policy (ETP, fingerprinting, GPC, WebRTC, DoH/TRR). */
    fun applyEnginePrivacyPolicy(policy: EnginePrivacyPolicy)

    /** Updates the Website Blocker domain list and enabled flag. */
    fun setDomainBlocklist(enabled: Boolean, blockedDomains: Set<String>)

    /** Prints or saves the active page as a PDF using Android PrintManager. */
    fun printCurrentPage(activityContext: Context)

    /** Clears browsing data (cookies, cache, site storage) from the engine. */
    fun clearBrowsingData()

    /** Creates and returns the Android View that renders the active web session. */
    fun createView(context: Context): View

    /** Loads the given URL in the active session. */
    fun loadUrl(url: String)

    /** Opens a new tab, makes it active, loads [url], and returns its tab ID. */
    fun newTab(url: String = "about:blank", isPrivate: Boolean = false): String

    /** Switches the active tab to [tabId]. */
    fun selectTab(tabId: String)

    /** Closes [tabId]; if it was the last tab, opens a fresh default tab. */
    fun closeTab(tabId: String)

    /** Navigates back in session history if possible. */
    fun goBack()

    /** Navigates forward in session history if possible. */
    fun goForward()

    /** Reloads the current page. */
    fun reload()

    /** Stops the current page load. */
    fun stop()

    /** Exits full-screen mode if the active session is currently full-screen. */
    fun exitFullScreen()

    /** Notifies the engine that the host Activity entered the foreground. */
    fun onForeground()

    /** Notifies the engine that the host Activity moved to the background. */
    fun onBackground()

    /** Notifies the engine of system memory pressure to trim non-essential caches. */
    fun onTrimMemory()

    /** Releases session resources when the host is destroyed. */
    fun release()
}
