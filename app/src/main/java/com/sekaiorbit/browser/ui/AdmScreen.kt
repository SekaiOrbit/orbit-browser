package com.sekaiorbit.browser.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sekaiorbit.browser.data.AdmConfig
import com.sekaiorbit.browser.data.AdmStatus
import com.sekaiorbit.browser.data.AdmTask
import java.util.Locale

private val ADM_THREAD_OPTIONS = listOf(1, 2, 4, 8)
private val ADM_SPEED_OPTIONS = listOf(
    0 to "Unlimited",
    512 to "512 KB/s",
    1024 to "1 MB/s",
    2048 to "2 MB/s",
    5120 to "5 MB/s",
)
private val ADM_DELAY_OPTIONS = listOf(
    0 to "Now",
    5 to "5m",
    15 to "15m",
    30 to "30m",
    60 to "60m",
)

/**
 * Sheet content for the Advanced Download Manager (ADM) queue, configuration,
 * and multi-part task controls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdmSheetContent(
    tasks: List<AdmTask>,
    config: AdmConfig,
    onUpdateConfig: ((AdmConfig) -> AdmConfig) -> Unit,
    onAddUrl: (url: String, threads: Int, startPaused: Boolean, delayMinutes: Int) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRemove: (String) -> Unit,
    onOpen: (String) -> Unit,
    onPickFolder: (Uri) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            onPickFolder(uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ADM Queue (${tasks.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Multi-part downloads & scheduling",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalButton(onClick = { showAddDialog = true }) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add URL")
            }
        }

        AdmConfigCard(
            config = config,
            onUpdateConfig = onUpdateConfig,
            onChooseFolder = { folderPicker.launch(null) },
        )

        if (tasks.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "No ADM downloads yet",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = "Tap + Add URL or choose Download with ADM from any link.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                items(
                    items = tasks,
                    key = { it.id },
                ) { task ->
                    AdmTaskCard(
                        task = task,
                        onPause = { onPause(task.id) },
                        onResume = { onResume(task.id) },
                        onCancel = { onCancel(task.id) },
                        onRemove = { onRemove(task.id) },
                        onOpen = { onOpen(task.id) },
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddAdmUrlDialog(
            defaultThreads = config.defaultThreads,
            onDismiss = { showAddDialog = false },
            onConfirm = { url, threads, startPaused, delayMinutes ->
                onAddUrl(url, threads, startPaused, delayMinutes)
                showAddDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdmConfigCard(
    config: AdmConfig,
    onUpdateConfig: ((AdmConfig) -> AdmConfig) -> Unit,
    onChooseFolder: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Threads",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ADM_THREAD_OPTIONS.forEach { count ->
                    FilterChip(
                        selected = config.defaultThreads == count,
                        onClick = {
                            onUpdateConfig { it.copy(defaultThreads = count) }
                        },
                        label = { Text("$count") },
                    )
                }
            }

            Text(
                text = "Speed Limit",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ADM_SPEED_OPTIONS.forEach { (kbps, label) ->
                    FilterChip(
                        selected = config.speedLimitKbps == kbps,
                        onClick = {
                            onUpdateConfig { it.copy(speedLimitKbps = kbps) }
                        },
                        label = { Text(label) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Custom Folder",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = formatFolderSummary(config.customFolderUri),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onChooseFolder) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick")
                    }
                    if (config.customFolderUri != null) {
                        TextButton(
                            onClick = {
                                onUpdateConfig { it.copy(customFolderUri = null) }
                            },
                        ) {
                            Text("Clear")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdmTaskCard(
    task: AdmTask,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit,
    onOpen: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = task.fileName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                AdmBadge(text = "${task.threads}T")
                AdmBadge(text = formatAdmStatus(task.status))
            }

            if (task.totalBytes > 0L) {
                val progress = (task.downloadedBytes.toFloat() / task.totalBytes.toFloat())
                    .coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                )
            } else if (task.status == AdmStatus.DOWNLOADING) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                )
            }

            val sizeText = buildString {
                append(formatAdmBytes(task.downloadedBytes))
                append(" / ")
                append(if (task.totalBytes > 0L) formatAdmBytes(task.totalBytes) else "Unknown")
                if (task.status == AdmStatus.DOWNLOADING && task.speedBytesPerSec > 0L) {
                    append(" • ")
                    append(formatAdmSpeed(task.speedBytesPerSec))
                }
            }
            Text(
                text = sizeText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            task.error?.takeIf { it.isNotBlank() }?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                when (task.status) {
                    AdmStatus.DOWNLOADING, AdmStatus.QUEUED, AdmStatus.SCHEDULED -> {
                        FilledTonalButton(onClick = onPause) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pause")
                        }
                        OutlinedButton(onClick = onCancel) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Cancel")
                        }
                    }

                    AdmStatus.PAUSED, AdmStatus.FAILED -> {
                        FilledTonalButton(onClick = onResume) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Resume")
                        }
                        OutlinedButton(onClick = onCancel) {
                            Text("Cancel")
                        }
                        TextButton(onClick = onRemove) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Remove")
                        }
                    }

                    AdmStatus.COMPLETED -> {
                        Button(onClick = onOpen) {
                            Text("Open")
                        }
                        TextButton(onClick = onRemove) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Remove")
                        }
                    }

                    AdmStatus.CANCELED -> {
                        TextButton(onClick = onRemove) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Remove")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdmBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddAdmUrlDialog(
    defaultThreads: Int,
    onDismiss: () -> Unit,
    onConfirm: (url: String, threads: Int, startPaused: Boolean, delayMinutes: Int) -> Unit,
) {
    var urlInput by remember { mutableStateOf("") }
    var selectedThreads by remember(defaultThreads) {
        mutableIntStateOf(defaultThreads.coerceIn(1, 8))
    }
    var selectedDelayMinutes by remember { mutableIntStateOf(0) }
    var startPaused by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add ADM Download") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Download URL") },
                    placeholder = { Text("https://example.com/file.zip") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "Threads",
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ADM_THREAD_OPTIONS.forEach { count ->
                        FilterChip(
                            selected = selectedThreads == count,
                            onClick = { selectedThreads = count },
                            label = { Text("$count") },
                        )
                    }
                }

                Text(
                    text = "Schedule Delay",
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ADM_DELAY_OPTIONS.forEach { (minutes, label) ->
                        FilterChip(
                            selected = selectedDelayMinutes == minutes,
                            onClick = { selectedDelayMinutes = minutes },
                            label = { Text(label) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Start paused",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = startPaused,
                        onCheckedChange = { startPaused = it },
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = urlInput.isNotBlank(),
                onClick = {
                    onConfirm(urlInput.trim(), selectedThreads, startPaused, selectedDelayMinutes)
                },
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

private fun formatAdmStatus(status: AdmStatus): String = when (status) {
    AdmStatus.QUEUED -> "Queued"
    AdmStatus.SCHEDULED -> "Scheduled"
    AdmStatus.DOWNLOADING -> "Downloading"
    AdmStatus.PAUSED -> "Paused"
    AdmStatus.COMPLETED -> "Completed"
    AdmStatus.FAILED -> "Failed"
    AdmStatus.CANCELED -> "Canceled"
}

private fun formatFolderSummary(folderUri: String?): String {
    if (folderUri.isNullOrBlank()) return "Default: Orbit/Downloads"
    val parsed = runCatching { Uri.parse(folderUri) }.getOrNull()
    val segment = parsed?.lastPathSegment?.takeIf { it.isNotBlank() }
    return segment ?: folderUri
}

private fun formatAdmBytes(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    return when {
        safe < 1024L -> "$safe B"
        safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
        safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
        else -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
    }
}

private fun formatAdmSpeed(bytesPerSec: Long): String {
    val safe = bytesPerSec.coerceAtLeast(0L)
    return if (safe < 1024L * 1024L) {
        String.format(Locale.US, "%.0f KB/s", safe / 1024.0)
    } else {
        String.format(Locale.US, "%.2f MB/s", safe / (1024.0 * 1024.0))
    }
}
