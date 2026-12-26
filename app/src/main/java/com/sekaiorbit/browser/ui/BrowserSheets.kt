package com.sekaiorbit.browser.ui

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageSearch
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sekaiorbit.browser.R
import com.sekaiorbit.browser.data.BookmarkFolder
import com.sekaiorbit.browser.data.BookmarkItem
import com.sekaiorbit.browser.data.DownloadEntry
import com.sekaiorbit.browser.data.HistoryItem
import com.sekaiorbit.browser.data.OrbitProfile
import com.sekaiorbit.browser.data.SiteCookiePolicy
import com.sekaiorbit.browser.engine.EngineContextMenuRequest
import com.sekaiorbit.browser.engine.EngineExtension
import com.sekaiorbit.browser.engine.EngineExtensionAction
import com.sekaiorbit.browser.engine.EngineTab
import com.sekaiorbit.browser.engine.EngineTabsState
import com.sekaiorbit.browser.security.UrlInputResolver
import java.io.File
import kotlin.math.abs

/**
 * 2-column grid tab switcher with "Close all" and "New tab" actions.
 */
@Composable
fun TabsGridSheetContent(
    tabsState: EngineTabsState,
    onNewTab: () -> Unit,
    onNewPrivateTab: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (EngineTab) -> Unit,
    onCloseAllTabs: () -> Unit,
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TextButton(onClick = onCloseAllTabs) {
                    Text("Close all")
                }

                IconButton(onClick = onNewPrivateTab) {
                    Icon(
                        imageVector = Icons.Filled.VisibilityOff,
                        contentDescription = "New private tab",
                    )
                }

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
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
            modifier = Modifier.heightIn(max = 420.dp),
        ) {
            items(
                items = tabsState.tabs,
                key = { it.id },
            ) { tab ->
                TabGridCard(
                    tab = tab,
                    isActive = tab.id == tabsState.activeTabId,
                    onSelect = { onSelectTab(tab.id) },
                    onClose = { onCloseTab(tab) },
                )
            }
        }
    }
}

@Composable
private fun TabGridCard(
    tab: EngineTab,
    isActive: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var offsetX by remember(tab.id) { mutableFloatStateOf(0f) }
    val animatedOffsetX by animateFloatAsState(targetValue = offsetX, label = "tabSwipeOffset")
    val borderWidth by animateDpAsState(
        targetValue = if (isActive) 2.dp else 0.dp,
        label = "tabBorderWidth",
    )

    val containerColor = if (isActive) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val title = tab.state.title.ifBlank {
        tab.state.currentUrl.ifBlank { "New Tab" }
    }
    val hostOrUrl = Uri.parse(tab.state.currentUrl).host?.takeIf { it.isNotBlank() }
        ?: tab.state.currentUrl

    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(tab.id) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmount ->
                        offsetX += dragAmount
                    },
                    onDragEnd = {
                        if (abs(offsetX) > 160f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onClose()
                        } else {
                            offsetX = 0f
                        }
                    },
                    onDragCancel = { offsetX = 0f },
                )
            }
            .graphicsLayer {
                translationX = animatedOffsetX
                alpha = (1f - (abs(animatedOffsetX) / 360f)).coerceIn(0.35f, 1f)
            }
            .then(
                if (borderWidth > 0.dp) {
                    Modifier.border(
                        width = borderWidth,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(16.dp),
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 12.dp, end = 4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (tab.isPrivate) {
                    Icon(
                        imageVector = Icons.Filled.VisibilityOff,
                        contentDescription = "Private tab",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(14.dp)
                            .padding(end = 4.dp),
                    )
                }
                Text(
                    text = hostOrUrl.ifBlank { if (tab.isPrivate) "Private Tab" else "New Tab" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close tab",
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
    }
}

/**
 * Overflow menu sheet with quick navigation/page actions and browser sections.
 */
@Composable
fun OverflowMenuSheetContent(
    currentUrl: String,
    canGoBack: Boolean,
    canGoForward: Boolean,
    isLoading: Boolean,
    isBookmarked: Boolean,
    stripTrackingParams: Boolean,
    profile: OrbitProfile,
    autoBackupEnabled: Boolean,
    vpnProxyEnabled: Boolean,
    dataSaverEnabled: Boolean,
    trackerBlockingEnabled: Boolean,
    darkThemeEnabled: Boolean,
    bookmarksCount: Int,
    historyCount: Int,
    downloadsCount: Int,
    capturedMediaCount: Int,
    installedExtensions: List<EngineExtension>,
    extensionActions: List<EngineExtensionAction> = emptyList(),
    onOpenExtensionPopup: (String) -> Unit = {},
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleVpnProxy: () -> Unit,
    onToggleDataSaver: () -> Unit,
    onToggleTrackerBlocking: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onOpenReaderMode: () -> Unit,
    onOpenTranslate: () -> Unit,
    onPrintPage: () -> Unit,
    onCopyCleanLink: () -> Unit,
    onAddToHomeScreen: () -> Unit = {},
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenMediaCapture: () -> Unit,
    onOpenGrabber: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenPrivateTab: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenShields: () -> Unit,
    onClearBrowsingData: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val avatarBitmap = remember(profile.avatarPath) {
        profile.avatarPath?.takeIf { it.isNotBlank() && File(it).exists() }?.let {
            BitmapFactory.decodeFile(it)?.asImageBitmap()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(enabled = canGoBack, onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            IconButton(enabled = canGoForward, onClick = onForward) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward")
            }
            IconButton(onClick = if (isLoading) onStop else onReload) {
                Icon(
                    imageVector = if (isLoading) Icons.Filled.Close else Icons.Filled.Refresh,
                    contentDescription = if (isLoading) "Stop" else "Reload",
                )
            }
            IconButton(enabled = currentUrl.isNotBlank(), onClick = onToggleBookmark) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = if (isBookmarked) "Remove bookmark" else "Add bookmark",
                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                )
            }
            IconButton(
                enabled = currentUrl.isNotBlank(),
                onClick = {
                    val sharedUrl = if (stripTrackingParams) {
                        UrlInputResolver.stripTrackingParams(currentUrl)
                    } else {
                        currentUrl
                    }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, sharedUrl)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share link"))
                },
            ) {
                Icon(Icons.Filled.Share, contentDescription = "Share")
            }
        }

        // Orbit Profile card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape),
                ) {
                    if (avatarBitmap != null) {
                        Image(
                            bitmap = avatarBitmap,
                            contentDescription = "Profile avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.orbit_logo),
                            contentDescription = "Orbit logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "LV ${profile.level} • ${profile.activeMinutes}m active",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.clickable(onClick = onOpenBackupRestore),
                    ) {
                        Text(
                            text = if (autoBackupEnabled) "Auto backup on" else "Backup off",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
                IconButton(onClick = onClearBrowsingData) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear browsing data")
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = "Settings")
                }
            }
        }

        // 4 Circular quick-toggle tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            SheetQuickToggleCircle(
                icon = Icons.Filled.Lock,
                label = "VPN",
                active = vpnProxyEnabled,
                onClick = onToggleVpnProxy,
            )
            SheetQuickToggleCircle(
                icon = Icons.Filled.Speed,
                label = "Data Saver",
                active = dataSaverEnabled,
                onClick = onToggleDataSaver,
            )
            SheetQuickToggleCircle(
                icon = Icons.Filled.Shield,
                label = "Tracker Block",
                active = trackerBlockingEnabled,
                onClick = onToggleTrackerBlocking,
            )
            SheetQuickToggleCircle(
                icon = Icons.Filled.WbSunny,
                label = "Dark mode",
                active = darkThemeEnabled,
                onClick = onToggleDarkTheme,
            )
        }

        // 2-column action grid
        val gridRows: List<Pair<Triple<ImageVector, String, () -> Unit>, Triple<ImageVector, String, () -> Unit>?>> = listOf(
            Triple(Icons.Filled.Bookmark, "Bookmarks ($bookmarksCount)", onOpenBookmarks) to
                Triple(Icons.Filled.Download, "Downloads ($downloadsCount)", onOpenDownloads),
            Triple(Icons.Filled.History, "History ($historyCount)", onOpenHistory) to
                Triple(Icons.Filled.Explore, "Reader Mode", onOpenReaderMode),
            Triple(Icons.Filled.Search, "Find in page", onOpenFindInPage) to
                Triple(Icons.Filled.Translate, "Translate", onOpenTranslate),
            Triple(Icons.Filled.Extension, "Extensions (${installedExtensions.size})", onOpenExtensions) to
                Triple(Icons.Filled.VisibilityOff, "Private tab", onOpenPrivateTab),
            Triple(Icons.Filled.LinkOff, "Copy clean link", onCopyCleanLink) to
                Triple(Icons.Filled.Share, "Print / PDF", onPrintPage),
            Triple(Icons.Filled.VideoLibrary, "Media ($capturedMediaCount)", onOpenMediaCapture) to
                Triple(Icons.Filled.ManageSearch, "Web Grabber", onOpenGrabber),
            Triple(Icons.Filled.AddToHomeScreen, "Add to Home", onAddToHomeScreen) to null,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            gridRows.forEach { (left, right) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SheetGridActionTile(
                        icon = left.first,
                        label = left.second,
                        onClick = left.third,
                        modifier = Modifier.weight(1f),
                    )
                    if (right != null) {
                        SheetGridActionTile(
                            icon = right.first,
                            label = right.second,
                            onClick = right.third,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

        // Extensions strip
        val enabledExtensions = installedExtensions.filter { it.enabled }
        if (installedExtensions.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Extensions",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(enabledExtensions, key = { it.id }) { ext ->
                        val badgeText = extensionActions
                            .firstOrNull { it.extensionId == ext.id }
                            ?.badgeText
                            ?.takeIf { it.isNotBlank() }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.clickable { onOpenExtensionPopup(ext.id) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Extension,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = ext.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (badgeText != null) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item(key = "manage_extensions") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.clickable(onClick = onOpenExtensions),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Text(
                                    text = "Manage",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                }
            }
        }
        ListItem(
            leadingContent = { Icon(Icons.Filled.Palette, contentDescription = null) },
            headlineContent = { Text("Appearance") },
            supportingContent = { Text("Theme, palette, toolbar layout") },
            modifier = Modifier.clickable(onClick = onOpenAppearance),
        )
        ListItem(
            leadingContent = { Icon(Icons.Filled.CloudUpload, contentDescription = null) },
            headlineContent = { Text("Backup and restore") },
            supportingContent = { Text("Export, restore, and auto backup") },
            modifier = Modifier.clickable(onClick = onOpenBackupRestore),
        )
        ListItem(
            leadingContent = { Icon(Icons.Filled.Shield, contentDescription = null) },
            headlineContent = { Text("Shields & Blockers") },
            supportingContent = { Text(if (trackerBlockingEnabled) "Gecko ETP: On" else "Gecko ETP: Off") },
            modifier = Modifier.clickable(onClick = onOpenShields),
        )
        ListItem(
            leadingContent = { Icon(Icons.Filled.Settings, contentDescription = null) },
            headlineContent = { Text("Settings & About") },
            supportingContent = { Text("All preferences & GeckoView info") },
            modifier = Modifier.clickable(onClick = onOpenSettings),
        )
    }
}

@Composable
private fun SheetQuickToggleCircle(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = if (active) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            modifier = Modifier.size(52.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
        Text(
            text = if (active) "On" else "Off",
            style = MaterialTheme.typography.labelSmall,
            color = if (active) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun SheetGridActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.height(52.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private sealed interface BookmarkFolderFilter {
    data object All : BookmarkFolderFilter
    data object Root : BookmarkFolderFilter
    data class Folder(val folderId: String) : BookmarkFolderFilter
}

/**
 * Bookmarks bottom sheet list with folder organization and HTML import/export.
 */
@Composable
fun BookmarksSheetContent(
    bookmarks: List<BookmarkItem>,
    folders: List<BookmarkFolder> = emptyList(),
    onOpenUrl: (String) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onCreateFolder: (String) -> Unit = {},
    onDeleteFolder: (String) -> Unit = {},
    onMoveToFolder: (url: String, folderId: String?) -> Unit = { _, _ -> },
    onExportHtml: (Uri) -> Unit = {},
    onImportHtml: (Uri) -> Unit = {},
) {
    var selectedFilter by remember { mutableStateOf<BookmarkFolderFilter>(BookmarkFolderFilter.All) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var bookmarkToMove by remember { mutableStateOf<BookmarkItem?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html"),
    ) { uri ->
        if (uri != null) {
            onExportHtml(uri)
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportHtml(uri)
        }
    }

    val activeFilter = when (val filter = selectedFilter) {
        is BookmarkFolderFilter.Folder -> {
            if (folders.any { it.id == filter.folderId }) filter else BookmarkFolderFilter.All
        }
        else -> filter
    }
    val filteredBookmarks = remember(bookmarks, activeFilter) {
        when (activeFilter) {
            BookmarkFolderFilter.All -> bookmarks
            BookmarkFolderFilter.Root -> bookmarks.filter { it.folderId == null }
            is BookmarkFolderFilter.Folder -> bookmarks.filter { it.folderId == activeFilter.folderId }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Bookmarks (${filteredBookmarks.size})",
                style = MaterialTheme.typography.titleMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { showCreateFolderDialog = true }) {
                    Text("+ Folder")
                }
                TextButton(onClick = { importLauncher.launch(arrayOf("text/html", "*/*")) }) {
                    Text("Import HTML")
                }
                TextButton(
                    onClick = { exportLauncher.launch("orbit-bookmarks.html") },
                    enabled = bookmarks.isNotEmpty(),
                ) {
                    Text("Export HTML")
                }
            }
        }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "filter_all") {
                FilterChip(
                    selected = activeFilter == BookmarkFolderFilter.All,
                    onClick = { selectedFilter = BookmarkFolderFilter.All },
                    label = { Text("All") },
                )
            }
            item(key = "filter_root") {
                FilterChip(
                    selected = activeFilter == BookmarkFolderFilter.Root,
                    onClick = { selectedFilter = BookmarkFolderFilter.Root },
                    label = { Text("Root") },
                )
            }
            items(
                items = folders,
                key = { it.id },
            ) { folder ->
                FilterChip(
                    selected = activeFilter == BookmarkFolderFilter.Folder(folder.id),
                    onClick = { selectedFilter = BookmarkFolderFilter.Folder(folder.id) },
                    label = { Text(folder.name) },
                    trailingIcon = {
                        IconButton(
                            onClick = { onDeleteFolder(folder.id) },
                            modifier = Modifier.size(18.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Delete folder ${folder.name}",
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    },
                )
            }
        }

        if (filteredBookmarks.isEmpty()) {
            Text(
                text = if (bookmarks.isEmpty()) "No bookmarks yet" else "No bookmarks in this folder",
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
                    items = filteredBookmarks,
                    key = { it.url },
                ) { item ->
                    Surface(
                        onClick = { onOpenUrl(item.url) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title.ifBlank { item.url },
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.url,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { bookmarkToMove = item }) {
                                Icon(
                                    imageVector = Icons.Filled.Folder,
                                    contentDescription = "Move to folder",
                                )
                            }
                            IconButton(onClick = { onRemoveBookmark(item.url) }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Remove bookmark",
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("New Bookmark Folder") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = folderName.trim().isNotEmpty(),
                    onClick = {
                        onCreateFolder(folderName.trim())
                        showCreateFolderDialog = false
                    },
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    bookmarkToMove?.let { target ->
        AlertDialog(
            onDismissRequest = { bookmarkToMove = null },
            title = { Text("Move to Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ListItem(
                        headlineContent = { Text("Root (No folder)") },
                        modifier = Modifier.clickable {
                            onMoveToFolder(target.url, null)
                            bookmarkToMove = null
                        },
                    )
                    folders.forEach { folder ->
                        ListItem(
                            headlineContent = { Text(folder.name) },
                            leadingContent = {
                                Icon(imageVector = Icons.Filled.Folder, contentDescription = null)
                            },
                            modifier = Modifier.clickable {
                                onMoveToFolder(target.url, folder.id)
                                bookmarkToMove = null
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { bookmarkToMove = null }) {
                    Text("Close")
                }
            },
        )
    }
}

/**
 * History bottom sheet list with clear action.
 */
@Composable
fun HistorySheetContent(
    history: List<HistoryItem>,
    onOpenUrl: (String) -> Unit,
    onClearHistory: () -> Unit,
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
                text = "History (${history.size})",
                style = MaterialTheme.typography.titleMedium,
            )
            TextButton(
                onClick = onClearHistory,
                enabled = history.isNotEmpty(),
            ) {
                Text("Clear")
            }
        }

        if (history.isEmpty()) {
            Text(
                text = "No history yet",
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
                    items = history,
                    key = { "${it.url}_${it.visitedAt}" },
                ) { item ->
                    Surface(
                        onClick = { onOpenUrl(item.url) },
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
                                text = item.title.ifBlank { item.url },
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.url,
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

/**
 * Downloads bottom sheet list.
 */
@Composable
fun DownloadsSheetContent(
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

/**
 * Bottom-sheet context menu for long-pressed links or media elements.
 */
@Composable
fun ContextMenuSheetContent(
    request: EngineContextMenuRequest,
    onOpenNewTab: (String) -> Unit,
    onCopyLink: (String) -> Unit,
    onShareLink: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val targetUrl = request.linkUrl ?: request.imageUrl

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = request.title.ifBlank { "Link options" },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (targetUrl != null) {
                Text(
                    text = targetUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        if (targetUrl != null) {
            ListItem(
                headlineContent = { Text("Open in new tab") },
                leadingContent = {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                },
                modifier = Modifier.clickable { onOpenNewTab(targetUrl) },
            )
            ListItem(
                headlineContent = { Text("Copy link") },
                modifier = Modifier.clickable { onCopyLink(targetUrl) },
            )
            ListItem(
                headlineContent = { Text("Share link") },
                leadingContent = {
                    Icon(imageVector = Icons.Filled.Share, contentDescription = null)
                },
                modifier = Modifier.clickable { onShareLink(targetUrl) },
            )
        }

        ListItem(
            headlineContent = { Text("Cancel") },
            leadingContent = {
                Icon(imageVector = Icons.Filled.Close, contentDescription = null)
            },
            modifier = Modifier.clickable(onClick = onDismiss),
        )
    }
}

/**
 * Per-site connection security & quick protection sheet opened by tapping the URL bar lock icon.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SiteInfoSheetContent(
    currentUrl: String,
    isSecure: Boolean,
    isPrivate: Boolean,
    javaScriptEnabled: Boolean,
    desktopMode: Boolean,
    trackerBlocking: Boolean,
    cookiePolicy: SiteCookiePolicy = SiteCookiePolicy.DEFAULT,
    onChangeCookiePolicy: (SiteCookiePolicy) -> Unit = {},
    onToggleJavaScript: (Boolean) -> Unit,
    onToggleDesktopMode: (Boolean) -> Unit,
    onToggleTrackerBlocking: (Boolean) -> Unit,
    onOpenWebsiteBlocker: () -> Unit,
) {
    val host = remember(currentUrl) {
        if (currentUrl.isBlank() || currentUrl == "about:blank") {
            "Orbit Home"
        } else {
            Uri.parse(currentUrl).host?.takeIf { it.isNotBlank() } ?: currentUrl
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = when {
                    isPrivate -> Icons.Filled.VisibilityOff
                    isSecure -> Icons.Filled.Lock
                    else -> Icons.Filled.Warning
                },
                contentDescription = null,
                tint = if (isSecure || isPrivate) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = host,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = when {
                        isPrivate -> "Private tab • No history saved"
                        isSecure -> "Connection is secure (HTTPS)"
                        currentUrl == "about:blank" || currentUrl.isBlank() -> "Local Orbit page"
                        else -> "Connection is not encrypted"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        ListItem(
            headlineContent = { Text("Enhanced Tracker Blocking") },
            trailingContent = {
                Switch(checked = trackerBlocking, onCheckedChange = onToggleTrackerBlocking)
            },
        )
        ListItem(
            headlineContent = { Text("JavaScript") },
            trailingContent = {
                Switch(checked = javaScriptEnabled, onCheckedChange = onToggleJavaScript)
            },
        )
        ListItem(
            headlineContent = { Text("Desktop site") },
            trailingContent = {
                Switch(checked = desktopMode, onCheckedChange = onToggleDesktopMode)
            },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Site Cookies",
                style = MaterialTheme.typography.bodyLarge,
            )
            val isWebPage = currentUrl.isNotBlank() && currentUrl != "about:blank"
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SiteCookiePolicy.entries.forEach { policy ->
                    FilterChip(
                        selected = cookiePolicy == policy,
                        enabled = isWebPage,
                        onClick = { onChangeCookiePolicy(policy) },
                        label = { Text(policy.label) },
                    )
                }
            }
        }
        ListItem(
            headlineContent = { Text("Website Blocker") },
            leadingContent = {
                Icon(imageVector = Icons.Filled.Security, contentDescription = null)
            },
            modifier = Modifier.clickable(onClick = onOpenWebsiteBlocker),
        )
    }
}
