package com.sekaiorbit.browser.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sekaiorbit.browser.engine.EngineTab
import com.sekaiorbit.browser.engine.EngineTabsState

enum class TabLayoutMode {
    GRID,
    CAROUSEL,
    LIST,
}

/**
 * Full-screen Tab Manager with Active / Private pill toggle, search filter,
 * Grid / Carousel / List view modes, live tab thumbnails, and floating bottom bar.
 */
@Composable
fun TabsManagerOverlay(
    tabsState: EngineTabsState,
    tabThumbnails: Map<String, Bitmap>,
    onNewTab: (isPrivate: Boolean) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (EngineTab) -> Unit,
    onCloseAllTabs: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMenu: () -> Unit,
    onDismiss: () -> Unit,
) {
    val activeTabIsPrivate = tabsState.tabs
        .firstOrNull { it.id == tabsState.activeTabId }
        ?.isPrivate ?: false

    var showPrivateTabs by remember(activeTabIsPrivate) { mutableStateOf(activeTabIsPrivate) }
    var layoutMode by remember { mutableStateOf(TabLayoutMode.GRID) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val regularTabs = remember(tabsState.tabs) { tabsState.tabs.filterNot { it.isPrivate } }
    val privateTabs = remember(tabsState.tabs) { tabsState.tabs.filter { it.isPrivate } }

    val visibleTabs = remember(regularTabs, privateTabs, showPrivateTabs, searchQuery) {
        val base = if (showPrivateTabs) privateTabs else regularTabs
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            base
        } else {
            base.filter {
                it.state.title.contains(q, ignoreCase = true) ||
                    it.state.currentUrl.contains(q, ignoreCase = true)
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: [ Active (count) | Private ] pill + Search button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close tab switcher")
                }

                Spacer(modifier = Modifier.weight(1f))

                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = { showPrivateTabs = false },
                            shape = RoundedCornerShape(24.dp),
                            color = if (!showPrivateTabs) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                Color.Transparent
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .border(
                                            width = 1.4.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = RoundedCornerShape(4.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = regularTabs.size.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                                Text(
                                    text = "Active",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }

                        Surface(
                            onClick = { showPrivateTabs = true },
                            shape = RoundedCornerShape(24.dp),
                            color = if (showPrivateTabs) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                Color.Transparent
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VisibilityOff,
                                    contentDescription = "Private tabs",
                                    modifier = Modifier.size(18.dp),
                                )
                                if (privateTabs.isNotEmpty()) {
                                    Text(
                                        text = privateTabs.size.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(onClick = {
                    showSearch = !showSearch
                    if (!showSearch) searchQuery = ""
                }) {
                    Icon(Icons.Filled.Search, contentDescription = "Search tabs")
                }
            }

            if (showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter open tabs...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 8.dp),
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (visibleTabs.isEmpty()) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (showPrivateTabs) Icons.Filled.VisibilityOff else Icons.Filled.GridView,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (showPrivateTabs) "No private tabs open" else "No tabs matching filter",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    when (layoutMode) {
                        TabLayoutMode.GRID -> {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(visibleTabs, key = { it.id }) { tab ->
                                    TabPreviewCard(
                                        tab = tab,
                                        isActive = tab.id == tabsState.activeTabId,
                                        thumbnail = tabThumbnails[tab.id],
                                        onClick = { onSelectTab(tab.id) },
                                        onClose = { onCloseTab(tab) },
                                        modifier = Modifier.height(210.dp),
                                    )
                                }
                            }
                        }

                        TabLayoutMode.CAROUSEL -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 24.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    items(visibleTabs, key = { it.id }) { tab ->
                                        TabPreviewCard(
                                            tab = tab,
                                            isActive = tab.id == tabsState.activeTabId,
                                            thumbnail = tabThumbnails[tab.id],
                                            onClick = { onSelectTab(tab.id) },
                                            onClose = { onCloseTab(tab) },
                                            modifier = Modifier
                                                .width(260.dp)
                                                .height(390.dp),
                                        )
                                    }
                                }

                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(visibleTabs, key = { "mini_${it.id}" }) { tab ->
                                        val isActive = tab.id == tabsState.activeTabId
                                        Surface(
                                            onClick = { onSelectTab(tab.id) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier
                                                .size(width = 42.dp, height = 64.dp)
                                                .then(
                                                    if (isActive) {
                                                        Modifier.border(
                                                            2.dp,
                                                            MaterialTheme.colorScheme.primary,
                                                            RoundedCornerShape(8.dp),
                                                        )
                                                    } else {
                                                        Modifier
                                                    },
                                                ),
                                        ) {
                                            val thumb = tabThumbnails[tab.id]
                                            if (thumb != null) {
                                                Image(
                                                    bitmap = thumb.asImageBitmap(),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                Box(contentAlignment = Alignment.Center) {
                                                    SiteFavicon(
                                                        url = tab.state.currentUrl,
                                                        title = tab.state.title,
                                                        size = 24.dp,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        TabLayoutMode.LIST -> {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(visibleTabs, key = { it.id }) { tab ->
                                    TabListRowCard(
                                        tab = tab,
                                        isActive = tab.id == tabsState.activeTabId,
                                        thumbnail = tabThumbnails[tab.id],
                                        onClick = { onSelectTab(tab.id) },
                                        onClose = { onCloseTab(tab) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom floating bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = {
                            layoutMode = when (layoutMode) {
                                TabLayoutMode.GRID -> TabLayoutMode.CAROUSEL
                                TabLayoutMode.CAROUSEL -> TabLayoutMode.LIST
                                TabLayoutMode.LIST -> TabLayoutMode.GRID
                            }
                        }) {
                            Icon(
                                imageVector = when (layoutMode) {
                                    TabLayoutMode.GRID -> Icons.Filled.GridView
                                    TabLayoutMode.CAROUSEL -> Icons.Filled.ViewCarousel
                                    TabLayoutMode.LIST -> Icons.Filled.ViewList
                                },
                                contentDescription = "Switch tab layout",
                            )
                        }

                        IconButton(onClick = onOpenHistory) {
                            Icon(Icons.Filled.History, contentDescription = "History")
                        }

                        Surface(
                            onClick = { onNewTab(showPrivateTabs) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(54.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "New tab",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }

                        IconButton(onClick = onCloseAllTabs) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = "Close all tabs")
                        }

                        IconButton(onClick = onOpenMenu) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Menu")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabPreviewCard(
    tab: EngineTab,
    isActive: Boolean,
    thumbnail: Bitmap?,
    onClick: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val host = remember(tab.state.currentUrl) {
        if (tab.state.currentUrl == "about:blank" || tab.state.currentUrl.isBlank()) {
            "Start page"
        } else {
            Uri.parse(tab.state.currentUrl).host ?: tab.state.currentUrl
        }
    }
    val title = tab.state.title.ifBlank { host }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isActive) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp))
                } else {
                    Modifier
                },
            ),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, top = 6.dp, bottom = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (tab.isPrivate) {
                    Icon(
                        imageVector = Icons.Filled.VisibilityOff,
                        contentDescription = "Private",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    SiteFavicon(
                        url = tab.state.currentUrl,
                        title = title,
                        size = 20.dp,
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close tab",
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 6.dp, end = 6.dp, bottom = 6.dp),
            ) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail.asImageBitmap(),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SiteFavicon(
                                url = tab.state.currentUrl,
                                title = title,
                                size = 36.dp,
                            )
                            Text(
                                text = host,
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

@Composable
private fun TabListRowCard(
    tab: EngineTab,
    isActive: Boolean,
    thumbnail: Bitmap?,
    onClick: () -> Unit,
    onClose: () -> Unit,
) {
    val title = tab.state.title.ifBlank {
        if (tab.state.currentUrl == "about:blank" || tab.state.currentUrl.isBlank()) {
            "Start page"
        } else {
            tab.state.currentUrl
        }
    }
    val subtitle = if (tab.state.currentUrl == "about:blank" || tab.state.currentUrl.isBlank()) {
        if (tab.isPrivate) "Private tab" else "New tab"
    } else {
        tab.state.currentUrl
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(56.dp),
            ) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        SiteFavicon(
                            url = tab.state.currentUrl,
                            title = title,
                            size = 32.dp,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Close tab")
            }
        }
    }
}
