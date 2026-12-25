package com.sekaiorbit.browser.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.sekaiorbit.browser.data.DownloadEntry
import com.sekaiorbit.browser.data.DownloadRepository
import com.sekaiorbit.browser.engine.EngineAdapter
import com.sekaiorbit.browser.engine.EngineDownloadRequest
import com.sekaiorbit.browser.engine.EnginePromptRequest
import com.sekaiorbit.browser.engine.EngineTab
import com.sekaiorbit.browser.engine.EngineTabsState
import com.sekaiorbit.browser.security.UrlInputResolver
import com.sekaiorbit.browser.ui.theme.OrbitTheme

/**
 * Root Compose UI for Orbit Browser.
 * M1c provides Material You styling, navigation controls, pill address/search bar,
 * loading progress, and a multi-tab switcher sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserApp(
    engineAdapter: EngineAdapter,
    downloadRepository: DownloadRepository,
) {
    val pageState by engineAdapter.pageState.collectAsState()
    val tabsState by engineAdapter.tabsState.collectAsState()
    val activePrompt by engineAdapter.activePrompt.collectAsState()
    val downloadRequest by engineAdapter.downloadRequest.collectAsState()
    val downloads by downloadRepository.downloads.collectAsState()
    val focusManager = LocalFocusManager.current

    var addressText by remember { mutableStateOf(pageState.currentUrl) }
    var isAddressFocused by remember { mutableStateOf(false) }
    var showTabSwitcher by remember { mutableStateOf(false) }
    var showDownloadsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(pageState.currentUrl, isAddressFocused) {
        if (!isAddressFocused) {
            addressText = pageState.currentUrl
        }
    }

    BackHandler(enabled = pageState.canGoBack) {
        engineAdapter.goBack()
    }

    OrbitTheme {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                BrowserTopBar(
                    addressText = addressText,
                    currentUrl = pageState.currentUrl,
                    canGoBack = pageState.canGoBack,
                    canGoForward = pageState.canGoForward,
                    isLoading = pageState.isLoading,
                    tabCount = tabsState.tabs.size,
                    downloadCount = downloads.size,
                    onAddressChange = { addressText = it },
                    onFocusChange = { isAddressFocused = it },
                    onSubmitAddress = {
                        val resolvedUrl = UrlInputResolver.resolve(addressText)
                        addressText = resolvedUrl
                        engineAdapter.loadUrl(resolvedUrl)
                        focusManager.clearFocus()
                    },
                    onBack = { engineAdapter.goBack() },
                    onForward = { engineAdapter.goForward() },
                    onReload = { engineAdapter.reload() },
                    onStop = { engineAdapter.stop() },
                    onOpenTabs = {
                        focusManager.clearFocus()
                        showTabSwitcher = true
                    },
                    onOpenDownloads = {
                        focusManager.clearFocus()
                        showDownloadsSheet = true
                    },
                )

                if (pageState.isLoading) {
                    LinearProgressIndicator(
                        progress = { (pageState.progress / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        trackColor = Color.Transparent,
                    )
                }

                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    factory = { context -> engineAdapter.createView(context) },
                )
            }

            if (showTabSwitcher) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { showTabSwitcher = false },
                    sheetState = sheetState,
                ) {
                    TabSwitcherSheetContent(
                        tabsState = tabsState,
                        onNewTab = {
                            engineAdapter.newTab()
                            showTabSwitcher = false
                        },
                        onSelectTab = { tabId ->
                            engineAdapter.selectTab(tabId)
                            showTabSwitcher = false
                        },
                        onCloseTab = { tabId ->
                            engineAdapter.closeTab(tabId)
                        },
                    )
                }
            }

            if (showDownloadsSheet) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { showDownloadsSheet = false },
                    sheetState = sheetState,
                ) {
                    DownloadsSheetContent(
                        downloads = downloads,
                        onOpenDownload = { entry ->
                            downloadRepository.openDownloadedFile(entry)
                        },
                    )
                }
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
private fun BrowserTopBar(
    addressText: String,
    currentUrl: String,
    canGoBack: Boolean,
    canGoForward: Boolean,
    isLoading: Boolean,
    tabCount: Int,
    downloadCount: Int,
    onAddressChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onSubmitAddress: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenDownloads: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(
                enabled = canGoBack,
                onClick = onBack,
                modifier = Modifier.size(38.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                )
            }

            IconButton(
                enabled = canGoForward,
                onClick = onForward,
                modifier = Modifier.size(38.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Forward",
                )
            }

            PillAddressBar(
                addressText = addressText,
                isHttps = currentUrl.startsWith("https://"),
                onAddressChange = onAddressChange,
                onFocusChange = onFocusChange,
                onSubmitAddress = onSubmitAddress,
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

            IconButton(
                onClick = if (isLoading) onStop else onReload,
                modifier = Modifier.size(38.dp),
            ) {
                Icon(
                    imageVector = if (isLoading) Icons.Filled.Close else Icons.Filled.Refresh,
                    contentDescription = if (isLoading) "Stop" else "Reload",
                )
            }

            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More options",
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Downloads ($downloadCount)") },
                        onClick = {
                            showMenu = false
                            onOpenDownloads()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PillAddressBar(
    addressText: String,
    isHttps: Boolean,
    onAddressChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onSubmitAddress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.height(42.dp),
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
private fun TabSwitcherSheetContent(
    tabsState: EngineTabsState,
    onNewTab: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Tabs (${tabsState.tabs.size})",
                style = MaterialTheme.typography.titleMedium,
            )

            FilledTonalButton(onClick = onNewTab) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("New tab")
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
        ) {
            items(
                items = tabsState.tabs,
                key = { it.id },
            ) { tab ->
                TabCard(
                    tab = tab,
                    isActive = tab.id == tabsState.activeTabId,
                    onSelect = { onSelectTab(tab.id) },
                    onClose = { onCloseTab(tab.id) },
                )
            }
        }
    }
}

@Composable
private fun TabCard(
    tab: EngineTab,
    isActive: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
) {
    val containerColor = if (isActive) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val title = tab.state.title.ifBlank {
        tab.state.currentUrl.ifBlank { "New Tab" }
    }

    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (tab.state.currentUrl.isNotBlank()) {
                    Text(
                        text = tab.state.currentUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close tab",
                )
            }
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
private fun DownloadsSheetContent(
    downloads: List<DownloadEntry>,
    onOpenDownload: (DownloadEntry) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
    ) {
        Text(
            text = "Downloads (${downloads.size})",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 12.dp),
        )

        if (downloads.isEmpty()) {
            Text(
                text = "No downloads yet",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                items(
                    items = downloads,
                    key = { it.id },
                ) { entry ->
                    Surface(
                        onClick = { onOpenDownload(entry) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = entry.fileName,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = entry.url,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
