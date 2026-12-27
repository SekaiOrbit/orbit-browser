package com.sekaiorbit.browser.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon as AndroidIcon
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.sekaiorbit.browser.R
import com.sekaiorbit.browser.data.AdmDownloadManager
import com.sekaiorbit.browser.data.BackupRepository
import com.sekaiorbit.browser.data.BrowserSettings
import com.sekaiorbit.browser.data.BrowserStorage
import com.sekaiorbit.browser.data.DohProvider
import com.sekaiorbit.browser.engine.EnginePrivacyPolicy
import com.sekaiorbit.browser.engine.EngineSitePermissionPolicy
import com.sekaiorbit.browser.data.DownloadRepository
import com.sekaiorbit.browser.data.SiteCookiePolicy
import com.sekaiorbit.browser.data.ThemeMode
import com.sekaiorbit.browser.data.WebGrabberRepository
import com.sekaiorbit.browser.data.WebsiteBlockerRepository
import com.sekaiorbit.browser.engine.CapturedMediaKind
import com.sekaiorbit.browser.engine.EngineAdapter
import com.sekaiorbit.browser.engine.EngineDownloadRequest
import com.sekaiorbit.browser.engine.EnginePromptRequest
import com.sekaiorbit.browser.engine.EngineTab
import com.sekaiorbit.browser.security.UrlInputResolver
import com.sekaiorbit.browser.ui.theme.OrbitBrowserTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private enum class ActiveSheet {
    TABS,
    MENU,
    BOOKMARKS,
    HISTORY,
    DOWNLOADS,
    MEDIA_CAPTURE,
    GRABBER,
    SITE_INFO,
}

private enum class DownloadsSheetTab {
    ADM,
    SYSTEM,
}

private data class OmnibarSuggestion(
    val url: String,
    val title: String,
)

/**
 * Root Compose UI for Orbit Browser.
 * Provides Material You styling, wider pill omnibar with suggestions,
 * grid tabs with undo snackbar, overflow action sheet, and fullscreen support.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserApp(
    engineAdapter: EngineAdapter,
    downloadRepository: DownloadRepository,
    admDownloadManager: AdmDownloadManager,
    browserStorage: BrowserStorage,
    websiteBlockerRepository: WebsiteBlockerRepository,
    backupRepository: BackupRepository,
    onEnterPip: () -> Unit = {},
    onRequestAppUnlock: (onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit = { onSuccess, _ ->
        onSuccess()
    },
) {
    val pageState by engineAdapter.pageState.collectAsState()
    val tabsState by engineAdapter.tabsState.collectAsState()
    val tabThumbnails by engineAdapter.tabThumbnails.collectAsState()
    val mediaState by engineAdapter.mediaState.collectAsState()
    val capturedMedia by engineAdapter.capturedMedia.collectAsState()
    val activePrompt by engineAdapter.activePrompt.collectAsState()
    val downloadRequest by engineAdapter.downloadRequest.collectAsState()
    val contextMenuRequest by engineAdapter.contextMenuRequest.collectAsState()
    val findResult by engineAdapter.findResult.collectAsState()
    val readerArticle by engineAdapter.readerArticle.collectAsState()
    val installedExtensions by engineAdapter.installedExtensions.collectAsState()
    val extensionInstallPrompt by engineAdapter.extensionInstallPrompt.collectAsState()
    val extensionActions by engineAdapter.extensionActions.collectAsState()
    val extensionPopupTitle by engineAdapter.extensionPopupTitle.collectAsState()
    val downloads by downloadRepository.downloads.collectAsState()
    val admTasks by admDownloadManager.tasks.collectAsState()
    val admConfig by admDownloadManager.config.collectAsState()
    val bookmarks by browserStorage.bookmarks.collectAsState()
    val bookmarkFolders by browserStorage.bookmarkFolders.collectAsState()
    val siteCookiePolicies by browserStorage.siteCookiePolicies.collectAsState()
    val history by browserStorage.history.collectAsState()
    val settings by browserStorage.settings.collectAsState()
    val shortcuts by browserStorage.shortcuts.collectAsState()
    val profile by browserStorage.profile.collectAsState()
    val backupSettings by browserStorage.backupSettings.collectAsState()
    val blockerState by websiteBlockerRepository.state.collectAsState()
    val grabberRepository = remember { WebGrabberRepository() }
    val grabberState by grabberRepository.state.collectAsState()
    androidx.compose.runtime.DisposableEffect(grabberRepository) {
        onDispose { grabberRepository.stopScan() }
    }

    val focusManager = LocalFocusManager.current
    val view = LocalView.current
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val urlFocusRequester = remember { FocusRequester() }

    val displayHost = remember(pageState.currentUrl) {
        if (pageState.currentUrl == "about:blank") {
            ""
        } else {
            Uri.parse(pageState.currentUrl).host?.takeIf { it.isNotBlank() } ?: pageState.currentUrl
        }
    }

    var addressText by remember { mutableStateOf(displayHost) }
    var isAddressFocused by remember { mutableStateOf(false) }
    var focusSearchRequested by remember { mutableStateOf(false) }
    var tabSlideDirection by remember { mutableIntStateOf(1) }
    var activeSheet by remember { mutableStateOf<ActiveSheet?>(null) }
    var downloadsSheetTab by remember { mutableStateOf(DownloadsSheetTab.ADM) }
    var showTabsScreen by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var initialSettingsPage by remember { mutableStateOf(SettingsPage.HUB) }
    var showClearDataConfirm by remember { mutableStateOf(false) }
    var showCloseAllTabsConfirm by remember { mutableStateOf(false) }
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var isUnlocked by remember { mutableStateOf(!browserStorage.settings.value.appLockEnabled) }
    var appLockError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (settings.appLockEnabled && !isUnlocked) {
            onRequestAppUnlock(
                {
                    isUnlocked = true
                    appLockError = null
                },
                { error ->
                    appLockError = error
                },
            )
        }
    }

    LaunchedEffect(pageState.currentUrl, isAddressFocused) {
        addressText = if (isAddressFocused) {
            if (pageState.currentUrl == "about:blank") "" else pageState.currentUrl
        } else {
            displayHost
        }
    }

    LaunchedEffect(pageState.isLoading, pageState.currentUrl, pageState.isPrivate) {
        if (!pageState.isLoading &&
            !pageState.isPrivate &&
            pageState.currentUrl.isNotBlank() &&
            pageState.currentUrl != "about:blank"
        ) {
            browserStorage.recordHistory(pageState.currentUrl, pageState.title)
        }
    }

    LaunchedEffect(blockerState.enabled, blockerState.activeBlockedDomains) {
        engineAdapter.setDomainBlocklist(
            enabled = blockerState.enabled,
            blockedDomains = blockerState.activeBlockedDomains,
        )
    }

    LaunchedEffect(pageState.isFullScreen) {
        val window = view.context.findActivity()?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        if (pageState.isFullScreen) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(Unit) {
        browserStorage.updateProfile { it.copy(lastActiveMs = System.currentTimeMillis()) }
        while (true) {
            kotlinx.coroutines.delay(60_000L)
            browserStorage.updateProfile {
                it.copy(
                    activeMinutes = it.activeMinutes + 1L,
                    lastActiveMs = System.currentTimeMillis(),
                )
            }
        }
    }

    LaunchedEffect(settings.blockScreenshots, pageState.isPrivate) {
        val window = view.context.findActivity()?.window ?: return@LaunchedEffect
        if (settings.blockScreenshots || pageState.isPrivate) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    LaunchedEffect(settings.keepScreenOnDownloads, activeSheet) {
        val window = view.context.findActivity()?.window ?: return@LaunchedEffect
        if (settings.keepScreenOnDownloads && activeSheet == ActiveSheet.DOWNLOADS) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(
        downloadRequest,
        settings.quickDownload,
        settings.downloadWifiOnly,
        settings.categorizeDownloads,
    ) {
        val req = downloadRequest
        if (req != null && settings.quickDownload) {
            downloadRepository.enqueueDownload(
                url = req.url,
                fileName = req.fileName,
                mimeType = req.mimeType,
                wifiOnly = settings.downloadWifiOnly,
                categorize = settings.categorizeDownloads,
            )
            engineAdapter.clearDownloadRequest()
            snackbarHostState.showSnackbar("Downloading ${req.fileName}")
        }
    }

    BackHandler(enabled = pageState.isFullScreen || pageState.canGoBack) {
        if (pageState.isFullScreen) {
            engineAdapter.exitFullScreen()
        } else {
            engineAdapter.goBack()
        }
    }

    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val suggestions = remember(isAddressFocused, addressText, bookmarks, history, pageState.isPrivate) {
        if (!isAddressFocused || addressText.isBlank()) {
            emptyList()
        } else {
            val query = addressText.trim()
            val historyEntries = if (pageState.isPrivate) emptyList() else history
            (bookmarks.map { OmnibarSuggestion(it.url, it.title) } +
                historyEntries.map { OmnibarSuggestion(it.url, it.title) })
                .distinctBy { it.url }
                .filter {
                    it.url.contains(query, ignoreCase = true) ||
                        it.title.contains(query, ignoreCase = true)
                }
                .take(5)
        }
    }

    val closeTabWithUndo: (EngineTab) -> Unit = { tab ->
        val closedUrl = tab.state.currentUrl
        engineAdapter.closeTab(tab.id)
        if (!tab.isPrivate) {
            coroutineScope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = "Tab closed",
                    actionLabel = if (closedUrl.isNotBlank()) "Undo" else null,
                    duration = SnackbarDuration.Short,
                )
                if (result == SnackbarResult.ActionPerformed && closedUrl.isNotBlank()) {
                    engineAdapter.newTab(closedUrl)
                }
            }
        }
    }

    OrbitBrowserTheme(
        darkTheme = darkTheme,
        dynamicColor = settings.dynamicColor,
        amoledDark = settings.amoledDark,
        colorPalette = settings.colorPalette,
        accentColorIndex = settings.accentColorIndex,
        surfaceIntensity = settings.surfaceIntensity,
        useCustomTheme = settings.useCustomTheme,
        customLightPrimaryHex = settings.customLightPrimaryHex,
        customLightSurfaceHex = settings.customLightSurfaceHex,
        customDarkPrimaryHex = settings.customDarkPrimaryHex,
        customDarkSurfaceHex = settings.customDarkSurfaceHex,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (settings.appLockEnabled && !isUnlocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = "Orbit Browser Locked",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            text = appLockError ?: "Authenticate to unlock your browsing session.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (appLockError != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        FilledTonalButton(
                            onClick = {
                                appLockError = null
                                onRequestAppUnlock(
                                    {
                                        isUnlocked = true
                                        appLockError = null
                                    },
                                    { error ->
                                        appLockError = error
                                    },
                                )
                            },
                        ) {
                            Text("Unlock with Biometrics / PIN")
                        }
                    }
                }
            } else {
            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0),
                modifier = if (pageState.isFullScreen) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .imePadding()
                },
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    val isHomePage = pageState.currentUrl.isBlank() || pageState.currentUrl == "about:blank"
                    val showToolbar = !pageState.isFullScreen && (!isHomePage || isAddressFocused || focusSearchRequested)

                    LaunchedEffect(focusSearchRequested, showToolbar) {
                        if (focusSearchRequested && showToolbar) {
                            urlFocusRequester.requestFocus()
                            focusSearchRequested = false
                        }
                    }

                    val renderToolbar: @Composable () -> Unit = {
                        Box(
                            modifier = if (!settings.toolbarAtBottom && !pageState.isFullScreen) {
                                Modifier.statusBarsPadding()
                            } else {
                                Modifier
                            },
                        ) {
                            BrowserTopBar(
                            addressText = addressText,
                            displayHost = displayHost,
                            isFocused = isAddressFocused,
                            tabSlideDirection = tabSlideDirection,
                            isSecure = pageState.isSecure,
                            isPrivate = pageState.isPrivate,
                            isLoading = pageState.isLoading,
                            showPipButton = mediaState.isActive || pageState.isFullScreen,
                            compactToolbar = settings.compactToolbar,
                            toolbarAtBottom = settings.toolbarAtBottom,
                            incognitoKeyboard = settings.incognitoKeyboard,
                            tabCount = tabsState.tabs.size,
                            urlFocusRequester = urlFocusRequester,
                            onHomeClick = {
                                focusManager.clearFocus()
                                engineAdapter.loadUrl("about:blank")
                            },
                            onAddressChange = { addressText = it },
                            onFocusChange = { isAddressFocused = it },
                            onSubmitAddress = {
                                val resolvedUrl = resolveOmnibarInput(
                                    addressText,
                                    settings,
                                )
                                addressText = resolvedUrl
                                engineAdapter.loadUrl(resolvedUrl)
                                focusManager.clearFocus()
                            },
                            onSwipeTab = { direction ->
                                val tabs = tabsState.tabs
                                if (tabs.size > 1) {
                                    val idx = tabs.indexOfFirst { it.id == tabsState.activeTabId }
                                        .coerceAtLeast(0)
                                    val nextIdx = (idx + direction + tabs.size) % tabs.size
                                    tabSlideDirection = direction
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    engineAdapter.selectTab(tabs[nextIdx].id)
                                }
                            },
                            onSwipeOpenTabs = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                focusManager.clearFocus()
                                engineAdapter.captureActiveTabThumbnail()
                                showTabsScreen = true
                            },
                            onReload = { engineAdapter.reload() },
                            onStop = { engineAdapter.stop() },
                            onOpenTabs = {
                                focusManager.clearFocus()
                                engineAdapter.captureActiveTabThumbnail()
                                showTabsScreen = true
                            },
                            onNewTab = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                focusManager.clearFocus()
                                engineAdapter.newTab(settings.homePageUrl)
                            },
                            onEnterPip = onEnterPip,
                            onOpenSiteInfo = { activeSheet = ActiveSheet.SITE_INFO },
                            onOpenMenu = {
                                focusManager.clearFocus()
                                activeSheet = ActiveSheet.MENU
                            },
                        )
                        }
                    }

                    val renderProgress: @Composable () -> Unit = {
                        WavyProgressBar(
                            isLoading = pageState.isLoading,
                            progress = pageState.progress / 100f,
                        )
                    }

                    val clipboardText = if (isAddressFocused) {
                        clipboardManager.getText()?.text?.trim()?.takeIf { it.isNotBlank() }
                    } else {
                        null
                    }

                    val renderSuggestions: @Composable () -> Unit = {
                        if (isAddressFocused && (clipboardText != null || suggestions.isNotEmpty())) {
                            OmnibarSuggestionsCard(
                                clipboardText = clipboardText,
                                suggestions = suggestions,
                                onPasteAndGo = { raw ->
                                    val resolved = resolveOmnibarInput(
                                        raw,
                                        settings,
                                    )
                                    engineAdapter.loadUrl(resolved)
                                    focusManager.clearFocus()
                                },
                                onSelect = { url ->
                                    engineAdapter.loadUrl(url)
                                    focusManager.clearFocus()
                                },
                            )
                        }
                    }

                    val renderTabStrip: @Composable () -> Unit = {
                        if (settings.showTabStrip && !pageState.isFullScreen && !isHomePage) {
                            BrowserTabStrip(
                                tabs = tabsState.tabs,
                                activeTabId = tabsState.activeTabId,
                                onSelectTab = { id -> engineAdapter.selectTab(id) },
                                onCloseTab = { id -> engineAdapter.closeTab(id) },
                                onNewTab = { engineAdapter.newTab(settings.homePageUrl) },
                            )
                        }
                    }

                    if (showToolbar && !settings.toolbarAtBottom) {
                        renderToolbar()
                        renderTabStrip()
                        renderProgress()
                        if (showFindBar) {
                            FindInPageBar(
                                query = findQuery,
                                result = findResult,
                                onQueryChange = { q ->
                                    findQuery = q
                                    engineAdapter.findInPage(q)
                                },
                                onPrevious = { engineAdapter.findPrevious() },
                                onNext = { engineAdapter.findNext() },
                                onClose = {
                                    showFindBar = false
                                    findQuery = ""
                                    engineAdapter.clearFindInPage()
                                },
                            )
                        }
                        renderSuggestions()
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f)
                            .then(
                                if (!isHomePage && !pageState.isFullScreen && (!showToolbar || settings.toolbarAtBottom)) {
                                    Modifier.statusBarsPadding()
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { context -> engineAdapter.createView(context) },
                        )

                        if (isHomePage) {
                            HomePage(
                                settings = settings,
                                shortcuts = shortcuts,
                                bookmarks = bookmarks,
                                tabCount = tabsState.tabs.size,
                                onSearchTap = { focusSearchRequested = true },
                                onOpenBookmarks = { activeSheet = ActiveSheet.BOOKMARKS },
                                onOpenHistory = { activeSheet = ActiveSheet.HISTORY },
                                onOpenDownloads = { activeSheet = ActiveSheet.DOWNLOADS },
                                onOpenTabs = {
                                    engineAdapter.captureActiveTabThumbnail()
                                    showTabsScreen = true
                                },
                                onOpenMenu = { activeSheet = ActiveSheet.MENU },
                                onOpenPrivateTab = {
                                    engineAdapter.newTab("about:blank", isPrivate = true)
                                },
                                onOpenSettings = {
                                    initialSettingsPage = SettingsPage.HUB
                                    showSettingsScreen = true
                                },
                                onOpenHomepageSettings = {
                                    initialSettingsPage = SettingsPage.HOMEPAGE
                                    showSettingsScreen = true
                                },
                                onAddShortcut = { title, url ->
                                    browserStorage.addShortcut(title, url)
                                },
                                onRemoveShortcut = { id ->
                                    browserStorage.removeShortcut(id)
                                },
                                onOpenUrl = { url -> engineAdapter.loadUrl(url) },
                            )
                        } else if (pageState.isCrashed) {
                            TabCrashedOverlay(
                                onReloadTab = { engineAdapter.reload() },
                                onViewCrashLogs = {
                                    initialSettingsPage = SettingsPage.LOGS
                                    showSettingsScreen = true
                                },
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                            )
                        } else if (pageState.loadError != null) {
                            PageErrorOverlay(
                                isCrashed = false,
                                errorMessage = pageState.loadError,
                                onReload = { engineAdapter.reload() },
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                            )
                        }
                    }

                    if (showToolbar && settings.toolbarAtBottom) {
                        renderSuggestions()
                        if (showFindBar) {
                            FindInPageBar(
                                query = findQuery,
                                result = findResult,
                                onQueryChange = { q ->
                                    findQuery = q
                                    engineAdapter.findInPage(q)
                                },
                                onPrevious = { engineAdapter.findPrevious() },
                                onNext = { engineAdapter.findNext() },
                                onClose = {
                                    showFindBar = false
                                    findQuery = ""
                                    engineAdapter.clearFindInPage()
                                },
                            )
                        }
                        renderProgress()
                        renderTabStrip()
                        renderToolbar()
                    }
                }
            }

            activeSheet?.let { sheet ->
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { activeSheet = null },
                    sheetState = sheetState,
                ) {
                    when (sheet) {
                        ActiveSheet.TABS -> Unit

                        ActiveSheet.MENU -> {
                            val isBookmarked = bookmarks.any { it.url == pageState.currentUrl }
                            OverflowMenuSheetContent(
                                currentUrl = pageState.currentUrl,
                                canGoBack = pageState.canGoBack,
                                canGoForward = pageState.canGoForward,
                                isLoading = pageState.isLoading,
                                isBookmarked = isBookmarked,
                                stripTrackingParams = settings.stripTrackingParams,
                                profile = profile,
                                autoBackupEnabled = backupSettings.autoBackupEnabled,
                                vpnProxyEnabled = settings.proxyEnabled,
                                dataSaverEnabled = settings.dataSaver,
                                trackerBlockingEnabled = settings.trackerBlocking,
                                darkThemeEnabled = darkTheme,
                                bookmarksCount = bookmarks.size,
                                historyCount = history.size,
                                downloadsCount = downloads.size,
                                capturedMediaCount = capturedMedia.size,
                                installedExtensions = installedExtensions,
                                extensionActions = extensionActions,
                                onOpenExtensionPopup = { id ->
                                    activeSheet = null
                                    engineAdapter.openExtensionPopup(id)
                                },
                                onBack = {
                                    engineAdapter.goBack()
                                    activeSheet = null
                                },
                                onForward = {
                                    engineAdapter.goForward()
                                    activeSheet = null
                                },
                                onReload = {
                                    engineAdapter.reload()
                                    activeSheet = null
                                },
                                onStop = {
                                    engineAdapter.stop()
                                    activeSheet = null
                                },
                                onToggleBookmark = {
                                    browserStorage.toggleBookmark(
                                        pageState.currentUrl,
                                        pageState.title,
                                    )
                                    activeSheet = null
                                },
                                onToggleVpnProxy = {
                                    activeSheet = null
                                    initialSettingsPage = SettingsPage.VPN_PROXY
                                    showSettingsScreen = true
                                },
                                onToggleDataSaver = {
                                    browserStorage.updateSettings { it.copy(dataSaver = !it.dataSaver) }
                                    val updated = browserStorage.settings.value
                                    engineAdapter.applyDataSaverSettings(
                                        dataSaver = updated.dataSaver,
                                        disableImages = updated.disableImages,
                                        disableAutoplay = updated.disableAutoplay,
                                    )
                                },
                                onToggleTrackerBlocking = {
                                    browserStorage.updateSettings { it.copy(trackerBlocking = !it.trackerBlocking) }
                                    val updated = browserStorage.settings.value
                                    engineAdapter.applyAdvancedSettings(
                                        httpsOnly = updated.httpsOnly,
                                        trackerBlocking = updated.trackerBlocking,
                                        javaScriptEnabled = updated.javaScriptEnabled,
                                        desktopMode = updated.desktopMode,
                                    )
                                },
                                onToggleDarkTheme = {
                                    val nextTheme = if (darkTheme) ThemeMode.LIGHT else ThemeMode.DARK
                                    browserStorage.updateSettings { it.copy(themeMode = nextTheme) }
                                },
                                onOpenFindInPage = {
                                    activeSheet = null
                                    showFindBar = true
                                },
                                onOpenReaderMode = {
                                    activeSheet = null
                                    engineAdapter.extractReaderArticle()
                                },
                                onOpenTranslate = {
                                    activeSheet = null
                                    initialSettingsPage = SettingsPage.TRANSLATIONS
                                    showSettingsScreen = true
                                },
                                onPrintPage = {
                                    activeSheet = null
                                    engineAdapter.printCurrentPage(context)
                                },
                                onCopyCleanLink = {
                                    val cleanUrl = UrlInputResolver.stripTrackingParams(pageState.currentUrl)
                                    clipboardManager.setText(AnnotatedString(cleanUrl))
                                    activeSheet = null
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Clean link copied")
                                    }
                                },
                                onAddToHomeScreen = {
                                    activeSheet = null
                                    val feedback = pinWebShortcut(
                                        context = context,
                                        title = pageState.title,
                                        url = pageState.currentUrl,
                                    )
                                    if (feedback != null) {
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(feedback)
                                        }
                                    }
                                },
                                onOpenBookmarks = { activeSheet = ActiveSheet.BOOKMARKS },
                                onOpenHistory = { activeSheet = ActiveSheet.HISTORY },
                                onOpenDownloads = { activeSheet = ActiveSheet.DOWNLOADS },
                                onOpenMediaCapture = { activeSheet = ActiveSheet.MEDIA_CAPTURE },
                                onOpenGrabber = { activeSheet = ActiveSheet.GRABBER },
                                onOpenExtensions = {
                                    activeSheet = null
                                    initialSettingsPage = SettingsPage.EXTENSIONS
                                    showSettingsScreen = true
                                },
                                onOpenPrivateTab = {
                                    activeSheet = null
                                    engineAdapter.newTab("about:blank", isPrivate = true)
                                },
                                onOpenAppearance = {
                                    activeSheet = null
                                    initialSettingsPage = SettingsPage.LOOK_AND_FEEL
                                    showSettingsScreen = true
                                },
                                onOpenBackupRestore = {
                                    activeSheet = null
                                    initialSettingsPage = SettingsPage.BACKUP_RESTORE
                                    showSettingsScreen = true
                                },
                                onOpenShields = {
                                    activeSheet = null
                                    initialSettingsPage = SettingsPage.ADBLOCK
                                    showSettingsScreen = true
                                },
                                onClearBrowsingData = {
                                    showClearDataConfirm = true
                                },
                                onOpenSettings = {
                                    activeSheet = null
                                    initialSettingsPage = SettingsPage.HUB
                                    showSettingsScreen = true
                                },
                            )
                        }

                        ActiveSheet.BOOKMARKS -> BookmarksSheetContent(
                            bookmarks = bookmarks,
                            folders = bookmarkFolders,
                            onOpenUrl = { url ->
                                engineAdapter.loadUrl(url)
                                activeSheet = null
                            },
                            onRemoveBookmark = { url ->
                                browserStorage.removeBookmark(url)
                            },
                            onCreateFolder = { name ->
                                browserStorage.addBookmarkFolder(name)
                            },
                            onDeleteFolder = { folderId ->
                                browserStorage.deleteBookmarkFolder(folderId)
                            },
                            onMoveToFolder = { url, folderId ->
                                browserStorage.moveBookmarkToFolder(url, folderId)
                            },
                            onExportHtml = { uri ->
                                val html = browserStorage.exportBookmarksHtml()
                                coroutineScope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        runCatching {
                                            context.contentResolver.openOutputStream(uri)?.use { stream ->
                                                stream.write(html.toByteArray(Charsets.UTF_8))
                                            } ?: error("Cannot open destination")
                                        }
                                    }
                                    snackbarHostState.showSnackbar(
                                        if (result.isSuccess) {
                                            "Bookmarks exported"
                                        } else {
                                            "Failed to export bookmarks"
                                        },
                                    )
                                }
                            },
                            onImportHtml = { uri ->
                                coroutineScope.launch {
                                    val html = withContext(Dispatchers.IO) {
                                        runCatching {
                                            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                                                it.readText()
                                            } ?: error("Cannot read file")
                                        }
                                    }.getOrNull()
                                    if (html == null) {
                                        snackbarHostState.showSnackbar("Failed to import bookmarks")
                                    } else {
                                        val count = browserStorage.importBookmarksHtml(html)
                                        snackbarHostState.showSnackbar(
                                            if (count > 0) {
                                                "Imported $count bookmark(s)"
                                            } else {
                                                "No new bookmarks imported"
                                            },
                                        )
                                    }
                                }
                            },
                        )

                        ActiveSheet.HISTORY -> HistorySheetContent(
                            history = history,
                            onOpenUrl = { url ->
                                engineAdapter.loadUrl(url)
                                activeSheet = null
                            },
                            onClearHistory = {
                                browserStorage.clearHistory()
                            },
                        )

                        ActiveSheet.DOWNLOADS -> Column(modifier = Modifier.fillMaxWidth()) {
                            TabRow(
                                selectedTabIndex = downloadsSheetTab.ordinal,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                            ) {
                                Tab(
                                    selected = downloadsSheetTab == DownloadsSheetTab.ADM,
                                    onClick = { downloadsSheetTab = DownloadsSheetTab.ADM },
                                    text = { Text("ADM Queue (${admTasks.size})") },
                                )
                                Tab(
                                    selected = downloadsSheetTab == DownloadsSheetTab.SYSTEM,
                                    onClick = { downloadsSheetTab = DownloadsSheetTab.SYSTEM },
                                    text = { Text("System Downloads (${downloads.size})") },
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            when (downloadsSheetTab) {
                                DownloadsSheetTab.ADM -> AdmSheetContent(
                                    tasks = admTasks,
                                    config = admConfig,
                                    onUpdateConfig = { transform ->
                                        admDownloadManager.updateConfig(transform)
                                    },
                                    onAddUrl = { url, threads, startPaused, delayMinutes ->
                                        admDownloadManager.enqueue(
                                            url = url,
                                            threads = threads,
                                            startPaused = startPaused,
                                            scheduledDelayMinutes = delayMinutes,
                                        )
                                    },
                                    onPause = { id -> admDownloadManager.pause(id) },
                                    onResume = { id -> admDownloadManager.resume(id) },
                                    onCancel = { id -> admDownloadManager.cancel(id) },
                                    onRemove = { id -> admDownloadManager.remove(id) },
                                    onOpen = { id -> admDownloadManager.openTask(id) },
                                    onPickFolder = { uri ->
                                        runCatching {
                                            context.contentResolver.takePersistableUriPermission(
                                                uri,
                                                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                                            )
                                        }
                                        admDownloadManager.updateConfig {
                                            it.copy(customFolderUri = uri.toString())
                                        }
                                    },
                                )

                                DownloadsSheetTab.SYSTEM -> DownloadsSheetContent(
                                    downloads = downloads,
                                    onOpenDownload = { entry ->
                                        downloadRepository.openDownloadedFile(entry)
                                    },
                                )
                            }
                        }

                        ActiveSheet.MEDIA_CAPTURE -> MediaCaptureSheetContent(
                            items = capturedMedia,
                            onDownloadAdm = { item ->
                                admDownloadManager.enqueue(
                                    url = item.url,
                                    mimeType = item.mimeType,
                                )
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Added to ADM")
                                }
                            },
                            onOpenInPlayer = { item ->
                                val mimeOrWildcard = item.mimeType.takeIf { it.isNotBlank() }
                                    ?: when (item.kind) {
                                        CapturedMediaKind.VIDEO,
                                        CapturedMediaKind.STREAM -> "video/*"
                                        CapturedMediaKind.AUDIO -> "audio/*"
                                        CapturedMediaKind.SUBTITLE -> "text/*"
                                    }
                                val intent = Intent(Intent.ACTION_VIEW).setDataAndType(
                                    Uri.parse(item.url),
                                    mimeOrWildcard,
                                )
                                try {
                                    context.startActivity(intent)
                                } catch (_: ActivityNotFoundException) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("No external player found")
                                    }
                                }
                            },
                            onClear = {
                                engineAdapter.clearCapturedMedia()
                            },
                        )

                        ActiveSheet.GRABBER -> WebGrabberSheetContent(
                            initialUrl = pageState.currentUrl,
                            state = grabberState,
                            onScan = { url, depth ->
                                grabberRepository.scan(url, depth)
                            },
                            onStop = {
                                grabberRepository.stopScan()
                            },
                            onDownloadItems = { items, startPaused ->
                                items.forEach { item ->
                                    admDownloadManager.enqueue(
                                        url = item.url,
                                        fileName = item.fileName,
                                        startPaused = startPaused,
                                    )
                                }
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Queued ${items.size} items in ADM")
                                }
                            },
                            onOpenUrl = { url ->
                                engineAdapter.loadUrl(url)
                                activeSheet = null
                            },
                        )

                        ActiveSheet.SITE_INFO -> {
                            val normalizedHost = BrowserStorage.normalizeSiteHost(pageState.currentUrl)
                            val currentCookiePolicy = siteCookiePolicies[normalizedHost]
                                ?: SiteCookiePolicy.DEFAULT
                            SiteInfoSheetContent(
                                currentUrl = pageState.currentUrl,
                                isSecure = pageState.isSecure,
                                isPrivate = pageState.isPrivate,
                                javaScriptEnabled = settings.javaScriptEnabled,
                                desktopMode = settings.desktopMode,
                                trackerBlocking = settings.trackerBlocking,
                                cookiePolicy = currentCookiePolicy,
                                onChangeCookiePolicy = { policy ->
                                    if (normalizedHost.isNotBlank()) {
                                        browserStorage.setSiteCookiePolicy(normalizedHost, policy)
                                    }
                                },
                            onToggleJavaScript = { enabled ->
                                browserStorage.updateSettings { it.copy(javaScriptEnabled = enabled) }
                                val updated = browserStorage.settings.value
                                engineAdapter.applyAdvancedSettings(
                                    httpsOnly = updated.httpsOnly,
                                    trackerBlocking = updated.trackerBlocking,
                                    javaScriptEnabled = updated.javaScriptEnabled,
                                    desktopMode = updated.desktopMode,
                                )
                            },
                            onToggleDesktopMode = { enabled ->
                                browserStorage.updateSettings { it.copy(desktopMode = enabled) }
                                val updated = browserStorage.settings.value
                                engineAdapter.applyAdvancedSettings(
                                    httpsOnly = updated.httpsOnly,
                                    trackerBlocking = updated.trackerBlocking,
                                    javaScriptEnabled = updated.javaScriptEnabled,
                                    desktopMode = updated.desktopMode,
                                )
                            },
                            onToggleTrackerBlocking = { enabled ->
                                browserStorage.updateSettings { it.copy(trackerBlocking = enabled) }
                                val updated = browserStorage.settings.value
                                engineAdapter.applyAdvancedSettings(
                                    httpsOnly = updated.httpsOnly,
                                    trackerBlocking = updated.trackerBlocking,
                                    javaScriptEnabled = updated.javaScriptEnabled,
                                    desktopMode = updated.desktopMode,
                                )
                            },
                            onOpenWebsiteBlocker = {
                                activeSheet = null
                                initialSettingsPage = SettingsPage.WEBSITE_BLOCKER
                                showSettingsScreen = true
                            },
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showTabsScreen,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                BackHandler {
                    showTabsScreen = false
                }
                TabsManagerOverlay(
                    tabsState = tabsState,
                    tabThumbnails = tabThumbnails,
                    onNewTab = { isPrivate ->
                        engineAdapter.newTab(
                            if (isPrivate) "about:blank" else settings.homePageUrl,
                            isPrivate = isPrivate,
                        )
                        showTabsScreen = false
                    },
                    onSelectTab = { tabId ->
                        engineAdapter.selectTab(tabId)
                        showTabsScreen = false
                    },
                    onCloseTab = closeTabWithUndo,
                    onCloseAllTabs = {
                        showCloseAllTabsConfirm = true
                    },
                    onOpenHistory = {
                        showTabsScreen = false
                        activeSheet = ActiveSheet.HISTORY
                    },
                    onOpenMenu = {
                        showTabsScreen = false
                        activeSheet = ActiveSheet.MENU
                    },
                    onDismiss = { showTabsScreen = false },
                )
            }

            AnimatedVisibility(
                visible = readerArticle != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                val article = readerArticle
                if (article != null) {
                    BackHandler {
                        engineAdapter.clearReaderArticle()
                    }
                    ReaderModeOverlay(
                        article = article,
                        initialDarkTheme = darkTheme,
                        onClose = { engineAdapter.clearReaderArticle() },
                    )
                }
            }

            AnimatedVisibility(
                visible = showSettingsScreen,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                SettingsScreen(
                    settings = settings,
                    profile = profile,
                    backupSettings = backupSettings,
                    bookmarksCount = bookmarks.size,
                    historyCount = history.size,
                    downloadsCount = downloads.size,
                    admConfig = admConfig,
                    onOpenAdm = {
                        showSettingsScreen = false
                        downloadsSheetTab = DownloadsSheetTab.ADM
                        activeSheet = ActiveSheet.DOWNLOADS
                    },
                    blockerState = blockerState,
                    extensions = installedExtensions,
                    engineVersion = engineAdapter.engineVersion,
                    initialPage = initialSettingsPage,
                    onUpdateSettings = { transform ->
                        browserStorage.updateSettings(transform)
                        val updated = browserStorage.settings.value
                        engineAdapter.applyAdvancedSettings(
                            httpsOnly = updated.httpsOnly,
                            trackerBlocking = updated.trackerBlocking,
                            javaScriptEnabled = updated.javaScriptEnabled,
                            desktopMode = updated.desktopMode,
                        )
                        engineAdapter.applyAccessibilitySettings(
                            automaticFontSize = updated.automaticFontSize,
                            fontSizePercent = updated.fontSizePercent,
                            forceZoom = updated.forceZoom,
                        )
                        engineAdapter.applyDataSaverSettings(
                            dataSaver = updated.dataSaver,
                            disableImages = updated.disableImages,
                            disableAutoplay = updated.disableAutoplay,
                        )
                        engineAdapter.setBackgroundPlaybackEnabled(updated.backgroundPlayback)
                        engineAdapter.applySitePermissionPolicy(
                            EngineSitePermissionPolicy(
                                locationMode = updated.permLocation.name,
                                cameraMode = updated.permCamera.name,
                                microphoneMode = updated.permMicrophone.name,
                                notificationsMode = updated.permNotifications.name,
                                allowSound = updated.allowSound,
                                allowProtectedContent = updated.allowProtectedContent,
                                allowOnDeviceSiteData = updated.allowOnDeviceSiteData,
                                allowPopupsAndRedirects = updated.allowPopupsAndRedirects,
                            ),
                        )
                        engineAdapter.applyEnginePrivacyPolicy(
                            EnginePrivacyPolicy(
                                trackerBlocking = updated.trackerBlocking,
                                fingerprintingProtection = updated.fingerprintingProtection,
                                globalPrivacyControl = updated.globalPrivacyControl,
                                webrtcLeakProtection = updated.webrtcLeakProtection,
                                dohMode = if (updated.dohProvider == DohProvider.OFF) 0 else 2,
                                dohUri = if (updated.dohProvider == DohProvider.CUSTOM) {
                                    updated.dohCustomUrl
                                } else {
                                    updated.dohProvider.url
                                },
                            ),
                        )
                    },
                    onUpdateProfileName = { name ->
                        browserStorage.updateProfile { it.copy(name = name) }
                    },
                    onPickProfileAvatarUri = { uri ->
                        browserStorage.saveProfileAvatar(uri)
                    },
                    onClearProfileAvatar = {
                        browserStorage.clearProfileAvatar()
                    },
                    onExportBackupUri = { uri, password ->
                        backupRepository.exportToUri(uri, password)
                    },
                    onRestoreBackupUri = { uri, password ->
                        backupRepository.restoreFromUri(uri, password)
                    },
                    onPickBackupFolderUri = { uri ->
                        backupRepository.setBackupFolderTreeUri(uri)
                    },
                    onUpdateBackupSettings = { transform ->
                        browserStorage.updateBackupSettings(transform)
                    },
                    onToggleBlockerMaster = { enabled ->
                        websiteBlockerRepository.setMasterEnabled(enabled)
                    },
                    onToggleBlockerCategory = { category, enabled ->
                        websiteBlockerRepository.toggleCategory(category, enabled)
                    },
                    onDownloadBlockerCategory = { category ->
                        websiteBlockerRepository.downloadCategory(category)
                    },
                    onAddBlockedDomain = { domain ->
                        websiteBlockerRepository.addCustomDomain(domain)
                    },
                    onRemoveBlockedDomain = { domain ->
                        websiteBlockerRepository.removeCustomDomain(domain)
                    },
                    onBrowseAddons = {
                        showSettingsScreen = false
                        engineAdapter.loadUrl("https://addons.mozilla.org/android/")
                    },
                    onInstallExtension = { uriOrUrl ->
                        engineAdapter.installExtension(uriOrUrl)
                    },
                    onRefreshExtensions = {
                        engineAdapter.refreshExtensions()
                    },
                    onSetExtensionEnabled = { id, enabled ->
                        engineAdapter.setExtensionEnabled(id, enabled)
                    },
                    onSetExtensionPrivateAllowed = { id, allowed ->
                        engineAdapter.setExtensionPrivateAllowed(id, allowed)
                    },
                    onOpenExtensionOptions = { id ->
                        showSettingsScreen = false
                        engineAdapter.openExtensionOptions(id)
                    },
                    onUpdateExtensions = {
                        engineAdapter.updateAllExtensions()
                    },
                    onUninstallExtension = { id ->
                        engineAdapter.uninstallExtension(id)
                    },
                    onOpenUrl = { url ->
                        showSettingsScreen = false
                        engineAdapter.loadUrl(url)
                    },
                    onTranslatePage = { fromLang, toLang ->
                        showSettingsScreen = false
                        engineAdapter.translateCurrentPage(fromLang, toLang)
                    },
                    onRestoreTranslation = {
                        showSettingsScreen = false
                        engineAdapter.restoreTranslatedPage()
                    },
                    onSaveWallpaperUri = { uri ->
                        val saved = browserStorage.saveHomepageWallpaper(uri)
                        if (!saved) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Couldn't load selected image")
                            }
                        }
                    },
                    onClearWallpaper = {
                        browserStorage.clearHomepageWallpaper()
                    },
                    onRequestClearData = {
                        showClearDataConfirm = true
                    },
                    onClose = { showSettingsScreen = false },
                )
            }

            extensionInstallPrompt?.let { extPrompt ->
                var allowPrivate by remember(extPrompt.id) { mutableStateOf(false) }
                AlertDialog(
                    onDismissRequest = extPrompt.onCancel,
                    title = { Text("Add ${extPrompt.name}?") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (extPrompt.permissions.isNotEmpty() || extPrompt.origins.isNotEmpty()) {
                                val summary = (extPrompt.permissions + extPrompt.origins)
                                    .distinct()
                                    .take(6)
                                    .joinToString("\n• ", prefix = "Permissions:\n• ")
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            } else {
                                Text("This extension does not request special permissions.")
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Allow in Private tabs",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(
                                    checked = allowPrivate,
                                    onCheckedChange = { allowPrivate = it },
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { extPrompt.onConfirm(allowPrivate) }) {
                            Text("Add")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = extPrompt.onCancel) {
                            Text("Cancel")
                        }
                    },
                )
            }

            if (showClearDataConfirm) {
                AlertDialog(
                    onDismissRequest = { showClearDataConfirm = false },
                    title = { Text("Clear browsing data?") },
                    text = {
                        Text("This will clear cookies, cache, site storage, and browsing history.")
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                engineAdapter.clearBrowsingData()
                                browserStorage.clearHistory()
                                showClearDataConfirm = false
                                activeSheet = null
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Browsing data cleared")
                                }
                            },
                        ) {
                            Text("Clear")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showClearDataConfirm = false }) {
                            Text("Cancel")
                        }
                    },
                )
            }

            if (showCloseAllTabsConfirm) {
                AlertDialog(
                    onDismissRequest = { showCloseAllTabsConfirm = false },
                    title = { Text("Close all tabs?") },
                    text = {
                        Text("All open tabs will be closed and a fresh home tab will open.")
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                tabsState.tabs.map { it.id }.forEach { id ->
                                    engineAdapter.closeTab(id)
                                }
                                engineAdapter.loadUrl(settings.homePageUrl)
                                showCloseAllTabsConfirm = false
                                activeSheet = null
                            },
                        ) {
                            Text("Close all")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showCloseAllTabsConfirm = false }) {
                            Text("Cancel")
                        }
                    },
                )
            }

            activePrompt?.let { prompt ->
                EnginePromptDialog(prompt = prompt)
            }

            if (!settings.quickDownload) {
                downloadRequest?.let { req ->
                    DownloadConfirmationDialog(
                        request = req,
                        onConfirm = {
                            downloadRepository.enqueueDownload(
                                url = req.url,
                                fileName = req.fileName,
                                mimeType = req.mimeType,
                                wifiOnly = settings.downloadWifiOnly,
                                categorize = settings.categorizeDownloads,
                            )
                            engineAdapter.clearDownloadRequest()
                        },
                        onConfirmAdm = {
                            admDownloadManager.enqueue(
                                url = req.url,
                                fileName = req.fileName,
                                mimeType = req.mimeType,
                            )
                            engineAdapter.clearDownloadRequest()
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Added ${req.fileName} to ADM")
                            }
                        },
                        onDismiss = {
                            engineAdapter.clearDownloadRequest()
                        },
                    )
                }
            }

            contextMenuRequest?.let { req ->
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { engineAdapter.clearContextMenuRequest() },
                    sheetState = sheetState,
                ) {
                    ContextMenuSheetContent(
                        request = req,
                        onOpenNewTab = { url ->
                            engineAdapter.newTab(url)
                            engineAdapter.clearContextMenuRequest()
                        },
                        onCopyLink = { url ->
                            val cleanUrl = if (settings.stripTrackingParams) {
                                UrlInputResolver.stripTrackingParams(url)
                            } else {
                                url
                            }
                            clipboardManager.setText(AnnotatedString(cleanUrl))
                            engineAdapter.clearContextMenuRequest()
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Link copied")
                            }
                        },
                        onShareLink = { url ->
                            val cleanUrl = if (settings.stripTrackingParams) {
                                UrlInputResolver.stripTrackingParams(url)
                            } else {
                                url
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, cleanUrl)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share link"))
                            engineAdapter.clearContextMenuRequest()
                        },
                        onDismiss = {
                            engineAdapter.clearContextMenuRequest()
                        },
                    )
                }
            }

            extensionPopupTitle?.let { popupTitle ->
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { engineAdapter.closeExtensionPopup() },
                    sheetState = sheetState,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = popupTitle,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { engineAdapter.closeExtensionPopup() }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close extension popup",
                                )
                            }
                        }
                        HorizontalDivider()
                        AndroidView(
                            factory = { ctx -> engineAdapter.createExtensionPopupView(ctx) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(480.dp),
                        )
                    }
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BrowserTopBar(
    addressText: String,
    displayHost: String,
    isFocused: Boolean,
    tabSlideDirection: Int,
    isSecure: Boolean,
    isPrivate: Boolean,
    isLoading: Boolean,
    showPipButton: Boolean,
    compactToolbar: Boolean,
    toolbarAtBottom: Boolean,
    incognitoKeyboard: Boolean,
    tabCount: Int,
    urlFocusRequester: FocusRequester,
    onHomeClick: () -> Unit,
    onAddressChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onSubmitAddress: () -> Unit,
    onSwipeTab: (Int) -> Unit,
    onSwipeOpenTabs: () -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit,
    onOpenTabs: () -> Unit,
    onNewTab: () -> Unit,
    onEnterPip: () -> Unit,
    onOpenSiteInfo: () -> Unit,
    onOpenMenu: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = onHomeClick,
                modifier = Modifier.size(38.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Home,
                    contentDescription = "Home",
                )
            }

            PillAddressBar(
                addressText = addressText,
                displayHost = displayHost,
                isFocused = isFocused,
                tabSlideDirection = tabSlideDirection,
                isSecure = isSecure,
                isPrivate = isPrivate,
                toolbarAtBottom = toolbarAtBottom,
                incognitoKeyboard = incognitoKeyboard,
                focusRequester = urlFocusRequester,
                onAddressChange = onAddressChange,
                onFocusChange = onFocusChange,
                onSubmitAddress = onSubmitAddress,
                onSwipeTab = onSwipeTab,
                onSwipeOpenTabs = onSwipeOpenTabs,
                onOpenSiteInfo = onOpenSiteInfo,
                modifier = Modifier.weight(1f),
            )

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .combinedClickable(
                        onClick = onOpenTabs,
                        onLongClick = onNewTab,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            shape = RoundedCornerShape(6.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tabCount.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (showPipButton) {
                IconButton(
                    onClick = onEnterPip,
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureInPictureAlt,
                        contentDescription = "Picture-in-Picture",
                    )
                }
            }

            if (!compactToolbar) {
                IconButton(
                    onClick = if (isLoading) onStop else onReload,
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = if (isLoading) Icons.Filled.Close else Icons.Filled.Refresh,
                        contentDescription = if (isLoading) "Stop" else "Reload",
                    )
                }
            }

            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.size(38.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "More options",
                )
            }
        }
    }
}

@Composable
private fun PillAddressBar(
    addressText: String,
    displayHost: String,
    isFocused: Boolean,
    tabSlideDirection: Int,
    isSecure: Boolean,
    isPrivate: Boolean,
    toolbarAtBottom: Boolean,
    incognitoKeyboard: Boolean,
    focusRequester: FocusRequester,
    onAddressChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onSubmitAddress: () -> Unit,
    onSwipeTab: (Int) -> Unit,
    onSwipeOpenTabs: () -> Unit,
    onOpenSiteInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragDeltaX by remember { mutableFloatStateOf(0f) }
    var dragDeltaY by remember { mutableFloatStateOf(0f) }
    var pillOffsetX by remember { mutableFloatStateOf(0f) }
    val animatedPillOffsetX by animateFloatAsState(
        targetValue = pillOffsetX,
        label = "pillSwipeOffset",
    )

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .height(42.dp)
            .graphicsLayer { translationX = animatedPillOffsetX }
            .then(
                if (!isFocused) {
                    Modifier
                        .pointerInput(isFocused) {
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { _, dragAmount ->
                                    dragDeltaX += dragAmount
                                    pillOffsetX = dragDeltaX.coerceIn(-48f, 48f)
                                },
                                onDragEnd = {
                                    when {
                                        dragDeltaX < -90f -> onSwipeTab(1)
                                        dragDeltaX > 90f -> onSwipeTab(-1)
                                    }
                                    dragDeltaX = 0f
                                    pillOffsetX = 0f
                                },
                                onDragCancel = {
                                    dragDeltaX = 0f
                                    pillOffsetX = 0f
                                },
                            )
                        }
                        .pointerInput(isFocused, toolbarAtBottom) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { _, dragAmount ->
                                    dragDeltaY += dragAmount
                                },
                                onDragEnd = {
                                    val shouldOpen = if (toolbarAtBottom) {
                                        dragDeltaY < -90f
                                    } else {
                                        dragDeltaY > 90f
                                    }
                                    if (shouldOpen) {
                                        onSwipeOpenTabs()
                                    }
                                    dragDeltaY = 0f
                                },
                                onDragCancel = { dragDeltaY = 0f },
                            )
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            focusRequester.requestFocus()
                        }
                } else {
                    Modifier
                },
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
        ) {
            Icon(
                imageVector = when {
                    isPrivate -> Icons.Filled.VisibilityOff
                    isSecure -> Icons.Filled.Lock
                    else -> Icons.Filled.Search
                },
                contentDescription = if (displayHost.isNotEmpty() || isPrivate) "Site info" else null,
                modifier = Modifier
                    .size(16.dp)
                    .then(
                        if (displayHost.isNotEmpty() || isPrivate) {
                            Modifier.clickable(onClick = onOpenSiteInfo)
                        } else {
                            Modifier
                        },
                    ),
                tint = if (isPrivate) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (!isFocused) {
                    AnimatedContent(
                        targetState = displayHost,
                        transitionSpec = {
                            (slideInHorizontally { width -> tabSlideDirection * width } + fadeIn())
                                .togetherWith(
                                    slideOutHorizontally { width -> -tabSlideDirection * width } +
                                        fadeOut(),
                                )
                        },
                        label = "urlHostSlide",
                    ) { host ->
                        Text(
                            text = host.ifEmpty { "Search or type URL" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (host.isEmpty()) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (isFocused && addressText.isEmpty()) {
                    Text(
                        text = "Search or type URL",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                BasicTextField(
                    value = if (isFocused) addressText else "",
                    onValueChange = onAddressChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = if (isFocused) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            Color.Transparent
                        },
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = !(isPrivate && incognitoKeyboard),
                        imeAction = ImeAction.Go,
                    ),
                    keyboardActions = KeyboardActions(
                        onGo = { onSubmitAddress() },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { focusState ->
                            onFocusChange(focusState.isFocused)
                        },
                )
            }
        }
    }
}

@Composable
private fun WavyProgressBar(
    isLoading: Boolean,
    progress: Float,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        label = "wavyProgress",
    )
    val infiniteTransition = rememberInfiniteTransition(label = "waveTransition")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
        ),
        label = "wavePhase",
    )
    val waveColor = MaterialTheme.colorScheme.primary

    AnimatedVisibility(
        visible = isLoading,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp),
        ) {
            val activeWidth = size.width * animatedProgress
            if (activeWidth <= 0f) return@Canvas
            val centerY = size.height / 2f
            val amplitude = size.height * 0.35f
            val wavelength = 32.dp.toPx()
            val path = Path().apply {
                moveTo(0f, centerY)
                var x = 0f
                while (x <= activeWidth) {
                    val angle = (x / wavelength) * (2f * PI).toFloat() + phase
                    val y = centerY + sin(angle) * amplitude
                    lineTo(x, y)
                    x += 4f
                }
            }
            drawPath(
                path = path,
                color = waveColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun OmnibarSuggestionsCard(
    clipboardText: String?,
    suggestions: List<OmnibarSuggestion>,
    onPasteAndGo: (String) -> Unit,
    onSelect: (String) -> Unit,
) {
    Surface(
        tonalElevation = 3.dp,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (clipboardText != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AssistChip(
                        onClick = { onPasteAndGo(clipboardText) },
                        label = {
                            Text(
                                text = "Paste & Go",
                                maxLines = 1,
                            )
                        },
                    )
                }
                if (suggestions.isNotEmpty()) {
                    HorizontalDivider()
                }
            }
            suggestions.forEachIndexed { index, suggestion ->
                ListItem(
                    headlineContent = {
                        Text(
                            text = suggestion.title.ifBlank { suggestion.url },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = suggestion.url,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = Modifier.clickable(
                        onClick = { onSelect(suggestion.url) },
                    ),
                )
                if (index < suggestions.lastIndex) {
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun EnginePromptDialog(prompt: EnginePromptRequest) {
    when (prompt) {
        is EnginePromptRequest.Alert -> {
            AlertDialog(
                onDismissRequest = prompt.onDismiss,
                title = { Text(prompt.title.ifBlank { "Alert" }) },
                text = { Text(prompt.message) },
                confirmButton = {
                    TextButton(onClick = prompt.onDismiss) {
                        Text("OK")
                    }
                },
            )
        }

        is EnginePromptRequest.Confirm -> {
            AlertDialog(
                onDismissRequest = prompt.onCancel,
                title = { Text(prompt.title.ifBlank { "Confirm" }) },
                text = { Text(prompt.message) },
                confirmButton = {
                    TextButton(onClick = prompt.onConfirm) {
                        Text("OK")
                    }
                },
                dismissButton = {
                    TextButton(onClick = prompt.onCancel) {
                        Text("Cancel")
                    }
                },
            )
        }

        is EnginePromptRequest.TextInput -> {
            var inputValue by remember(prompt) { mutableStateOf(prompt.defaultValue) }
            AlertDialog(
                onDismissRequest = prompt.onCancel,
                title = { Text(prompt.title.ifBlank { "Prompt" }) },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (prompt.message.isNotBlank()) {
                            Text(prompt.message)
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        OutlinedTextField(
                            value = inputValue,
                            onValueChange = { inputValue = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { prompt.onSubmit(inputValue) }) {
                        Text("OK")
                    }
                },
                dismissButton = {
                    TextButton(onClick = prompt.onCancel) {
                        Text("Cancel")
                    }
                },
            )
        }

        is EnginePromptRequest.ContentPermission -> {
            val originLabel = prompt.origin.ifBlank { "This site" }
            AlertDialog(
                onDismissRequest = prompt.onDeny,
                title = { Text("Permission Request") },
                text = { Text("$originLabel wants to access ${prompt.permissionName}.") },
                confirmButton = {
                    TextButton(onClick = prompt.onAllow) {
                        Text("Allow")
                    }
                },
                dismissButton = {
                    TextButton(onClick = prompt.onDeny) {
                        Text("Deny")
                    }
                },
            )
        }
    }
}

@Composable
private fun DownloadConfirmationDialog(
    request: EngineDownloadRequest,
    onConfirm: () -> Unit,
    onConfirmAdm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Download file?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("${request.fileName}\n${request.url}")
                FilledTonalButton(
                    onClick = onConfirmAdm,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Download with ADM (Multi-Part)")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Download")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun TabCrashedOverlay(
    onReloadTab: () -> Unit,
    onViewCrashLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = "Tab Crashed",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "This tab stopped unexpectedly. Reload the tab or check the crash logs for details.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(onClick = onReloadTab) {
                    Text("Reload Tab")
                }
                OutlinedButton(onClick = onViewCrashLogs) {
                    Text("View Crash Logs")
                }
            }
        }
    }
}

@Composable
private fun PageErrorOverlay(
    isCrashed: Boolean,
    errorMessage: String?,
    onReload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 3.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (isCrashed) "Tab crashed" else "Page couldn't load",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = errorMessage ?: "The page stopped unexpectedly.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilledTonalButton(onClick = onReload) {
                Text("Reload")
            }
        }
    }
}

@Composable
private fun FindInPageBar(
    query: String,
    result: com.sekaiorbit.browser.engine.EngineFindResult?,
    onQueryChange: (String) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.weight(1f),
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(
                            text = "Find in page",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    innerTextField()
                },
            )
            if (query.isNotEmpty() && result != null) {
                Text(
                    text = if (result.total > 0) "${result.current}/${result.total}" else "0/0",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            IconButton(onClick = onPrevious, enabled = query.isNotEmpty(), modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Previous match")
            }
            IconButton(onClick = onNext, enabled = query.isNotEmpty(), modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Next match")
            }
            IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "Close find bar")
            }
        }
    }
}

@Composable
private fun BrowserTabStrip(
    tabs: List<EngineTab>,
    activeTabId: String?,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentPadding = PaddingValues(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(
                items = tabs,
                key = { it.id },
            ) { tab ->
                val isActive = tab.id == activeTabId
                Surface(
                    onClick = { onSelectTab(tab.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier.height(34.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (tab.isPrivate) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = "Private tab",
                                modifier = Modifier.size(13.dp),
                                tint = if (isActive) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        Text(
                            text = tab.state.title.ifBlank { tab.state.currentUrl.ifBlank { "New Tab" } },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isActive) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 140.dp),
                        )
                        IconButton(
                            onClick = { onCloseTab(tab.id) },
                            modifier = Modifier.size(24.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close tab",
                                modifier = Modifier.size(14.dp),
                                tint = if (isActive) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }
            item(key = "new_tab_button") {
                IconButton(
                    onClick = onNewTab,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "New tab",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

private fun resolveOmnibarInput(
    input: String,
    settings: BrowserSettings,
): String {
    val customEngine = settings.selectedCustomSearchId?.let { id ->
        settings.customSearchEngines.firstOrNull { it.id == id }
    }
    if (customEngine == null) {
        return UrlInputResolver.resolve(input, settings.searchEngine.searchUrlTemplate)
    }
    val trimmed = input.trim()
    val template = customEngine.queryUrlTemplate.trim()
    if (!BrowserStorage.isSafeHttpUrl(template)) {
        return UrlInputResolver.resolve(input, settings.searchEngine.searchUrlTemplate)
    }
    if (trimmed.isEmpty()) {
        return UrlInputResolver.resolve("", template.replace("%s", ""))
    }
    val lower = trimmed.lowercase()
    val isBlockedScheme = listOf("javascript:", "file:", "intent:", "content:").any { lower.startsWith(it) }
    val isDirectHttp = !isBlockedScheme && (lower.startsWith("http://") || lower.startsWith("https://"))
    val isDomainLike = !isBlockedScheme &&
        !trimmed.any { it.isWhitespace() } &&
        (trimmed.contains('.') || lower.startsWith("localhost"))
    if (isDirectHttp || isDomainLike) {
        return UrlInputResolver.resolve(trimmed, settings.searchEngine.searchUrlTemplate)
    }
    val encoded = Uri.encode(trimmed)
    return if (template.contains("%s")) {
        template.replace("%s", encoded)
    } else {
        "$template$encoded"
    }
}

private fun pinWebShortcut(
    context: Context,
    title: String,
    url: String,
): String? {
    if (!BrowserStorage.isSafeHttpUrl(url)) {
        return "Open a webpage to add it to Home"
    }
    val shortcutManager = context.getSystemService(ShortcutManager::class.java)
    if (shortcutManager == null || !shortcutManager.isRequestPinShortcutSupported) {
        return "Home screen shortcuts are not supported by your launcher"
    }
    val parsedUri = Uri.parse(url)
    val label = title.trim().ifBlank { parsedUri.host ?: url }
    val launchIntent = Intent(Intent.ACTION_VIEW, parsedUri).setPackage(context.packageName)
    val shortcutInfo = ShortcutInfo.Builder(context, "orbit_web_${url.hashCode()}")
        .setShortLabel(label)
        .setLongLabel(label)
        .setIcon(AndroidIcon.createWithResource(context, R.mipmap.ic_launcher))
        .setIntent(launchIntent)
        .build()
    val requested = shortcutManager.requestPinShortcut(shortcutInfo, null)
    return if (requested) null else "Couldn't add shortcut to Home"
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
