package com.sekaiorbit.browser.browser

import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon as AndroidIcon
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.backup.BackupRestoreScreen
import com.sekaiorbit.browser.base.OrbitActivity
import com.sekaiorbit.browser.blocker.BlockerMode
import com.sekaiorbit.browser.blocker.WebsiteBlockerManager
import com.sekaiorbit.browser.blocker.WebsiteBlockerScreen
import com.sekaiorbit.browser.bookmarks.BookmarkManager
import com.sekaiorbit.browser.bookmarks.BookmarksScreen
import com.sekaiorbit.browser.browser.cookiescontrol.CookiesControlSheet
import com.sekaiorbit.browser.browser.find.FindBar
import com.sekaiorbit.browser.browser.home.OrbitHome
import com.sekaiorbit.browser.browser.menu.OverflowMenuSheet
import com.sekaiorbit.browser.browser.reader.ReaderArticle
import com.sekaiorbit.browser.browser.reader.ReaderModeScreen
import com.sekaiorbit.browser.browser.sheets.ContextMenuSheet
import com.sekaiorbit.browser.browser.siteinfo.SiteInfoSheet
import com.sekaiorbit.browser.customtheme.CustomThemeEditorScreen
import com.sekaiorbit.browser.downloads.DownloadsScreen
import com.sekaiorbit.browser.downloads.OrbitDownloadManager
import com.sekaiorbit.browser.engine.EnginePromptRequest
import com.sekaiorbit.browser.engine.EngineSessionState
import com.sekaiorbit.browser.engine.GeckoEngineAdapter
import com.sekaiorbit.browser.engine.TabAudioState
import com.sekaiorbit.browser.extensions.ExtensionsScreen
import com.sekaiorbit.browser.extensions.OrbitExtension
import com.sekaiorbit.browser.grabber.GrabberScreen
import com.sekaiorbit.browser.history.HistoryManager
import com.sekaiorbit.browser.history.HistoryScreen
import com.sekaiorbit.browser.mediacapture.CapturedMediaItem
import com.sekaiorbit.browser.mediacapture.MediaCaptureScreen
import com.sekaiorbit.browser.parental.ParentalControls
import com.sekaiorbit.browser.parental.ParentalGateDialog
import com.sekaiorbit.browser.parental.ProtectedArea
import com.sekaiorbit.browser.privacy.PrivacyGuard
import com.sekaiorbit.browser.privacy.PrivacyPrefs
import com.sekaiorbit.browser.profiles.ActiveProfile
import com.sekaiorbit.browser.profiles.ProfilesScreen
import com.sekaiorbit.browser.settings.SettingsScreen
import com.sekaiorbit.browser.setup.SetupPrefs
import com.sekaiorbit.browser.setup.SetupScreen
import com.sekaiorbit.browser.translation.TranslationManager
import com.sekaiorbit.browser.tabs.BrowserTab
import com.sekaiorbit.browser.tabs.ClosedTabRecord
import com.sekaiorbit.browser.tabs.OrbitTabStrip
import com.sekaiorbit.browser.tabs.TabManager
import com.sekaiorbit.browser.tabs.TabMenuScreen
import com.sekaiorbit.browser.tabs.TabRestoreHelper
import com.sekaiorbit.browser.tabs.TabSessionManager
import com.sekaiorbit.browser.tabs.TabStripPrefs
import com.sekaiorbit.browser.tabs.TabThumbnailCache
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors
import com.sekaiorbit.browser.ui.theme.OrbitComposeTheme
import com.sekaiorbit.browser.util.copyToClipboard
import com.sekaiorbit.browser.util.UrlSafety
import com.sekaiorbit.browser.util.formatUrlForDisplay

private enum class BrowserOverlay {
    NONE,
    TABS,
    BOOKMARKS,
    HISTORY,
    DOWNLOADS,
    GRABBER,
    MEDIA_CAPTURE,
    BLOCKER,
    EXTENSIONS,
    BACKUP,
    SETTINGS,
    PROFILES,
    SEARCH,
    READER,
    CUSTOM_THEME
}

class MainActivity : OrbitActivity() {
    private val tabManager = TabManager()
    private lateinit var sessionManager: TabSessionManager
    private lateinit var thumbnailCache: TabThumbnailCache
    private lateinit var bookmarkManager: BookmarkManager
    private lateinit var historyManager: HistoryManager
    private lateinit var downloadManager: OrbitDownloadManager
    private lateinit var blockerManager: WebsiteBlockerManager
    private var uiRevision by mutableIntStateOf(0)
    private var isLocked by mutableStateOf(false)
    private var needsSetup by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        needsSetup = !SetupPrefs.isComplete(this)
        sessionManager = TabSessionManager(this)
        thumbnailCache = TabThumbnailCache(this)
        bookmarkManager = BookmarkManager(this)
        historyManager = HistoryManager(this)
        downloadManager = OrbitDownloadManager.getInstance(this)
        blockerManager = WebsiteBlockerManager(this)
        GeckoEngineAdapter.pushBlockerConfig(blockerManager)
        tabManager.activeProfileId = ActiveProfile.get(this)

        if (PrivacyPrefs.read(this).appLockEnabled && PrivacyGuard.canAuthenticate(this)) {
            isLocked = true
            triggerUnlock()
        }

        val restored = sessionManager.restoreSession(tabManager)
        if (restored == 0) {
            createAndSelectTab(url = null, isIncognito = false)
        }
        if (savedInstanceState == null) {
            handleIncomingIntent(intent)?.let { url ->
                createAndSelectTab(url = url, isIncognito = false)
            }
            clearIncomingIntent()
        }
        resumePendingUrl(tabManager.activeTab)

        setContent {
            OrbitComposeTheme(revision = uiRevision) {
                if (needsSetup) {
                    SetupScreen(onFinished = { needsSetup = false })
                } else if (isLocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(LocalOrbitColors.current.background),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = LocalOrbitColors.current.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Orbit Browser Locked",
                                color = LocalOrbitColors.current.onSurface,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                            Button(onClick = { triggerUnlock() }) {
                                Text("Unlock")
                            }
                        }
                    }
                } else {
                    OrbitBrowserRoot(
                        revision = uiRevision,
                        tabManager = tabManager,
                        sessionManager = sessionManager,
                        thumbnailCache = thumbnailCache,
                        bookmarkManager = bookmarkManager,
                        historyManager = historyManager,
                        downloadManager = downloadManager,
                        blockerManager = blockerManager,
                        onCreateTab = { url, incognito -> createAndSelectTab(url, incognito) },
                        onSelectTab = { tabId ->
                            val idx = tabManager.indexOf(tabId)
                            if (idx >= 0) {
                                tabManager.switchTo(idx)
                                resumePendingUrl(tabManager.activeTab)
                                bumpRevision()
                            }
                        },
                        onCloseTab = { tabId -> closeTabById(tabId) },
                        onMutated = { bumpRevision() }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (!isLocked) {
            handleIncomingIntent(intent)?.let { url ->
                createAndSelectTab(url = url, isIncognito = false)
            }
        }
        setIntent(Intent(this, MainActivity::class.java).setAction(Intent.ACTION_MAIN))
    }

    override fun onStop() {
        super.onStop()
        sessionManager.saveSession(tabManager)
    }

    override fun onDestroy() {
        if (isFinishing && !isChangingConfigurations) {
            val prefs = PreferenceManager.getDefaultSharedPreferences(this)
            if (prefs.getBoolean("clear_on_exit", false)) {
                if (prefs.getBoolean("clear_on_exit_history", false)) {
                    historyManager.clearAll()
                }
                if (prefs.getBoolean("clear_on_exit_tabs", false)) {
                    for (i in tabManager.tabs.lastIndex downTo 0) {
                        tabManager.closeTab(i)
                    }
                    sessionManager.saveSession(tabManager)
                }
                val clearCookies = prefs.getBoolean("clear_on_exit_cookies", false)
                val clearCache = prefs.getBoolean("clear_on_exit_cache", false)
                if (clearCookies || clearCache) {
                    GeckoEngineAdapter.clearDataByFlags(cookies = clearCookies, cache = clearCache)
                }
            }
        }
        if (isFinishing) {
            tabManager.tabs.forEach { it.engine.release() }
        }
        super.onDestroy()
    }

    private fun triggerUnlock() {
        PrivacyGuard.authenticate(
            activity = this,
            onSuccess = { isLocked = false }
        )
    }

    private fun bumpRevision() {
        GeckoEngineAdapter.applyPrivacyConfig(this, PrivacyPrefs.read(this))
        uiRevision++
    }

    private fun resumePendingUrl(tab: BrowserTab?) {
        if (tab == null) return
        val url = TabRestoreHelper.consumePendingUrl(tab) ?: return
        val safeUrl = UrlSafety.sanitizeLink(url) ?: return
        tab.engine.initialize(this)
        tab.engine.loadUrl(safeUrl)
    }

    private fun createAndSelectTab(url: String?, isIncognito: Boolean): BrowserTab {
        val profileId = ActiveProfile.get(this)
        val safeUrl = url?.let { UrlSafety.sanitizeLink(it) }
        val engine = GeckoEngineAdapter(isIncognito = isIncognito, profileId = profileId).also {
            it.initialize(this)
            if (safeUrl != null) it.loadUrl(safeUrl)
        }
        val tab = BrowserTab(
            title = "New Tab",
            url = url.orEmpty(),
            isIncognito = isIncognito,
            profileId = profileId,
            engine = engine
        )
        tabManager.add(tab)
        bumpRevision()
        return tab
    }

    private fun closeTabById(tabId: String) {
        val idx = tabManager.indexOf(tabId)
        if (idx < 0) return
        val tab = tabManager.tabs[idx]
        val group = tab.groupId?.let { gid -> tabManager.groups.firstOrNull { it.id == gid } }
        sessionManager.recordClosedTab(tab, group)
        thumbnailCache.remove(tab.id)
        tabManager.closeTab(idx)
        if (tabManager.count == 0) {
            createAndSelectTab(url = null, isIncognito = false)
        } else {
            bumpRevision()
        }
    }

    private fun clearIncomingIntent() {
        setIntent(Intent(this, MainActivity::class.java).setAction(Intent.ACTION_MAIN))
    }

    private fun handleIncomingIntent(intent: Intent?): String? =
        UrlSafety.sanitizeLink(intent?.dataString)
}

@Composable
private fun OrbitBrowserRoot(
    revision: Int,
    tabManager: TabManager,
    sessionManager: TabSessionManager,
    thumbnailCache: TabThumbnailCache,
    bookmarkManager: BookmarkManager,
    historyManager: HistoryManager,
    downloadManager: OrbitDownloadManager,
    blockerManager: WebsiteBlockerManager,
    onCreateTab: (String?, Boolean) -> BrowserTab,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onMutated: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val showTabStrip = remember(revision) { TabStripPrefs.isEnabled(context, prefs) }
    val addressBarAtTop = remember(revision) { prefs.getString("address_bar_position", "bottom") == "top" }
    val showHomeBtn = remember(revision) { prefs.getBoolean("show_home_button", true) }
    val homeBtnRight = remember(revision) { prefs.getBoolean("home_button_right", false) }
    var overlay by remember { mutableStateOf(BrowserOverlay.NONE) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSiteInfo by remember { mutableStateOf(false) }
    var showCookiesControl by remember { mutableStateOf(false) }
    var pendingGate by remember { mutableStateOf<Pair<ProtectedArea, BrowserOverlay>?>(null) }
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }

    fun openProtected(area: ProtectedArea, target: BrowserOverlay) {
        if (ParentalControls.isAreaLocked(context, area)) {
            pendingGate = area to target
        } else {
            overlay = target
        }
    }

    val activeTab = remember(revision) { tabManager.activeTab }
    val sessionState by activeTab?.engine?.state?.collectAsState() ?: remember { mutableStateOf(EngineSessionState()) }
    val activePrompt by activeTab?.engine?.activePrompt?.collectAsState() ?: remember { mutableStateOf(null) }
    val androidPermReq by activeTab?.engine?.androidPermissionRequest?.collectAsState() ?: remember { mutableStateOf(null) }
    val filePickerReq by activeTab?.engine?.filePickerRequest?.collectAsState() ?: remember { mutableStateOf(null) }
    val downloadReq by activeTab?.engine?.downloadRequest?.collectAsState() ?: remember { mutableStateOf(null) }
    val blockerMode by blockerManager.mode.collectAsState()
    val capturedMedia by GeckoEngineAdapter.capturedMedia.collectAsState()
    val contextHit by GeckoEngineAdapter.contextHit.collectAsState()
    val extractedReader by GeckoEngineAdapter.readerArticle.collectAsState()
    val extInstallPrompt by GeckoEngineAdapter.extensionInstallPrompt.collectAsState()
    if (activeTab != null) {
        if (sessionState.title.isNotBlank()) activeTab.title = sessionState.title
        if (sessionState.url.isNotBlank()) activeTab.url = sessionState.url
    }

    LaunchedEffect(activeTab?.id, sessionState.url, sessionState.isLoading) {
        if (activeTab != null && !activeTab.isIncognito && !sessionState.isLoading && sessionState.url.startsWith("http")) {
            historyManager.recordVisit(sessionState.url, sessionState.title)
        }
    }

    val androidPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.isNotEmpty() && results.values.all { it }
        androidPermReq?.onResult?.invoke(granted)
    }
    LaunchedEffect(androidPermReq) {
        val req = androidPermReq ?: return@LaunchedEffect
        androidPermLauncher.launch(req.permissions.toTypedArray())
    }

    val singleFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val req = filePickerReq ?: return@rememberLauncherForActivityResult
        if (uri != null) req.onFilesSelected(listOf(uri)) else req.onCancel()
    }
    val multiFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val req = filePickerReq ?: return@rememberLauncherForActivityResult
        if (uris.isNotEmpty()) req.onFilesSelected(uris) else req.onCancel()
    }
    LaunchedEffect(filePickerReq) {
        val req = filePickerReq ?: return@LaunchedEffect
        val types = req.mimeTypes.ifEmpty { listOf("*/*") }.toTypedArray()
        if (req.allowMultiple) multiFileLauncher.launch(types) else singleFileLauncher.launch(types)
    }

    val colors = LocalOrbitColors.current
    val addressFocusRequester = remember { FocusRequester() }
    val isHome = sessionState.url.isEmpty() || sessionState.url == "about:blank"
    var input by remember(activeTab?.id, sessionState.url) {
        mutableStateOf(if (isHome) "" else formatUrlForDisplay(sessionState.url))
    }

    BackHandler(enabled = overlay != BrowserOverlay.NONE || showFindBar ||
        showOverflowMenu || showSiteInfo || showCookiesControl ||
        pendingGate != null || contextHit != null || sessionState.canGoBack) {
        when {
            pendingGate != null -> pendingGate = null
            contextHit != null -> GeckoEngineAdapter.dismissContextHit()
            showOverflowMenu -> showOverflowMenu = false
            showSiteInfo -> showSiteInfo = false
            showCookiesControl -> showCookiesControl = false
            overlay != BrowserOverlay.NONE -> overlay = BrowserOverlay.NONE
            showFindBar -> {
                showFindBar = false
                activeTab?.engine?.clearFindMatches()
            }
            sessionState.canGoBack -> activeTab?.engine?.goBack()
        }
    }

    @Composable
    fun OverlayContent() {
    when (overlay) {
        BrowserOverlay.TABS -> {
            val closedTabs = remember(revision) { sessionManager.listClosedTabs() }
            TabMenuScreen(
                tabs = remember(revision) { tabManager.previews() },
                groups = remember(revision) { tabManager.groups.toList() },
                activeTabId = activeTab?.id,
                closedTabs = closedTabs,
                thumbnailProvider = { id -> thumbnailCache.get(id) },
                onSelectTab = { id ->
                    onSelectTab(id)
                    overlay = BrowserOverlay.NONE
                },
                onCloseTab = onCloseTab,
                onNewTab = { incognito ->
                    onCreateTab(null, incognito)
                    overlay = BrowserOverlay.NONE
                },
                onTogglePin = { id ->
                    tabManager.togglePinTab(id)
                    onMutated()
                },
                onToggleMute = { id ->
                    tabManager.find(id)?.let { t ->
                        t.engine.setMuted(t.engine.audioState != TabAudioState.MUTED)
                        onMutated()
                    }
                },
                onCreateGroup = { id, name ->
                    tabManager.createGroup(listOf(id), name = name)
                    onMutated()
                },
                onToggleGroupCollapsed = { gid ->
                    tabManager.toggleGroupCollapsed(gid)
                    onMutated()
                },
                onCloseGroup = { gid ->
                    tabManager.closeGroup(gid)
                    if (tabManager.count == 0) onCreateTab(null, false)
                    onMutated()
                },
                onSortTabs = { mode ->
                    tabManager.sortTabs(mode)
                    onMutated()
                },
                onCloseAllInMode = { incognito ->
                    val indices = tabManager.tabs.indices
                        .filter { tabManager.tabs[it].isIncognito == incognito }
                        .sortedDescending()
                    indices.forEach { tabManager.closeTab(it) }
                    if (tabManager.count == 0) onCreateTab(null, false)
                    onMutated()
                },
                onRestoreClosedTab = { record: ClosedTabRecord ->
                    sessionManager.deleteClosedTab(record.id)
                    onCreateTab(record.url, false)
                    overlay = BrowserOverlay.NONE
                },
                onClearClosedTabs = {
                    sessionManager.clearClosedTabs()
                    onMutated()
                },
                onDismiss = { overlay = BrowserOverlay.NONE }
            )
            return
        }
        BrowserOverlay.BOOKMARKS -> {
            BookmarksScreen(
                manager = bookmarkManager,
                onOpenUrl = { url -> UrlSafety.sanitizeLink(url)?.let { activeTab?.engine?.loadUrl(it) } },
                onDismiss = { overlay = BrowserOverlay.NONE }
            )
            return
        }
        BrowserOverlay.HISTORY -> {
            HistoryScreen(
                manager = historyManager,
                onOpenUrl = { url -> UrlSafety.sanitizeLink(url)?.let { activeTab?.engine?.loadUrl(it) } },
                onDismiss = { overlay = BrowserOverlay.NONE }
            )
            return
        }
        BrowserOverlay.DOWNLOADS -> {
            DownloadsScreen(
                manager = downloadManager,
                onOpenGrabber = { overlay = BrowserOverlay.GRABBER },
                onOpenMediaCapture = { overlay = BrowserOverlay.MEDIA_CAPTURE },
                onDismiss = { overlay = BrowserOverlay.NONE }
            )
            return
        }
        BrowserOverlay.GRABBER -> {
            GrabberScreen(
                initialUrl = sessionState.url,
                downloadManager = downloadManager,
                onDismiss = { overlay = BrowserOverlay.DOWNLOADS }
            )
            return
        }
        BrowserOverlay.MEDIA_CAPTURE -> {
            MediaCaptureScreen(
                items = capturedMedia,
                downloadManager = downloadManager,
                onClear = { GeckoEngineAdapter.clearCapturedMedia() },
                onDismiss = { overlay = BrowserOverlay.DOWNLOADS }
            )
            return
        }
        BrowserOverlay.BLOCKER -> {
            WebsiteBlockerScreen(
                manager = blockerManager,
                onDismiss = {
                    GeckoEngineAdapter.pushBlockerConfig(blockerManager)
                    overlay = BrowserOverlay.NONE
                }
            )
            return
        }
        BrowserOverlay.EXTENSIONS -> {
            var extensions by remember { mutableStateOf<List<OrbitExtension>>(emptyList()) }
            LaunchedEffect(revision) {
                GeckoEngineAdapter.listExtensions(context) { list -> extensions = list }
            }
            ExtensionsScreen(
                extensions = extensions,
                onInstallFromUrl = { url ->
                    GeckoEngineAdapter.installExtension(context, url) { ok ->
                        Toast.makeText(context, if (ok) "Extension installed" else "Install failed", Toast.LENGTH_SHORT).show()
                        onMutated()
                    }
                },
                onToggleEnabled = { id, enabled ->
                    GeckoEngineAdapter.setExtensionEnabled(context, id, enabled) { onMutated() }
                },
                onOpenOptions = { url ->
                    onCreateTab(url, false)
                    overlay = BrowserOverlay.NONE
                },
                onUninstall = { id ->
                    GeckoEngineAdapter.uninstallExtension(context, id) { onMutated() }
                },
                onOpenAmoStore = {
                    activeTab?.engine?.loadUrl("https://addons.mozilla.org/android/")
                    overlay = BrowserOverlay.NONE
                },
                onDismiss = { overlay = BrowserOverlay.NONE }
            )
            return
        }
        BrowserOverlay.BACKUP -> {
            BackupRestoreScreen(onDismiss = { overlay = BrowserOverlay.SETTINGS })
            return
        }
        BrowserOverlay.SETTINGS -> {
            SettingsScreen(
                onOpenBlocker = { overlay = BrowserOverlay.BLOCKER },
                onOpenExtensions = { overlay = BrowserOverlay.EXTENSIONS },
                onOpenBackup = { overlay = BrowserOverlay.BACKUP },
                onOpenBookmarks = { overlay = BrowserOverlay.BOOKMARKS },
                onOpenProfiles = { overlay = BrowserOverlay.PROFILES },
                onPrivacyChanged = {
                    GeckoEngineAdapter.applyPrivacyConfig(context, PrivacyPrefs.read(context))
                },
                onAppearanceChanged = onMutated,
                onDismiss = { overlay = BrowserOverlay.NONE }
            )
            return
        }
        BrowserOverlay.PROFILES -> {
            ProfilesScreen(
                onProfileSelected = { _ ->
                    onCreateTab(null, false)
                    onMutated()
                },
                onDismiss = { overlay = BrowserOverlay.NONE }
            )
            return
        }
        BrowserOverlay.SEARCH -> {
            SearchOverlay(
                initialQuery = if (isHome) "" else sessionState.url,
                isIncognito = activeTab?.isIncognito ?: false,
                bookmarks = remember(revision) { bookmarkManager.listBookmarks(includeAll = true) },
                history = remember(revision) { historyManager.listHistory(limit = 50) },
                onSubmit = { raw ->
                    val target = normalizeNavigationInput(context, raw)
                    if (target.isNotEmpty()) activeTab?.engine?.loadUrl(target)
                    overlay = BrowserOverlay.NONE
                },
                onDismiss = { overlay = BrowserOverlay.NONE }
            )
            return
        }
        BrowserOverlay.READER -> {
            ReaderModeScreen(
                article = extractedReader ?: ReaderArticle(
                    title = sessionState.title,
                    url = sessionState.url,
                    content = "Loading article..."
                ),
                onDismiss = {
                    GeckoEngineAdapter.clearReaderArticle()
                    overlay = BrowserOverlay.NONE
                }
            )
            return
        }
        BrowserOverlay.CUSTOM_THEME -> {
            CustomThemeEditorScreen(
                onChanged = onMutated,
                onDismiss = { overlay = BrowserOverlay.SETTINGS }
            )
            return
        }
        BrowserOverlay.NONE -> Unit
    }
    }

    @Composable
    fun BrowserToolbar() {
        Surface(
            color = colors.surface,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                fun goHome() {
                    activeTab?.engine?.stop()
                    activeTab?.engine?.loadUrl("about:blank")
                    activeTab?.title = "New Tab"
                    activeTab?.url = ""
                }
                if (showHomeBtn && !homeBtnRight) {
                    IconButton(onClick = { goHome() }, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Rounded.Home, contentDescription = "Home", tint = colors.iconTint)
                    }
                }
                IconButton(
                    onClick = { activeTab?.engine?.goBack() },
                    enabled = sessionState.canGoBack,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.iconTint)
                }
                IconButton(
                    onClick = { activeTab?.engine?.goForward() },
                    enabled = sessionState.canGoForward,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward", tint = colors.iconTint)
                }
                Surface(
                    modifier = Modifier.weight(1f).clickable { overlay = BrowserOverlay.SEARCH },
                    shape = RoundedCornerShape(24.dp),
                    color = colors.addressBarColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { showSiteInfo = true },
                            enabled = !isHome,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    isHome -> Icons.Rounded.Search
                                    sessionState.isSecure -> Icons.Rounded.Lock
                                    else -> Icons.Rounded.Public
                                },
                                contentDescription = "Site info",
                                tint = if (sessionState.isSecure && !isHome) colors.primary else colors.secondaryText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (input.isEmpty()) {
                                Text(text = "Search or type URL", color = colors.secondaryText, fontSize = 14.sp, maxLines = 1)
                            }
                            BasicTextField(
                                value = input,
                                onValueChange = { input = it },
                                singleLine = true,
                                textStyle = TextStyle(color = colors.onSurface, fontSize = 14.sp),
                                cursorBrush = SolidColor(colors.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        val target = normalizeNavigationInput(context, input)
                                        if (target.isNotEmpty()) activeTab?.engine?.loadUrl(target)
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth().focusRequester(addressFocusRequester)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        if (sessionState.isLoading) activeTab?.engine?.stop()
                        else activeTab?.engine?.reload()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = if (sessionState.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                        contentDescription = if (sessionState.isLoading) "Stop" else "Reload",
                        tint = colors.iconTint
                    )
                }
                if (showHomeBtn && homeBtnRight) {
                    IconButton(onClick = { goHome() }, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Rounded.Home, contentDescription = "Home", tint = colors.iconTint)
                    }
                }
                IconButton(onClick = { overlay = BrowserOverlay.MEDIA_CAPTURE }, modifier = Modifier.size(30.dp)) {
                    Icon(imageVector = Icons.Rounded.PlayCircleOutline, contentDescription = "Media Capture", tint = colors.iconTint)
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp).clickable { overlay = BrowserOverlay.TABS }
                ) {
                    Text(
                        text = tabManager.previews().size.toString(),
                        color = colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                    )
                }
                IconButton(onClick = { showOverflowMenu = true }, modifier = Modifier.size(30.dp)) {
                    Icon(imageVector = Icons.Rounded.MoreVert, contentDescription = "Menu", tint = colors.iconTint)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding()
            .imePadding()
    ) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (addressBarAtTop) {
            BrowserToolbar()
        }
        if (showTabStrip) {
            OrbitTabStrip(
                tabs = remember(revision) { tabManager.previews() },
                groups = remember(revision) { tabManager.groups.toList() },
                activeTabId = activeTab?.id,
                onSelectTab = onSelectTab,
                onCloseTab = onCloseTab,
                onNewTab = { onCreateTab(null, activeTab?.isIncognito ?: false) }
            )
        }

        if (showFindBar) {
            FindBar(
                query = findQuery,
                onQueryChange = { q ->
                    findQuery = q
                    if (q.isEmpty()) activeTab?.engine?.clearFindMatches()
                    else activeTab?.engine?.findInPage(q, true)
                },
                onFindNext = { if (findQuery.isNotEmpty()) activeTab?.engine?.findInPage(findQuery, true) },
                onFindPrev = { if (findQuery.isNotEmpty()) activeTab?.engine?.findInPage(findQuery, false) },
                onClose = {
                    showFindBar = false
                    activeTab?.engine?.clearFindMatches()
                }
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val currentTab = activeTab
            if (currentTab != null) {
                key(currentTab.id) {
                    AndroidView(
                        factory = { ctx -> currentTab.engine.initialize(ctx); currentTab.engine.attachView(ctx) },
                        onRelease = { currentTab.engine.detachView() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            if (isHome) {
                val recentHistory = remember(revision, sessionState.url) {
                    historyManager.listHistory(limit = 20)
                }
                OrbitHome(
                    isIncognito = activeTab?.isIncognito ?: false,
                    recentHistory = recentHistory,
                    onOpenUrl = { url -> activeTab?.engine?.loadUrl(url) },
                    onSearchQuery = { query ->
                        val url = normalizeNavigationInput(context, query)
                        if (url.isNotEmpty()) activeTab?.engine?.loadUrl(url)
                    },
                    onFocusAddressBar = { overlay = BrowserOverlay.SEARCH },
                    onOpenBookmarks = { overlay = BrowserOverlay.BOOKMARKS },
                    onOpenHistory = { overlay = BrowserOverlay.HISTORY },
                    onOpenDownloads = { overlay = BrowserOverlay.DOWNLOADS },
                    onOpenIncognito = { onCreateTab(null, true) }
                )
            }
            if (sessionState.isLoading) {
                LinearProgressIndicator(
                    progress = { (sessionState.progress.coerceIn(0, 100)) / 100f },
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                    color = colors.primary
                )
            }
            if (!isHome && (sessionState.isCrashed || sessionState.loadFailed) && !sessionState.isLoading) {
                Column(
                    modifier = Modifier.fillMaxSize().background(colors.background).padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (sessionState.isCrashed) "This tab crashed" else "This page could not be loaded",
                        color = colors.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = formatUrlForDisplay(sessionState.url),
                        color = colors.secondaryText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 6.dp, bottom = 16.dp)
                    )
                    Button(onClick = { activeTab?.engine?.reload() }) {
                        Text("Try again")
                    }
                }
            }
        }

        if (!addressBarAtTop) {
            BrowserToolbar()
        }
    }
    if (overlay != BrowserOverlay.NONE) {
        Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
            OverlayContent()
        }
    }
    }

    if (showOverflowMenu) {
        val currentUrl = sessionState.url
        val hasUrl = currentUrl.startsWith("http")
        val isBookmarked = remember(currentUrl, revision) {
            hasUrl && bookmarkManager.isBookmarked(currentUrl)
        }
        OverflowMenuSheet(
            canGoBack = sessionState.canGoBack,
            canGoForward = sessionState.canGoForward,
            isBookmarked = isBookmarked,
            isDesktopMode = sessionState.isDesktopMode,
            isBlockerActive = blockerMode != BlockerMode.OFF,
            hasUrl = hasUrl,
            onDismiss = { showOverflowMenu = false },
            onBack = { activeTab?.engine?.goBack() },
            onForward = { activeTab?.engine?.goForward() },
            onReload = { activeTab?.engine?.reload() },
            onToggleBookmark = {
                if (hasUrl) {
                    val added = bookmarkManager.toggleBookmark(currentUrl, sessionState.title)
                    Toast.makeText(
                        context,
                        if (added) "Bookmark saved" else "Bookmark removed",
                        Toast.LENGTH_SHORT
                    ).show()
                    onMutated()
                }
            },
            onShare = {
                if (hasUrl) {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, currentUrl)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share link"))
                }
            },
            onNewTab = { onCreateTab(null, false) },
            onNewIncognitoTab = { onCreateTab(null, true) },
            onSwitchProfile = { overlay = BrowserOverlay.PROFILES },
            onCreateShortcut = {
                if (hasUrl) {
                    val sm = context.getSystemService(ShortcutManager::class.java)
                    if (sm != null && sm.isRequestPinShortcutSupported) {
                        val launchIntent = Intent(context, MainActivity::class.java).apply {
                            action = Intent.ACTION_VIEW
                            data = Uri.parse(currentUrl)
                        }
                        val info = ShortcutInfo.Builder(context, "pin_${currentUrl.hashCode()}")
                            .setShortLabel(sessionState.title.ifBlank { formatUrlForDisplay(currentUrl) }.take(24))
                            .setIcon(AndroidIcon.createWithResource(context, com.sekaiorbit.browser.R.mipmap.ic_launcher))
                            .setIntent(launchIntent)
                            .build()
                        sm.requestPinShortcut(info, null)
                    }
                }
            },
            onOpenDownloads = { overlay = BrowserOverlay.DOWNLOADS },
            onOpenBookmarks = { overlay = BrowserOverlay.BOOKMARKS },
            onOpenHistory = { openProtected(ProtectedArea.HISTORY, BrowserOverlay.HISTORY) },
            onOpenMediaCapture = { overlay = BrowserOverlay.MEDIA_CAPTURE },
            onOpenBlocker = { openProtected(ProtectedArea.WEBSITE_BLOCKER, BrowserOverlay.BLOCKER) },
            onToggleDesktopMode = { activeTab?.engine?.setDesktopMode(!sessionState.isDesktopMode) },
            onOpenGrabber = { overlay = BrowserOverlay.GRABBER },
            onOpenExtensions = { openProtected(ProtectedArea.EXTENSIONS, BrowserOverlay.EXTENSIONS) },
            onOpenReaderMode = {
                GeckoEngineAdapter.requestReaderExtraction()
                overlay = BrowserOverlay.READER
            },
            onOpenFindInPage = { showFindBar = true },
            onTranslatePage = {
                if (hasUrl) {
                    activeTab?.engine?.loadUrl(TranslationManager.buildTranslateUrl(currentUrl))
                }
            },
            onOpenCookiesControl = { showCookiesControl = true },
            onOpenSettings = { overlay = BrowserOverlay.SETTINGS },
            onOpenCustomize = { overlay = BrowserOverlay.CUSTOM_THEME },
            onExitBrowser = { (context as? android.app.Activity)?.finish() }
        )
    }

    if (showCookiesControl && !isHome) {
        CookiesControlSheet(url = sessionState.url, onDismiss = { showCookiesControl = false })
    }

    pendingGate?.let { (area, target) ->
        ParentalGateDialog(
            areaLabel = area.label,
            onUnlocked = {
                pendingGate = null
                overlay = target
            },
            onDismiss = { pendingGate = null }
        )
    }

    contextHit?.let { hit ->
        ContextMenuSheet(
            hit = hit,
            onOpenNewTab = { url -> onCreateTab(url, activeTab?.isIncognito ?: false) },
            onOpenIncognitoTab = { url -> onCreateTab(url, true) },
            onCopyUrl = { url ->
                copyToClipboard(context, url)
                Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
            },
            onShareUrl = { url ->
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, url)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share link"))
            },
            onDownloadUrl = { url ->
                val safe = UrlSafety.sanitizeLink(url)
                if (safe != null) {
                    downloadManager.enqueue(url = safe, mimeType = "image/*")
                    Toast.makeText(context, "Downloading image...", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { GeckoEngineAdapter.dismissContextHit() }
        )
    }

    if (showSiteInfo && !isHome) {
        val currentHost = com.sekaiorbit.browser.util.extractHost(sessionState.url)
        val allowlisted = remember(revision, sessionState.url) {
            currentHost in blockerManager.listAllowlisted()
        }
        SiteInfoSheet(
            url = sessionState.url,
            isSecure = sessionState.isSecure,
            isSiteAllowlisted = allowlisted,
            onToggleSiteBlocker = {
                blockerManager.toggleAllowlist(sessionState.url)
                GeckoEngineAdapter.pushBlockerConfig(blockerManager)
                onMutated()
            },
            onClearSiteData = {
                activeTab?.engine?.clearData()
                Toast.makeText(context, "Site data cleared", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showSiteInfo = false }
        )
    }

    activePrompt?.let { prompt ->
        when (prompt) {
            is EnginePromptRequest.Alert -> {
                AlertDialog(
                    onDismissRequest = prompt.onDismiss,
                    title = { Text(prompt.title.ifBlank { "Page says" }) },
                    text = { Text(prompt.message) },
                    confirmButton = { TextButton(onClick = prompt.onDismiss) { Text("OK") } }
                )
            }
            is EnginePromptRequest.Confirm -> {
                AlertDialog(
                    onDismissRequest = prompt.onCancel,
                    title = { Text(prompt.title.ifBlank { "Confirm" }) },
                    text = { Text(prompt.message) },
                    confirmButton = { TextButton(onClick = prompt.onConfirm) { Text("OK") } },
                    dismissButton = { TextButton(onClick = prompt.onCancel) { Text("Cancel") } }
                )
            }
            is EnginePromptRequest.TextInput -> {
                var value by remember(prompt) { mutableStateOf(prompt.defaultValue) }
                AlertDialog(
                    onDismissRequest = prompt.onCancel,
                    title = { Text(prompt.title.ifBlank { "Input" }) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (prompt.message.isNotBlank()) Text(prompt.message)
                            OutlinedTextField(value = value, onValueChange = { value = it }, singleLine = true)
                        }
                    },
                    confirmButton = { TextButton(onClick = { prompt.onSubmit(value) }) { Text("OK") } },
                    dismissButton = { TextButton(onClick = prompt.onCancel) { Text("Cancel") } }
                )
            }
            is EnginePromptRequest.ContentPermission -> {
                AlertDialog(
                    onDismissRequest = prompt.onDeny,
                    title = { Text("Allow ${prompt.permissionName}?") },
                    text = { Text(prompt.origin.ifBlank { "This site" } + " is requesting ${prompt.permissionName.lowercase()} access.") },
                    confirmButton = { TextButton(onClick = prompt.onAllow) { Text("Allow") } },
                    dismissButton = { TextButton(onClick = prompt.onDeny) { Text("Deny") } }
                )
            }
        }
    }

    downloadReq?.let { req ->
        AlertDialog(
            onDismissRequest = { activeTab?.engine?.dismissDownloadRequest() },
            title = { Text("Download file?") },
            text = { Text("${req.fileName}\n${formatUrlForDisplay(req.url)}") },
            confirmButton = {
                TextButton(onClick = {
                    downloadManager.enqueue(
                        url = req.url,
                        fileName = req.fileName,
                        mimeType = req.mimeType ?: "application/octet-stream"
                    )
                    activeTab?.engine?.dismissDownloadRequest()
                    Toast.makeText(context, "Downloading ${req.fileName}", Toast.LENGTH_SHORT).show()
                }) { Text("Download") }
            },
            dismissButton = {
                TextButton(onClick = { activeTab?.engine?.dismissDownloadRequest() }) { Text("Cancel") }
            }
        )
    }

    extInstallPrompt?.let { prompt ->
        var allowPrivate by remember(prompt) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = prompt.onCancel,
            title = { Text("Install ${prompt.name}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (prompt.permissions.isNotEmpty()) {
                        Text("Permissions:\n• " + prompt.permissions.joinToString("\n• "))
                    }
                    if (prompt.origins.isNotEmpty()) {
                        Text("Sites:\n• " + prompt.origins.take(5).joinToString("\n• "))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { allowPrivate = !allowPrivate }
                    ) {
                        androidx.compose.material3.Checkbox(
                            checked = allowPrivate,
                            onCheckedChange = { allowPrivate = it }
                        )
                        Text("Allow in Incognito tabs")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { prompt.onConfirm(allowPrivate) }) { Text("Install") }
            },
            dismissButton = {
                TextButton(onClick = prompt.onCancel) { Text("Cancel") }
            }
        )
    }
}

internal fun normalizeNavigationInput(context: android.content.Context, raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    if (UrlSafety.hasBlockedScheme(trimmed)) return ""
    if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
        return trimmed
    }
    if (!trimmed.contains(' ') && trimmed.contains('.')) {
        return "https://$trimmed"
    }
    return SearchEngineStore.buildSearchUrl(context, trimmed)
}
