package com.sekaiorbit.browser.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sekaiorbit.browser.data.GrabbedItem
import com.sekaiorbit.browser.data.GrabberCategory
import com.sekaiorbit.browser.data.GrabberState
import java.util.Locale

private enum class MinSizeFilter(val label: String, val minBytes: Long) {
    ANY("Any", 0L),
    KB_100(">100KB", 100L * 1024L),
    MB_1(">1MB", 1024L * 1024L),
    MB_10(">10MB", 10L * 1024L * 1024L),
}

/**
 * Bottom sheet content for crawling a page and batch-queueing discovered resources into ADM.
 */
@Composable
fun WebGrabberSheetContent(
    initialUrl: String,
    state: GrabberState,
    onScan: (url: String, depth: Int) -> Unit,
    onStop: () -> Unit,
    onDownloadItems: (items: List<GrabbedItem>, startPaused: Boolean) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    var urlInput by remember(initialUrl) {
        mutableStateOf(if (initialUrl == "about:blank") "" else initialUrl)
    }
    var selectedDepth by remember { mutableIntStateOf(state.depth.coerceIn(1, 3)) }
    var selectedCategory by remember { mutableStateOf(GrabberCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var customExtensionsText by remember { mutableStateOf("") }
    var minSizeFilter by remember { mutableStateOf(MinSizeFilter.ANY) }
    var selectedUrls by remember { mutableStateOf(setOf<String>()) }
    var previewItem by remember { mutableStateOf<GrabbedItem?>(null) }

    val customExtensions = remember(customExtensionsText) {
        customExtensionsText
            .split(',', ';', ' ')
            .map { it.trim().removePrefix(".").lowercase(Locale.US) }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    val filteredItems = remember(
        state.items,
        selectedCategory,
        searchQuery,
        customExtensions,
        minSizeFilter,
    ) {
        val trimmedQuery = searchQuery.trim()
        state.items.filter { item ->
            val matchesCategory =
                selectedCategory == GrabberCategory.ALL || item.category == selectedCategory
            val matchesQuery = trimmedQuery.isEmpty() ||
                item.fileName.contains(trimmedQuery, ignoreCase = true) ||
                item.url.contains(trimmedQuery, ignoreCase = true) ||
                item.extension.contains(trimmedQuery, ignoreCase = true)
            val matchesExtension = customExtensions.isEmpty() ||
                item.extension.lowercase(Locale.US) in customExtensions
            val matchesSize = minSizeFilter.minBytes == 0L ||
                (item.sizeBytes > 0L && item.sizeBytes >= minSizeFilter.minBytes)
            matchesCategory && matchesQuery && matchesExtension && matchesSize
        }
    }

    val selectedItems = remember(filteredItems, selectedUrls) {
        filteredItems.filter { it.url in selectedUrls }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Web Grabber",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )

        OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            label = { Text("Target URL") },
            placeholder = { Text("https://example.com") },
            singleLine = true,
            trailingIcon = {
                if (urlInput.isNotEmpty()) {
                    IconButton(onClick = { urlInput = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear URL")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    if (!state.isScanning && urlInput.isNotBlank()) {
                        onScan(urlInput, selectedDepth)
                    }
                },
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Depth",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            listOf(1, 2, 3).forEach { depth ->
                FilterChip(
                    selected = selectedDepth == depth,
                    onClick = { selectedDepth = depth },
                    label = { Text("$depth") },
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (state.isScanning) {
                FilledTonalButton(onClick = onStop) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Stop")
                }
            } else {
                Button(
                    enabled = urlInput.isNotBlank(),
                    onClick = {
                        selectedUrls = emptySet()
                        onScan(urlInput, selectedDepth)
                    },
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scan")
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Scanned ${state.pagesScanned} pages • ${state.items.size} resources",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.isScanning) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            val errorText = state.error
            if (!errorText.isNullOrBlank()) {
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        // Category filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            GrabberCategory.entries.forEach { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(category.label) },
                )
            }
        }

        // Search and custom extension filters
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                singleLine = true,
                modifier = Modifier.weight(1.2f),
            )
            OutlinedTextField(
                value = customExtensionsText,
                onValueChange = { customExtensionsText = it },
                label = { Text("Ext (mp4, pdf)") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        // Minimum size chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Min size:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MinSizeFilter.entries.forEach { sizeOption ->
                FilterChip(
                    selected = minSizeFilter == sizeOption,
                    onClick = { minSizeFilter = sizeOption },
                    label = { Text(sizeOption.label) },
                )
            }
        }

        // Batch action bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val allFilteredSelected =
                filteredItems.isNotEmpty() && filteredItems.all { it.url in selectedUrls }
            TextButton(
                enabled = filteredItems.isNotEmpty(),
                onClick = {
                    selectedUrls = if (allFilteredSelected) {
                        emptySet()
                    } else {
                        filteredItems.mapTo(LinkedHashSet()) { it.url }
                    }
                },
            ) {
                Text(if (allFilteredSelected) "Clear" else "Select All")
            }
            if (selectedUrls.isNotEmpty() && !allFilteredSelected) {
                TextButton(onClick = { selectedUrls = emptySet() }) {
                    Text("Clear")
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            OutlinedButton(
                enabled = selectedItems.isNotEmpty(),
                onClick = { onDownloadItems(selectedItems, true) },
            ) {
                Icon(
                    imageVector = Icons.Filled.Pause,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Paused")
            }
            Button(
                enabled = selectedItems.isNotEmpty(),
                onClick = { onDownloadItems(selectedItems, false) },
            ) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Download (${selectedItems.size})")
            }
        }

        // Discovered resources list
        if (filteredItems.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (state.items.isEmpty()) {
                        "Enter a URL and tap Scan to discover downloadable resources."
                    } else {
                        "No resources match the current filters."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                items(
                    items = filteredItems,
                    key = { it.url },
                ) { item ->
                    val checked = item.url in selectedUrls
                    GrabbedItemCard(
                        item = item,
                        checked = checked,
                        onToggleChecked = {
                            selectedUrls = if (checked) {
                                selectedUrls - item.url
                            } else {
                                selectedUrls + item.url
                            }
                        },
                        onPreview = { previewItem = item },
                    )
                }
            }
        }
    }

    val currentPreview = previewItem
    if (currentPreview != null) {
        GrabbedItemPreviewDialog(
            item = currentPreview,
            onDismiss = { previewItem = null },
            onOpenInTab = {
                previewItem = null
                onOpenUrl(currentPreview.url)
            },
        )
    }
}

@Composable
private fun GrabbedItemCard(
    item: GrabbedItem,
    checked: Boolean,
    onToggleChecked: () -> Unit,
    onPreview: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleChecked),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = { onToggleChecked() },
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = item.category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    if (item.sizeBytes > 0L) {
                        Text(
                            text = formatGrabberSize(item.sizeBytes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = onPreview) {
                Icon(
                    imageVector = Icons.Filled.Visibility,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Preview")
            }
        }
    }
}

@Composable
private fun GrabbedItemPreviewDialog(
    item: GrabbedItem,
    onDismiss: () -> Unit,
    onOpenInTab: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = item.fileName,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category: ${item.category.label}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (item.sizeBytes > 0L) {
                    Text(
                        text = "Size: ${formatGrabberSize(item.sizeBytes)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(
                    text = "URL: ${item.url}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(onClick = onOpenInTab) {
                Text("Open in Tab")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

private fun formatGrabberSize(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    return when {
        safe < 1024L -> "$safe B"
        safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
        safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
        else -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
    }
}
