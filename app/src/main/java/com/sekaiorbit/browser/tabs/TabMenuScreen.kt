package com.sekaiorbit.browser.tabs

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.engine.TabAudioState
import com.sekaiorbit.browser.ui.OrbitDialog
import com.sekaiorbit.browser.ui.OrbitDropdownMenu
import com.sekaiorbit.browser.ui.OrbitOutlinedTextField
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors
import com.sekaiorbit.browser.util.formatRelativeTimestamp
import com.sekaiorbit.browser.util.formatUrlForDisplay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabMenuScreen(
    tabs: List<TabPreview>,
    groups: List<TabGroup>,
    activeTabId: String?,
    closedTabs: List<ClosedTabRecord>,
    thumbnailProvider: (String) -> Bitmap?,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onCreateGroup: (String, String) -> Unit,
    onToggleGroupCollapsed: (String) -> Unit,
    onCloseGroup: (String) -> Unit,
    onSortTabs: (TabSortMode) -> Unit,
    onCloseAllInMode: (Boolean) -> Unit,
    onRestoreClosedTab: (ClosedTabRecord) -> Unit,
    onClearClosedTabs: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalOrbitColors.current
    var showIncognito by remember {
        mutableStateOf(tabs.firstOrNull { it.id == activeTabId }?.isIncognito ?: false)
    }
    var overflowExpanded by remember { mutableStateOf(false) }
    var showRecentlyClosed by remember { mutableStateOf(false) }
    var groupTargetTabId by remember { mutableStateOf<String?>(null) }
    var groupNameInput by remember { mutableStateOf("") }

    val filteredTabs = remember(tabs, showIncognito) {
        tabs.filter { it.isIncognito == showIncognito }
    }
    val filteredGroups = remember(groups, showIncognito) {
        groups.filter { it.isIncognito == showIncognito }
    }
    val groupMap = remember(filteredGroups) { filteredGroups.associateBy { it.id } }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    titleContentColor = colors.onSurface
                ),
                title = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !showIncognito,
                            onClick = { showIncognito = false },
                            label = { Text("Tabs (${tabs.count { !it.isIncognito }})") },
                            leadingIcon = {
                                Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                        FilterChip(
                            selected = showIncognito,
                            onClick = { showIncognito = true },
                            label = { Text("Private (${tabs.count { it.isIncognito }})") },
                            leadingIcon = {
                                Icon(Icons.Filled.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = colors.iconTint)
                    }
                },
                actions = {
                    if (closedTabs.isNotEmpty()) {
                        IconButton(onClick = { showRecentlyClosed = true }) {
                            Icon(Icons.Filled.History, contentDescription = "Recently closed", tint = colors.iconTint)
                        }
                    }
                    Box {
                        IconButton(onClick = { overflowExpanded = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Tab options", tint = colors.iconTint)
                        }
                        OrbitDropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Sort by recent", color = colors.popupText) },
                                onClick = {
                                    overflowExpanded = false
                                    onSortTabs(TabSortMode.LAST_USED)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Sort by site", color = colors.popupText) },
                                onClick = {
                                    overflowExpanded = false
                                    onSortTabs(TabSortMode.SITE)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Sort by title", color = colors.popupText) },
                                onClick = {
                                    overflowExpanded = false
                                    onSortTabs(TabSortMode.TITLE)
                                }
                            )
                            HorizontalDivider(color = colors.divider)
                            DropdownMenuItem(
                                text = { Text("Close all tabs", color = colors.colorError) },
                                leadingIcon = {
                                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = colors.colorError)
                                },
                                onClick = {
                                    overflowExpanded = false
                                    onCloseAllInMode(showIncognito)
                                }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNewTab(showIncognito) },
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            ) {
                Icon(Icons.Filled.Add, contentDescription = "New tab")
            }
        }
    ) { innerPadding ->
        if (filteredTabs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (showIncognito) Icons.Filled.VisibilityOff else Icons.Filled.Public,
                        contentDescription = null,
                        tint = colors.secondaryText,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (showIncognito) "No private tabs open" else "No tabs open",
                        color = colors.secondaryText,
                        fontSize = 15.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = { onNewTab(showIncognito) }) {
                        Text(if (showIncognito) "Open private tab" else "Open new tab")
                    }
                }
            }
        } else {
            val emittedGroups = remember { mutableSetOf<String>() }
            emittedGroups.clear()
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val renderedGroups = mutableSetOf<String>()
                filteredTabs.forEach { preview ->
                    val gid = preview.groupId
                    val grp = gid?.let { groupMap[it] }
                    if (grp != null && renderedGroups.add(grp.id)) {
                        val members = filteredTabs.filter { it.groupId == grp.id }
                        item(key = "grp_${grp.id}", span = { GridItemSpan(maxLineSpan) }) {
                            TabGroupHeaderRow(
                                group = grp,
                                memberCount = members.size,
                                onToggleCollapse = { onToggleGroupCollapsed(grp.id) },
                                onCloseGroup = { onCloseGroup(grp.id) }
                            )
                        }
                        if (!grp.collapsed) {
                            items(members, key = { it.id }) { member ->
                                TabGridCard(
                                    preview = member,
                                    isActive = member.id == activeTabId,
                                    groupColor = Color(grp.color),
                                    thumbnail = thumbnailProvider(member.id),
                                    onSelect = { onSelectTab(member.id) },
                                    onClose = { onCloseTab(member.id) },
                                    onTogglePin = { onTogglePin(member.id) },
                                    onToggleMute = { onToggleMute(member.id) },
                                    onGroup = {
                                        groupTargetTabId = member.id
                                        groupNameInput = ""
                                    }
                                )
                            }
                        }
                    } else if (grp == null) {
                        item(key = preview.id) {
                            TabGridCard(
                                preview = preview,
                                isActive = preview.id == activeTabId,
                                groupColor = null,
                                thumbnail = thumbnailProvider(preview.id),
                                onSelect = { onSelectTab(preview.id) },
                                onClose = { onCloseTab(preview.id) },
                                onTogglePin = { onTogglePin(preview.id) },
                                onToggleMute = { onToggleMute(preview.id) },
                                onGroup = {
                                    groupTargetTabId = preview.id
                                    groupNameInput = ""
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    groupTargetTabId?.let { targetId ->
        OrbitDialog(
            title = "Create Tab Group",
            onDismiss = { groupTargetTabId = null },
            confirmText = "Create",
            onConfirm = {
                onCreateGroup(targetId, groupNameInput)
                groupTargetTabId = null
            }
        ) {
            OrbitOutlinedTextField(
                value = groupNameInput,
                onValueChange = { groupNameInput = it },
                label = "Group name",
                placeholder = "Optional name",
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            )
        }
    }

    if (showRecentlyClosed) {
        ModalBottomSheet(
            onDismissRequest = { showRecentlyClosed = false },
            containerColor = colors.popupBackground
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recently Closed Tabs",
                        color = colors.onSurface,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(onClick = {
                        onClearClosedTabs()
                        showRecentlyClosed = false
                    }) {
                        Text("Clear all", color = colors.colorError)
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(closedTabs, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.cardBackground,
                            modifier = Modifier.fillMaxWidth().clickable {
                                onRestoreClosedTab(item)
                                showRecentlyClosed = false
                            }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = item.title,
                                    color = colors.onSurface,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatUrlForDisplay(item.url)} • ${formatRelativeTimestamp(item.closedAt)}",
                                    color = colors.secondaryText,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabGroupHeaderRow(
    group: TabGroup,
    memberCount: Int,
    onToggleCollapse: () -> Unit,
    onCloseGroup: () -> Unit
) {
    val colors = LocalOrbitColors.current
    val dotColor = Color(group.color)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceVariant,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggleCollapse)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = group.name.ifBlank { "Tab Group" },
                color = colors.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$memberCount",
                color = colors.secondaryText,
                fontSize = 12.sp,
                modifier = Modifier.padding(end = 6.dp)
            )
            Icon(
                imageVector = if (group.collapsed) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                contentDescription = null,
                tint = colors.iconTint,
                modifier = Modifier.size(20.dp)
            )
            IconButton(onClick = onCloseGroup, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "Close group", tint = colors.secondaryText, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun TabGridCard(
    preview: TabPreview,
    isActive: Boolean,
    groupColor: Color?,
    thumbnail: Bitmap?,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onGroup: () -> Unit
) {
    val colors = LocalOrbitColors.current
    val borderColor = when {
        isActive -> colors.primary
        groupColor != null -> groupColor
        else -> colors.divider
    }
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.cardBackground,
        modifier = Modifier
            .fillMaxWidth()
            .border(if (isActive) 2.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when {
                        preview.isPinned -> Icons.Filled.PushPin
                        preview.isIncognito -> Icons.Filled.VisibilityOff
                        else -> Icons.Filled.Public
                    },
                    contentDescription = null,
                    tint = if (isActive) colors.primary else colors.secondaryText,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = preview.title.ifBlank { "New Tab" },
                    color = colors.onSurface,
                    fontSize = 12.sp,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (preview.audioState != TabAudioState.NONE) {
                    IconButton(onClick = onToggleMute, modifier = Modifier.size(22.dp)) {
                        Icon(
                            imageVector = if (preview.audioState == TabAudioState.MUTED) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = "Mute toggle",
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = colors.secondaryText, modifier = Modifier.size(14.dp))
                    }
                    OrbitDropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(if (preview.isPinned) "Unpin" else "Pin tab", color = colors.popupText) },
                            leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null, tint = colors.iconTint) },
                            onClick = {
                                menuExpanded = false
                                onTogglePin()
                            }
                        )
                        if (preview.groupId == null && !preview.isPinned) {
                            DropdownMenuItem(
                                text = { Text("Add to new group", color = colors.popupText) },
                                leadingIcon = { Icon(Icons.Filled.CreateNewFolder, contentDescription = null, tint = colors.iconTint) },
                                onClick = {
                                    menuExpanded = false
                                    onGroup()
                                }
                            )
                        }
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(22.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = colors.secondaryText, modifier = Modifier.size(14.dp))
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
                    .background(colors.background),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = formatUrlForDisplay(preview.url).ifBlank { "New Tab" },
                        color = colors.secondaryText,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
