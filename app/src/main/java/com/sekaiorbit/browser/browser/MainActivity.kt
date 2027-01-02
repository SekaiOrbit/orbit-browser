package com.sekaiorbit.browser.browser
import com.sekaiorbit.browser.bookmarks.BookmarkTabsRequest
import com.sekaiorbit.browser.browser.delegates.*
import com.sekaiorbit.browser.browser.find.*
import com.sekaiorbit.browser.browser.sheets.*
import com.sekaiorbit.browser.browser.suggestions.*
import com.sekaiorbit.browser.browser.webview.*
import com.sekaiorbit.browser.browser.desktop.DesktopMode
import com.sekaiorbit.browser.browser.desktop.SitePermissionDesktopChoices
import com.sekaiorbit.browser.browser.glass.PageCopy

import android.Manifest
import android.annotation.SuppressLint
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import com.sekaiorbit.browser.downloads.torrent.TorrentLinks
import com.sekaiorbit.browser.util.ignoreErrors
import kotlin.math.abs
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.base.ClintActivity
import com.sekaiorbit.browser.customtheme.ThemeChrome
import androidx.core.graphics.ColorUtils
import com.sekaiorbit.browser.R
import com.sekaiorbit.browser.BuildConfig
import com.sekaiorbit.browser.downloads.ClintDownloadManager
import com.sekaiorbit.browser.tabs.TabManager
import com.sekaiorbit.browser.ui.ClintSnackbarHost
import com.sekaiorbit.browser.ui.ConfirmDialogHostActivity
import com.sekaiorbit.browser.ui.OverlayHostActivity
import com.sekaiorbit.browser.ui.SnackbarHostActivity
import com.sekaiorbit.browser.ui.SystemBars
import com.sekaiorbit.browser.ui.glass.GlassPageHost
import com.sekaiorbit.browser.ui.showClintSnackbar
import com.sekaiorbit.browser.ui.theme.ClintComposeTheme
import com.sekaiorbit.browser.update.UpdateChecker
import com.sekaiorbit.browser.settings.datasaver.DataSaverMode
import android.animation.ValueAnimator
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.Uri
import android.os.HandlerThread
import android.speech.RecognizerIntent
import android.view.KeyEvent
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import com.sekaiorbit.browser.browser.toolbar.ToolbarCustomizationStore
import com.sekaiorbit.browser.browser.toolbar.ToolbarPrefs
import com.sekaiorbit.browser.browser.webview.ClintAutofill
import com.sekaiorbit.browser.browser.webview.ClintGecko
import com.sekaiorbit.browser.browser.webview.ClintWebNotifications
import com.sekaiorbit.browser.browser.webview.CustomViewCallback
import com.sekaiorbit.browser.downloads.DownloadBlobStore
import com.sekaiorbit.browser.extensions.ClintExtensions
import com.sekaiorbit.browser.extensions.ExtensionHost
import com.sekaiorbit.browser.media.MediaPlaybackService
import com.sekaiorbit.browser.privacy.BrowsingDataCleaner
import com.sekaiorbit.browser.privacy.IncognitoNotification
import com.sekaiorbit.browser.devtools.DevToolsPrefs
import com.sekaiorbit.browser.privacy.PrivacyPrefs
import com.sekaiorbit.browser.profiles.ActiveProfile
import com.sekaiorbit.browser.profiles.ProfileWiper
import com.sekaiorbit.browser.profiles.WebProfiles
import com.sekaiorbit.browser.setup.SetupActivity
import com.sekaiorbit.browser.shortcuts.ShortcutPinner
import com.sekaiorbit.browser.shortcuts.ShortcutStore
import com.sekaiorbit.browser.shortcuts.ShortcutSurfaces
import com.sekaiorbit.browser.shortcuts.ShortcutTabSessionManager
import com.sekaiorbit.browser.tabs.TabBarPlacement
import com.sekaiorbit.browser.tabs.TabGroupPrefs
import com.sekaiorbit.browser.tabs.TabStripPrefs
import com.sekaiorbit.browser.ui.listscreen.ConfirmDialogConfig
import com.sekaiorbit.browser.util.PREF_STRIP_URL_SCHEME
import com.sekaiorbit.browser.util.get
import com.sekaiorbit.browser.util.set
import com.sekaiorbit.browser.mediacapture.MediaCapturePrefs
import com.sekaiorbit.browser.browser.refreshlink.RefreshLinkSession
import com.sekaiorbit.browser.browser.refreshlink.RefreshLinkTarget

open class MainActivity : ClintActivity(), OverlayHostActivity, SnackbarHostActivity, ConfirmDialogHostActivity, DownloadFolderPickerHost, GlassPageHost {

    companion object {
        private const val TRIM_MEMORY_BACKGROUND_LEVEL = 40
        private const val TRIM_MEMORY_MODERATE_LEVEL = 60
        private const val DEEP_BACKGROUND_TRIM_DELAY_MS = 60000L
        const val EXTRA_SHORTCUT_ID = "extra_shortcut_id"
        const val EXTRA_SHORTCUT_TARGET_URL = "extra_shortcut_target_url"
        const val ACTION_NEW_TAB = "com.sekaiorbit.browser.action.NEW_TAB"
        const val ACTION_NEW_INCOGNITO_TAB = "com.sekaiorbit.browser.action.NEW_INCOGNITO_TAB"
        const val ACTION_SEARCH = "com.sekaiorbit.browser.action.SEARCH"
        const val ACTION_VOICE_SEARCH = "com.sekaiorbit.browser.action.VOICE_SEARCH"
        private const val WIDGET_ACTION_SCHEME = "glance-action"
    }

    internal open val webAppShortcutId: String? get() = null

    internal open val isWebApp: Boolean get() = false

    internal var refreshLinkSession: RefreshLinkSession? = null

    internal val desktopMode = DesktopMode(SitePermissionDesktopChoices(this))
    internal val uiState = MainUiState(desktopMode)

    override val systemBars: SystemBars
        get() = SystemBars(uiState.hideStatusBar, uiState.hideSystemNavigation)

    override var confirmDialogConfig: ConfirmDialogConfig?
        get() = uiState.confirmDialogConfig
        set(value) { uiState.confirmDialogConfig = value }

    override var overlayContent by mutableStateOf<(@Composable () -> Unit)?>(null)

    override val snackbarHostState = SnackbarHostState()

    override val glassPage = PageCopy(lifecycle)

    internal lateinit var webContainer: FrameLayout
    internal lateinit var swipeRefreshView: ClintSwipeRefreshLayout

    internal lateinit var prefs: SharedPreferences
    internal val tabManager = TabManager()

    internal var barAnimator: ValueAnimator? = null
    internal var hasWebBottomNav: Boolean = false
    internal var nestedScrollActive = false
    internal var canvasTouchActive = false
    internal var swipeGuardBlocked = false
    internal var contentInsetsUpdatePosted = false
    private var swipeGuardInitX = 0f
    private var swipeGuardInitY = 0f

    internal var fullscreenView: View? = null
    internal var fullscreenCallback: CustomViewCallback? = null
    internal var videoPipReceiver: BroadcastReceiver? = null

    internal var suggestionFetcher: SuggestionFetcher? = null
    internal var suggestionsBgThread: HandlerThread? = null
    internal var suggestionsBgHandler: Handler? = null
    internal var lastOnlineSuggestions: List<String> = emptyList()

    private var backPressedOnce = false
    private val backPressHandler = Handler(Looper.getMainLooper())

    internal var filePathCallback: ValueCallback<Array<Uri>>? = null
    internal var cameraImageUri: Uri? = null
    internal var downloadDialogFolderPickerCallback: ((Uri) -> Unit)? = null

    override fun pickDownloadFolder(onPicked: (Uri) -> Unit) {
        downloadDialogFolderPickerCallback = onPicked
        launchDownloadDialogFolderPicker()
    }

    internal val voiceSearchLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val forFind = uiState.find.voicePending
        uiState.find.voicePending = false
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            matches?.firstOrNull()?.takeIf { it.isNotBlank() }?.let { if (forFind) openFind(it.trim()) else onSearchSubmitted(it) }
        }
    }

    internal val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uris = if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            when {
                data?.clipData != null -> {
                    val clip = data.clipData!!
                    Array(clip.itemCount) { clip.getItemAt(it).uri }
                }
                data?.data != null -> arrayOf(data.data!!)
                cameraImageUri != null -> arrayOf(cameraImageUri!!)
                else -> null
            }
        } else {
            null
        }
        cameraImageUri?.takeIf { uris?.contains(it) != true }?.let { ignoreErrors { contentResolver.delete(it, null, null) } }
        filePathCallback?.onReceiveValue(uris)
        filePathCallback = null
        cameraImageUri = null
    }

    internal val downloadDialogFolderPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data ?: return@registerForActivityResult
            downloadDialogFolderPickerCallback?.invoke(uri)
        }
        downloadDialogFolderPickerCallback = null
    }

    internal var pendingShortcutIconCallback: ((Bitmap?) -> Unit)? = null

    internal val shortcutIconPickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val callback = pendingShortcutIconCallback
        pendingShortcutIconCallback = null
        val bitmap = uri?.let { picked ->
            runCatching { contentResolver.openInputStream(picked)?.use { BitmapFactory.decodeStream(it) } }.getOrNull()
        }
        callback?.invoke(bitmap)
    }

    private val closeIncognitoTabsHandler: () -> Unit = { closeAllIncognitoTabs() }

    private val keyboardRestorer by lazy { KeyboardRestorer(window) }

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            "javascript_enabled" -> applyJavaScript()
            PrivacyPrefs.COOKIE_POLICY -> applyCookiePolicy()
            PrivacyPrefs.ETP_LEVEL, PrivacyPrefs.FINGERPRINTING_PROTECTION -> applyTrackingProtectionSettings()
            "do_not_track" -> applyDoNotTrackSettings()
            ClintAutofill.PREF_AUTOFILL_ENABLED -> applyAutofillSettings()
            "custom_user_agent" -> applyUserAgent()
            MediaCapturePrefs.ENABLED.key -> updateMediaCaptureEnabledState()
            DevToolsPrefs.ENABLED.key -> syncDevToolsScript()
            "show_home_button", "home_button_right" -> updateHomeButtonState()
            PREF_STRIP_URL_SCHEME -> updateStripUrlSchemeState()
            TabGroupPrefs.PREF_SHOW_GROUP_BAR, TabStripPrefs.PREF_SHOW_TAB_STRIP -> updateTabCount()
            TabGroupPrefs.PREF_TAB_GROUPS_ENABLED -> applyTabGroupsSetting()
            TabBarPlacement.PREF_TAB_STRIP_POSITION, TabBarPlacement.PREF_TAB_GROUP_BAR_POSITION -> updateTabBarPositions()
            in DataSaverMode.PAGE_KEYS -> applyDataSaverSettings()
            ToolbarPrefs.SCROLL_HIDE_MODE.key, ToolbarPrefs.ADDRESS_BAR_POSITION.key -> showBars(animated = false)
        }
        if (ToolbarCustomizationStore.isLayoutKey(key)) updateToolbarLayout()
        onTranslationPrefChanged(key)
        ClintGecko.pushConfig()
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        webContainer = FrameLayout(this)
        swipeRefreshView = ClintSwipeRefreshLayout(this).apply {
            addView(webContainer, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }

        prefs = PreferenceManager.getDefaultSharedPreferences(this)
        tabManager.activeProfileId = ActiveProfile.id(this)
        if (!prefs.getBoolean("setup_complete", false)) {
            startActivity(Intent(this, SetupActivity::class.java))
            finish()
            return
        }
        if (isWebApp && webAppShortcutId?.let { ShortcutStore.get(this, it) }?.opensAsApp != true) {
            finishAndRemoveTask()
            return
        }
        prefs.registerOnSharedPreferenceChangeListener(prefsListener)
        ClintGecko.init(this)
        BrowserHosts.register(this)
        ClintGecko.pushConfig()
        setupExtensions()
        ClintGecko.setCookiePolicy(PrivacyPrefs.cookiePolicy(prefs))
        syncBaseScripts()
        syncGlobalScripts()
        updateMediaCaptureEnabledState()
        updateHomeButtonState()
        updateStripUrlSchemeState()
        uiState.toolbarLayout = ToolbarCustomizationStore.read(prefs)
        updateTabBarPositions()
        setupTranslations()
        tabManager.framelessShortcutIds = ShortcutStore.framelessIds(this)
        ShortcutPinner.migrateLaunchIntents(this)
        ShortcutSurfaces.refresh(this)
        applySystemUiVisibility()

        setContent {
            ClintComposeTheme {
                MainScreen(activity = this, state = uiState)
                overlayContent?.invoke()
                ExtensionHost(
                    browserInsets = WindowInsets(top = uiState.contentPaddingTopPx, bottom = uiState.contentPaddingBottomPx)
                )
                ClintSnackbarHost(hostState = snackbarHostState)
            }
        }

        ClintDownloadManager.createNotificationChannel(this)
        ClintDownloadManager.init(this)
        initializeWebsiteBlockerEngine()
        ClintWebNotifications.createChannel(this)
        if (!isWebApp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !prefs.getBoolean(SetupActivity.PREF_NOTIFICATIONS_ASKED, false) &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
        ) {
            requestSystemPermission(Manifest.permission.POST_NOTIFICATIONS) {}
        }
        if (!isWebApp && !BuildConfig.IS_FOSS && prefs.getBoolean("check_update_on_launch", true)) {
            val skipOnMetered = prefs.getBoolean("skip_update_on_metered", true)
            val isBeta = prefs.getBoolean("beta_channel", false)
            if (!skipOnMetered || !isNetworkMetered()) {
                UpdateChecker.check(this, isBeta, silent = true)
            }
        }
        migrateScrollHideMode()
        migrateLegacyTabMenuStyle()
        setupSwipeRefresh()
        setupAddressBar()
        applyAddressBarPosition()
        val webAppId = webAppShortcutId
        if (webAppId != null) {
            applyShortcutFrameless(webAppId)
            val launched = savedInstanceState == null
            openOrResumeShortcutTab(webAppId, null, intent.getStringExtra(EXTRA_SHORTCUT_TARGET_URL)?.takeIf { launched }, launched)
            setupBackPressedDispatcher()
            return
        }
        if (savedInstanceState == null && PrivacyPrefs.closesTabsOnExit(prefs)) discardSavedTabs()
        IncognitoNotification.closeTabsHandler = closeIncognitoTabsHandler
        if (savedInstanceState == null) ProfileWiper.purgeTemporary(this, synchronous = true)
        val refreshLinkTarget = RefreshLinkTarget.from(intent)
        val shortcutId = intent.getStringExtra(EXTRA_SHORTCUT_ID)
        val searchAction = searchActionFrom(intent)
        val launchIntent = intent
        applyShortcutFrameless(shortcutId)
        if (refreshLinkTarget != null) {
            setIntent(Intent())
            restoreTabs()
            startRefreshLinkSession(refreshLinkTarget)
        } else if (shortcutId != null) {
            val fallbackUrl = getUrlFromIntent(intent)
            val targetUrl = intent.getStringExtra(EXTRA_SHORTCUT_TARGET_URL)
            setIntent(Intent())
            restoreTabs()
            openOrResumeShortcutTab(shortcutId, fallbackUrl, targetUrl)
        } else {
            val intentUrl = getUrlFromIntent(intent)
            val newTabIncognito = newTabModeFrom(intent)
            val bookmarkTabs = BookmarkTabsRequest.take(intent)
            setIntent(Intent())
            if (bookmarkTabs != null) {
                restoreTabs()
                openBookmarkTabs(bookmarkTabs)
            } else if (newTabIncognito != null) {
                restoreTabs()
                openNewTab(isIncognito = newTabIncognito)
            } else if (!intentUrl.isNullOrEmpty()) {
                restoreTabs()
                openNewTab(isIncognito = false, url = intentUrl, openedExternally = true)
            } else {
                val restored = restoreTabs()
                if (shouldReopenInIncognito()) {
                    openNewTab(isIncognito = true, url = getHomepageUrl(true))
                } else if (!restored) {
                    openNewTab(isIncognito = false, url = getHomepageUrl(false))
                }
            }
        }
        searchAction?.let(::runSearchAction)
        if (savedInstanceState == null) ClintWebNotifications.open(this, launchIntent)
        setupBackPressedDispatcher()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val mediaTabId = intent.getStringExtra(MediaPlaybackService.EXTRA_TAB_ID)
        if (mediaTabId != null) {
            if (!isWebApp) setIntent(Intent())
            focusTabById(mediaTabId)
            return
        }
        webAppShortcutId?.let { webAppId ->
            openOrResumeShortcutTab(webAppId, null, intent.getStringExtra(EXTRA_SHORTCUT_TARGET_URL))
            return
        }
        syncFramelessShortcuts()
        val refreshLinkTarget = RefreshLinkTarget.from(intent)
        val shortcutId = intent.getStringExtra(EXTRA_SHORTCUT_ID)
        val wasShortcutFrameless = uiState.isShortcutFrameless
        applyShortcutFrameless(shortcutId)
        if (refreshLinkTarget != null) {
            setIntent(Intent())
            startRefreshLinkSession(refreshLinkTarget)
            return
        }
        if (shortcutId != null) {
            val fallbackUrl = getUrlFromIntent(intent)
            val targetUrl = intent.getStringExtra(EXTRA_SHORTCUT_TARGET_URL)
            setIntent(Intent())
            openOrResumeShortcutTab(shortcutId, fallbackUrl, targetUrl)
            return
        }
        val url = getUrlFromIntent(intent)
        val newTabIncognito = newTabModeFrom(intent)
        val searchAction = searchActionFrom(intent)
        val bookmarkTabs = BookmarkTabsRequest.take(intent)
        setIntent(Intent())
        if (wasShortcutFrameless) {
            exitShortcutFramelessToNormal()
        }
        if (ClintWebNotifications.open(this, intent)) return
        if (bookmarkTabs != null) {
            openBookmarkTabs(bookmarkTabs)
        } else if (newTabIncognito != null) {
            openNewTab(isIncognito = newTabIncognito)
        } else if (!url.isNullOrEmpty()) {
            openNewTab(isIncognito = false, url = url, openedExternally = true)
        } else if (searchAction != null) {
            runSearchAction(searchAction)
        }
    }

    private fun searchActionFrom(intent: Intent): String? =
        intent.action?.takeIf { it == ACTION_SEARCH || it == ACTION_VOICE_SEARCH }

    private fun runSearchAction(action: String) {
        window.decorView.post {
            if (action == ACTION_VOICE_SEARCH) {
                handleVoiceSearchTap()
            } else {
                openSearchOverlay(isBottom = uiState.addressBarPosition == AddressBarPosition.BOTTOM)
            }
        }
    }

    private fun newTabModeFrom(intent: Intent): Boolean? = when (intent.action) {
        ACTION_NEW_TAB -> false
        ACTION_NEW_INCOGNITO_TAB -> true
        else -> null
    }

    override fun onResume() {
        super.onResume()
        if (isFinishing) return
        BrowserHosts.bringToFront(this)
        refreshActiveShortcut()
        setupExtensions()
        ClintDownloadManager.resumeTimeoutPaused(this)
        tabManager.activeTab?.let { ClintExtensions.setActiveSession(it.webView.session) }
        ClintExtensions.reassertActiveSession()
        addBackgroundPlaybackScript()
        addVideoTakeoverScript()
        syncFramelessShortcuts()
        if (!isWebApp) resumeBrowserTabs()
        updateTabCount()
        if (::swipeRefreshView.isInitialized) updateSwipeRefreshColors(uiState.isIncognito)
        resetBars()
        uiState.homepageRefresh++
        uiState.profileRevision++
    }

    private fun resumeBrowserTabs() {
        val storedProfile = ActiveProfile.id(this)
        if (storedProfile != tabManager.activeProfileId) switchProfile(storedProfile)
        closeInactiveTabs()
        BrowsingDataCleaner.consumeCloseTabsRequest()?.let { since ->
            val activeTabId = tabManager.activeTab?.id
            val ids = tabManager.tabs
                .filter {
                    !tabManager.isGhostTab(it) &&
                        BrowsingDataCleaner.isTabInRange(it.lastActiveAt, it.id == activeTabId, since)
                }
                .map { it.id }
            if (ids.isNotEmpty()) {
                ids.forEach(::onTabClosed)
                onTabGroupsChanged()
                showClintSnackbar(resources.getQuantityString(R.plurals.tab_menu_closed_tabs, ids.size, ids.size))
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        keyboardRestorer.onFocusChanged(hasFocus)
        if (hasFocus) applySystemUiVisibility()
    }

    private val deepBackgroundTrim = Runnable {
        trimBackgroundTabs(0)
        hibernateActiveTabIfHidden()
    }

    override fun onStart() {
        super.onStart()
        ClintGecko.main.removeCallbacks(deepBackgroundTrim)
        tabManager.activeTab?.webView?.onResume()
    }

    override fun onPause() {
        keyboardRestorer.onLeaving()
        super.onPause()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        onVideoUserLeaveHint()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        onVideoPipModeChanged(isInPictureInPictureMode)
    }

    override fun onStop() {
        super.onStop()
        keyboardRestorer.onStop()
        if (isInPictureInPictureMode || uiState.video.inPip) scheduleVideoPipDismissCheck()
        recordBrowsingMode()
        if (isFinishing && PrivacyPrefs.closesTabsOnExit(prefs)) {
            discardSavedTabsAsync()
        } else {
            saveTabs()
        }
        tabManager.activeTab?.webView?.onBackground()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        when {
            level >= TRIM_MEMORY_MODERATE_LEVEL -> {
                trimBackgroundTabs(0)
                hibernateActiveTabIfHidden()
            }
            level >= TRIM_MEMORY_BACKGROUND_LEVEL -> {
                trimBackgroundTabs(BACKGROUND_TRIM_KEEP_LIVE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ClintGecko.main.removeCallbacks(deepBackgroundTrim)
                    ClintGecko.main.postDelayed(deepBackgroundTrim, DEEP_BACKGROUND_TRIM_DELAY_MS)
                }
            }
            level == 10 || level == 15 -> trimBackgroundTabs(0)
        }
    }

    override fun adjustWindowChrome(chrome: ThemeChrome): ThemeChrome {
        val color = uiState.framelessThemeColor ?: return chrome
        val light = ColorUtils.calculateLuminance(color) > 0.5
        return chrome.copy(statusBar = color, navigationBar = color, lightStatusBar = light, lightNavigationBar = light)
    }

    override fun onSystemThemeChanged() {
        applyWebDarkModeToAllTabs()
        if (::swipeRefreshView.isInitialized) updateSwipeRefreshColors(uiState.isIncognito)
    }

    override fun onDestroy() {
        ClintGecko.main.removeCallbacks(deepBackgroundTrim)
        if (isFinishing && !isWebApp) ProfileWiper.purgeTemporary(this, synchronous = false)
        releaseVideoPipReceiver()
        teardownExtensions()
        prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
        BrowserHosts.unregister(this)
        ShortcutRuntime.release(this)
        endRefreshLinkSession()
        if (IncognitoNotification.closeTabsHandler === closeIncognitoTabsHandler) {
            IncognitoNotification.closeTabsHandler = null
        }
        tabManager.destroyAll()
        if (!isWebApp) IncognitoNotification.sync(this, false)
        suggestionFetcher?.cancel()
        suggestionsBgThread?.quitSafely()
        super.onDestroy()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                swipeGuardInitX = ev.x
                swipeGuardInitY = ev.y
                swipeGuardBlocked = false
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (!swipeGuardBlocked) {
                    swipeGuardBlocked = true
                    swipeRefreshView.isEnabled = false
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (!swipeGuardBlocked) {
                    val dx = abs(ev.x - swipeGuardInitX)
                    val dy = abs(ev.y - swipeGuardInitY)
                    if (dx > slop && dx >= dy) {
                        swipeGuardBlocked = true
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (swipeGuardBlocked) {
                    swipeGuardBlocked = false
                    updateMainContentInsets()
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && handleFindShortcut(event)) return true
        return super.dispatchKeyEvent(event)
    }

    private fun setupBackPressedDispatcher() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (uiState.websiteBlockedRequest != null) {
                    dismissWebsiteBlockedOverlay()
                    return
                }
                if (fullscreenView != null) {
                    exitFullscreen()
                    return
                }
                if (uiState.find.open && !uiState.searchOverlayOpen) {
                    if (uiState.find.listOpen) uiState.find.listOpen = false else closeFind()
                    return
                }
                if (uiState.searchOverlayOpen) {
                    closeSearchOverlay()
                    return
                }
                val activeTab = tabManager.activeTab
                val wv = activeTab?.webView
                if (wv?.canGoBack() == true) {
                    wv.goBack()
                    return
                }
                if (activeTab != null && closeTabOnBack(activeTab)) {
                    return
                }
                if (activeTab != null && returnHomeOnBack(activeTab)) {
                    return
                }
                handleExitConfirmation()
            }
        })
    }

    private fun handleExitConfirmation() {
        if (isWebApp) {
            moveTaskToBack(true)
            return
        }
        val mode = prefs.getString("exit_confirmation", "toast") ?: "toast"
        when (mode) {
            "off" -> finish()
            "dialog" -> showExitDialog()
            else -> handleToastExit()
        }
    }

    private fun handleToastExit() {
        if (backPressedOnce) {
            backPressHandler.removeCallbacksAndMessages(null)
            finish()
            return
        }
        backPressedOnce = true
        Toast.makeText(this, getString(R.string.exit_tap_again), Toast.LENGTH_SHORT).show()
        backPressHandler.postDelayed({ backPressedOnce = false }, 2000L)
    }

    private fun showExitDialog() {
        uiState.confirmDialogConfig = ConfirmDialogConfig(
            title = getString(R.string.exit_dialog_title),
            message = getString(R.string.exit_dialog_message),
            cancelable = false,
            positiveLabel = getString(R.string.exit_dialog_confirm),
            onPositive = { finish() },
            negativeLabel = getString(R.string.action_cancel)
        )
    }

    fun onTabSelected(index: Int) { captureActiveTabThumbnail(); activateTab(index) }
    fun onSwipeTabChange(direction: Int): Boolean {
        val visibleIndices = tabManager.tabs.indices.filter { !tabManager.isGhostTab(tabManager.tabs[it]) }
        val currentPos = visibleIndices.indexOf(tabManager.activeIndex)
        if (currentPos == -1) return false
        val newPos = currentPos - direction
        if (newPos !in visibleIndices.indices) return false
        onTabSelected(visibleIndices[newPos])
        return true
    }
    fun releaseShortcutGroupTabs(ids: List<String>) {
        discardTabs(ids.mapNotNull { tabManager.find(it) })
    }

    fun onTabClosed(tabId: String) {
        val tab = tabManager.find(tabId) ?: return
        val wasActive = tab === tabManager.activeTab
        discardTab(tab)
        if (isWebApp) {
            when {
                tabManager.tabs.isEmpty() -> {
                    webAppShortcutId?.let { ShortcutTabSessionManager.clear(this, it) }
                    finishAndRemoveTask()
                }
                wasActive -> attachActiveWebView()
                else -> updateTabCount()
            }
            return
        }
        if (tabManager.previews().isEmpty()) {
            openNewTab(false, profileId = WebProfiles.DEFAULT_ID)
            return
        }
        val activeTab = tabManager.activeTab
        if (activeTab != null && tabManager.isGhostTab(activeTab)) {
            if (!activateTab(tabManager.tabs.indexOfFirst { !tabManager.isGhostTab(it) })) openNewTab(false, profileId = WebProfiles.DEFAULT_ID)
        } else if (wasActive) attachActiveWebView()
        else updateTabCount()
    }
    fun onNewTab() { openNewTab(false) }
    fun onNewTabInProfile(profileId: String) { openNewTab(isIncognito = false, profileId = profileId) }
    fun onSwitchProfile(profileId: String) { switchProfile(profileId) }
    fun onNewIncognitoTab() { openNewTab(true) }

    inner class NestedScrollBridge {
        @JavascriptInterface
        fun onNestedScroll(active: Boolean) {
            runOnUiThread { nestedScrollActive = active }
        }
    }

    inner class CanvasTouchBridge {
        @JavascriptInterface
        fun onCanvasTouch(active: Boolean) {
            runOnUiThread { canvasTouchActive = active }
        }
    }

    inner class BottomNavBridge {
        @JavascriptInterface
        fun onBottomNavDetected(detected: Boolean) {
            runOnUiThread {
                if (detected && !hasWebBottomNav) {
                    hasWebBottomNav = true
                }
            }
        }
    }

    inner class BlobDownloadBridge {
        @JavascriptInterface
        fun receiveBlob(base64: String, filename: String, mimeType: String) {
            ClintGecko.io.execute {
                val blob = DownloadBlobStore.fromBase64(applicationContext, base64)
                runOnUiThread {
                    if (blob == null) {
                        Toast.makeText(this@MainActivity, R.string.download_response_failed, Toast.LENGTH_SHORT).show()
                    } else if (isFinishing || isDestroyed) {
                        ClintDownloadManager.enqueueBlob(applicationContext, blob, filename, mimeType)
                    } else {
                        showDownloadDialogForBlob(blob, filename, mimeType)
                    }
                }
            }
        }

        @JavascriptInterface
        fun onError(error: String) {
            runOnUiThread {
                Toast.makeText(this@MainActivity, R.string.download_response_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    internal open fun tabIntent(tabId: String): Intent =
        Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(MediaPlaybackService.EXTRA_TAB_ID, tabId)

    internal fun isNetworkMetered(): Boolean {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return false
        return cm.isActiveNetworkMetered
    }

    private fun migrateScrollHideMode() {
        when (prefs[ToolbarPrefs.SCROLL_HIDE_MODE]) {
            "top_only" -> prefs[ToolbarPrefs.SCROLL_HIDE_MODE] = "search_bar"
            "bottom_only" -> prefs[ToolbarPrefs.SCROLL_HIDE_MODE] =
                if (prefs[ToolbarPrefs.ADDRESS_BAR_POSITION] == "bottom") "search_bar" else "navigation_bar"
        }
    }

    private fun migrateLegacyTabMenuStyle() {
        if (prefs.contains("tab_menu_style")) {
            prefs.edit().remove("tab_menu_style").apply()
        }
    }

    fun onImageOpenInNewTab(imageUrl: String) { handleLinkOpenInNewTab(imageUrl) }
    fun onImageOpenIncognito(imageUrl: String) { handleLinkOpenIncognito(imageUrl) }
    fun onImageOpenInNormalTab(imageUrl: String) { handleLinkOpenInNormalTab(imageUrl) }
    fun onImageOpenInCurrentTab(imageUrl: String) { dismissContentPreview(); loadUrl(imageUrl) }
    fun onImagePreview(imageUrl: String) { handleImagePreview(imageUrl) }
    fun onImageCopy(imageUrl: String) { handleImageCopy(imageUrl) }
    fun onImageDownload(imageUrl: String, altText: String) { handleImageDownload(imageUrl, altText) }
    fun onImageShare(imageUrl: String) { handleImageShare(imageUrl) }

    fun onLinkOpenInNewTab(url: String) { handleLinkOpenInNewTab(url) }
    fun onLinkOpenIncognito(url: String) { handleLinkOpenIncognito(url) }
    fun onLinkOpenInNormalTab(url: String) { handleLinkOpenInNormalTab(url) }
    fun onLinkOpenNewTabBackground(url: String) { handleLinkOpenNewTabBackground(url) }
    fun onLinkOpenInNewTabInGroup(url: String) { handleLinkOpenInNewTabInGroup(url) }
    fun isIncognitoActive(): Boolean = tabManager.activeTab?.isIncognito == true
    fun isTabGroupsEnabled(): Boolean = TabGroupPrefs.isEnabled(prefs)
    fun onLinkPreviewPage(url: String) { handleLinkPreviewPage(url) }
    fun onLinkCopyAddress(url: String) { handleLinkCopyAddress(url) }
    fun onLinkCopyText(url: String, text: String) { handleLinkCopyText(text) }
    fun onLinkShare(url: String) { handleLinkShare(url) }
    fun onLinkPlayWithLucky(url: String, title: String) { handleLinkPlayWithLucky(url, title) }

    fun onPreviewOpenInNewTab(url: String) { handleLinkOpenInNewTab(url) }

    fun onPreviewLinkOpenInNewTab(url: String) { dismissContentPreview(); handleLinkOpenInNewTab(url) }
    fun onPreviewLinkOpenIncognito(url: String) { dismissContentPreview(); handleLinkOpenIncognito(url) }
    fun onPreviewLinkOpenInNormalTab(url: String) { dismissContentPreview(); handleLinkOpenInNormalTab(url) }
    fun onPreviewLinkOpenInCurrentTab(url: String) { dismissContentPreview(); loadUrl(url) }
    fun onPreviewLinkCopyAddress(url: String) { handleLinkCopyAddress(url) }
    fun onPreviewLinkCopyText(url: String, text: String) { handleLinkCopyText(text) }
    fun onPreviewLinkShare(url: String) { handleLinkShare(url) }

    private fun dismissContentPreview() {
        uiState.contentPreviewRequest = null
    }

    private fun getUrlFromIntent(intent: Intent?): String? {
        if (intent == null) return null
        return when (intent.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)?.let { TorrentLinks.findMagnet(it)?.link ?: it }
            else -> intent.data?.takeUnless { it.scheme == WIDGET_ACTION_SCHEME }?.toString()
        }
    }
}
