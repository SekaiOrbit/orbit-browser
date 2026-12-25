package com.sekaiorbit.browser.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.sekaiorbit.browser.data.BrowserStorage
import com.sekaiorbit.browser.data.DownloadRepository
import com.sekaiorbit.browser.data.ThemeMode
import com.sekaiorbit.browser.engine.EngineAdapter
import com.sekaiorbit.browser.engine.EngineContextMenuRequest
import com.sekaiorbit.browser.engine.EngineDownloadRequest
import com.sekaiorbit.browser.engine.EnginePromptRequest
import com.sekaiorbit.browser.engine.EngineTab
import com.sekaiorbit.browser.security.UrlInputResolver
import com.sekaiorbit.browser.ui.theme.OrbitTheme
import kotlinx.coroutines.launch

private enum class ActiveSheet {
    TABS,
    MENU,
    BOOKMARKS,
    HISTORY,
    DOWNLOADS,
    SETTINGS,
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
    browserStorage: BrowserStorage,
) {
    val pageState by engineAdapter.pageState.collectAsState()
    val tabsState by engineAdapter.tabsState.collectAsState()
    val activePrompt by engineAdapter.activePrompt.collectAsState()
    val downloadRequest by engineAdapter.downloadRequest.collectAsState()
    val contextMenuRequest by engineAdapter.contextMenuRequest.collectAsState()
    val downloads by downloadRepository.downloads.collectAsState()
    val bookmarks by browserStorage.bookmarks.collectAsState()
    val history by browserStorage.history.collectAsState()
    val settings by browserStorage.settings.collectAsState()

    val focusManager = LocalFocusManager.current
    val view = LocalView.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val displayHost = remember(pageState.currentUrl) {
        Uri.parse(pageState.currentUrl).host?.takeIf { it.isNotBlank() } ?: pageState.currentUrl
    }

    var addressText by remember { mutableStateOf(displayHost) }
    var isAddressFocused by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf<ActiveSheet?>(null) }
    var showClearDataConfirm by remember { mutableStateOf(false) }
    var showCloseAllTabsConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(pageState.currentUrl, isAddressFocused) {
        addressText = if (isAddressFocused) pageState.currentUrl else displayHost
    }

    LaunchedEffect(pageState.isLoading, pageState.currentUrl) {
        if (!pageState.isLoading && pageState.currentUrl.isNotBlank()) {
            browserStorage.recordHistory(pageState.currentUrl, pageState.title)
        }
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

    val suggestions = remember(isAddressFocused, addressText, bookmarks, history) {
        if (!isAddressFocused || addressText.isBlank()) {
            emptyList()
        } else {
            val query = addressText.trim()
            (bookmarks.map { OmnibarSuggestion(it.url, it.title) } +
                history.map { OmnibarSuggestion(it.url, it.title) })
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

    OrbitTheme(
        darkTheme = darkTheme,
        dynamicColor = settings.dynamicColor,
    ) {
        Surface(
            modifier = if (pageState.isFullScreen) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .imePadding()
            },
        ) {
            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0),
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    val renderToolbar: @Composable () -> Unit = {
                        BrowserTopBar(
                            addressText = addressText,
                            isHttps = pageState.currentUrl.startsWith("https://"),
                            isLoading = pageState.isLoading,
                            compactToolbar = settings.compactToolbar,
                            tabCount = tabsState.tabs.size,
                            onAddressChange = { addressText = it },
                            onFocusChange = { isAddressFocused = it },
                            onSubmitAddress = {
                                val resolvedUrl = UrlInputResolver.resolve(
                                    addressText,
                                    settings.searchEngine.searchUrlTemplate,
                                )
                                addressText = resolvedUrl
                                engineAdapter.loadUrl(resolvedUrl)
                                focusManager.clearFocus()
                            },
                            onToggleToolbarPosition = {
                                browserStorage.updateSettings {
                                    it.copy(toolbarAtBottom = !it.toolbarAtBottom)
                                }
                                val movedBottom = browserStorage.settings.value.toolbarAtBottom
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (movedBottom) {
                                            "Address bar moved to bottom"
                                        } else {
                                            "Address bar moved to top"
                                        },
                                    )
                                }
                            },
                            onReload = { engineAdapter.reload() },
                            onStop = { engineAdapter.stop() },
                            onOpenTabs = {
                                focusManager.clearFocus()
                                activeSheet = ActiveSheet.TABS
                            },
                            onOpenMenu = {
                                focusManager.clearFocus()
                                activeSheet = ActiveSheet.MENU
                            },
                        )
                    }

                    val renderProgress: @Composable () -> Unit = {
                        if (pageState.isLoading) {
                            LinearProgressIndicator(
                                progress = { (pageState.progress / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp),
                                trackColor = Color.Transparent,
                            )
                        }
                    }

                    val renderSuggestions: @Composable () -> Unit = {
                        if (suggestions.isNotEmpty()) {
                            OmnibarSuggestionsCard(
                                suggestions = suggestions,
                                onSelect = { url ->
                                    engineAdapter.loadUrl(url)
                                    focusManager.clearFocus()
                                },
                            )
                        }
                    }

                    if (!pageState.isFullScreen && !settings.toolbarAtBottom) {
                        renderToolbar()
                        renderProgress()
                        renderSuggestions()
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { context -> engineAdapter.createView(context) },
                        )

                        if (pageState.isCrashed || pageState.loadError != null) {
                            PageErrorOverlay(
                                isCrashed = pageState.isCrashed,
                                errorMessage = pageState.loadError,
                                onReload = { engineAdapter.reload() },
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                            )
                        }
                    }

                    if (!pageState.isFullScreen && settings.toolbarAtBottom) {
                        renderSuggestions()
                        renderProgress()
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
                        ActiveSheet.TABS -> TabsGridSheetContent(
                            tabsState = tabsState,
                            onNewTab = {
                                engineAdapter.newTab(settings.homePageUrl)
                                activeSheet = null
                            },
                            onSelectTab = { tabId ->
                                engineAdapter.selectTab(tabId)
                                activeSheet = null
                            },
                            onCloseTab = closeTabWithUndo,
                            onCloseAllTabs = {
                                showCloseAllTabsConfirm = true
                            },
                        )

                        ActiveSheet.MENU -> {
                            val isBookmarked = bookmarks.any { it.url == pageState.currentUrl }
                            OverflowMenuSheetContent(
                                currentUrl = pageState.currentUrl,
                                canGoBack = pageState.canGoBack,
                                canGoForward = pageState.canGoForward,
                                isLoading = pageState.isLoading,
                                isBookmarked = isBookmarked,
                                bookmarksCount = bookmarks.size,
                                historyCount = history.size,
                                downloadsCount = downloads.size,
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
                                onOpenBookmarks = { activeSheet = ActiveSheet.BOOKMARKS },
                                onOpenHistory = { activeSheet = ActiveSheet.HISTORY },
                                onOpenDownloads = { activeSheet = ActiveSheet.DOWNLOADS },
                                onClearBrowsingData = {
                                    showClearDataConfirm = true
                                },
                                onOpenSettings = { activeSheet = ActiveSheet.SETTINGS },
                            )
                        }

                        ActiveSheet.BOOKMARKS -> BookmarksSheetContent(
                            bookmarks = bookmarks,
                            onOpenUrl = { url ->
                                engineAdapter.loadUrl(url)
                                activeSheet = null
                            },
                            onRemoveBookmark = { url ->
                                browserStorage.removeBookmark(url)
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

                        ActiveSheet.DOWNLOADS -> DownloadsSheetContent(
                            downloads = downloads,
                            onOpenDownload = { entry ->
                                downloadRepository.openDownloadedFile(entry)
                            },
                        )

                        ActiveSheet.SETTINGS -> SettingsSheetContent(
                            settings = settings,
                            engineVersion = engineAdapter.engineVersion,
                            onUpdateSettings = { transform ->
                                browserStorage.updateSettings(transform)
                                val updated = browserStorage.settings.value
                                engineAdapter.applyAdvancedSettings(
                                    httpsOnly = updated.httpsOnly,
                                    trackerBlocking = updated.trackerBlocking,
                                    javaScriptEnabled = updated.javaScriptEnabled,
                                    desktopMode = updated.desktopMode,
                                )
                            },
                            onClearBrowsingData = {
                                showClearDataConfirm = true
                            },
                        )
                    }
                }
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

            downloadRequest?.let { req ->
                DownloadConfirmationDialog(
                    request = req,
                    onConfirm = {
                        downloadRepository.enqueueDownload(req.url, req.fileName, req.mimeType)
                        engineAdapter.clearDownloadRequest()
                    },
                    onDismiss = {
                        engineAdapter.clearDownloadRequest()
                    },
                )
            }

            contextMenuRequest?.let { req ->
                ContextMenuDialog(
                    request = req,
                    onOpenInNewTab = { url ->
                        engineAdapter.newTab(url)
                        engineAdapter.clearContextMenuRequest()
                    },
                    onDismiss = {
                        engineAdapter.clearContextMenuRequest()
                    },
                )
            }
        }
    }
}

@Composable
private fun BrowserTopBar(
    addressText: String,
    isHttps: Boolean,
    isLoading: Boolean,
    compactToolbar: Boolean,
    tabCount: Int,
    onAddressChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onSubmitAddress: () -> Unit,
    onToggleToolbarPosition: () -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit,
    onOpenTabs: () -> Unit,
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
            PillAddressBar(
                addressText = addressText,
                isHttps = isHttps,
                onAddressChange = onAddressChange,
                onFocusChange = onFocusChange,
                onSubmitAddress = onSubmitAddress,
                onLongPress = onToggleToolbarPosition,
                modifier = Modifier.weight(1f),
            )

            IconButton(
                onClick = onOpenTabs,
                modifier = Modifier.size(38.dp),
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PillAddressBar(
    addressText: String,
    isHttps: Boolean,
    onAddressChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onSubmitAddress: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .height(42.dp)
            .combinedClickable(
                onClick = {},
                onLongClick = onLongPress,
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
                imageVector = if (isHttps) Icons.Filled.Lock else Icons.Filled.Search,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (addressText.isEmpty()) {
                    Text(
                        text = "Search or type URL",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = addressText,
                    onValueChange = onAddressChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = { onSubmitAddress() },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            onFocusChange(focusState.isFocused)
                        },
                )
            }
        }
    }
}

@Composable
private fun OmnibarSuggestionsCard(
    suggestions: List<OmnibarSuggestion>,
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
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Download file?") },
        text = { Text("${request.fileName}\n${request.url}") },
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
private fun ContextMenuDialog(
    request: EngineContextMenuRequest,
    onOpenInNewTab: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val targetUrl = request.linkUrl ?: request.imageUrl
    val clipboardManager = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = request.title.ifBlank { "Link options" },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            if (targetUrl != null) {
                Text(
                    text = targetUrl,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        confirmButton = {
            if (targetUrl != null) {
                TextButton(onClick = { onOpenInNewTab(targetUrl) }) {
                    Text("Open in new tab")
                }
            }
        },
        dismissButton = {
            Row {
                if (targetUrl != null) {
                    TextButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(targetUrl))
                            onDismiss()
                        },
                    ) {
                        Text("Copy link")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
    )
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
