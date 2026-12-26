package com.sekaiorbit.browser.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.branding.AppBranding
import com.sekaiorbit.browser.data.OrbitLogEntry
import com.sekaiorbit.browser.data.OrbitLogLevel
import com.sekaiorbit.browser.data.OrbitLogger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LogFilter(val label: String) {
    ALL("All"),
    ADBLOCK("Adblock"),
    NAV("Nav"),
    ERRORS("Errors"),
}

/**
 * Live diagnostic log viewer with category filtering, search, copy, share, and `.txt` export.
 */
@Composable
fun LogsScreenContent(
    engineVersion: String,
    adblockSummary: String,
) {
    val context = LocalContext.current
    val allLogs by OrbitLogger.logs.collectAsState()
    var filter by remember { mutableStateOf(LogFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var autoScroll by remember { mutableStateOf(true) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val exportHeader = remember(engineVersion, adblockSummary) {
        "${AppBranding.APP_NAME} Diagnostics | GeckoView $engineVersion | $adblockSummary"
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            val result = runCatching {
                val text = OrbitLogger.exportText(exportHeader)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(text.toByteArray(Charsets.UTF_8))
                } ?: error("Unable to open output stream")
            }
            statusMessage = if (result.isSuccess) {
                "Logs exported (${allLogs.size} entries)"
            } else {
                "Export failed: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    val filteredLogs = remember(allLogs, filter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allLogs.filter { entry ->
            val matchesFilter = when (filter) {
                LogFilter.ALL -> true
                LogFilter.ADBLOCK -> entry.tag.contains("Adblock", ignoreCase = true) ||
                    entry.tag.contains("FilterList", ignoreCase = true) ||
                    entry.tag.contains("WebReq", ignoreCase = true) ||
                    entry.level == OrbitLogLevel.BLOCK
                LogFilter.NAV -> entry.tag.contains("Nav", ignoreCase = true) ||
                    entry.tag.contains("Engine", ignoreCase = true)
                LogFilter.ERRORS -> entry.level == OrbitLogLevel.ERROR ||
                    entry.level == OrbitLogLevel.WARN
            }
            val matchesQuery = q.isEmpty() ||
                entry.message.lowercase().contains(q) ||
                entry.tag.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(filteredLogs.size, autoScroll) {
        if (autoScroll && filteredLogs.isNotEmpty()) {
            listState.scrollToItem(filteredLogs.lastIndex)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${filteredLogs.size} / ${allLogs.size} entries",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = if (autoScroll) "Live tailing on" else "Live tailing paused",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { autoScroll = !autoScroll }) {
                    Icon(
                        imageVector = if (autoScroll) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (autoScroll) "Pause live scroll" else "Resume live scroll",
                    )
                }
                IconButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Orbit Logs", OrbitLogger.exportText(exportHeader)))
                        statusMessage = "Copied ${allLogs.size} log entries"
                    },
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy logs")
                }
                IconButton(
                    onClick = {
                        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
                        exportLauncher.launch("orbit-logs-$stamp.txt")
                    },
                ) {
                    Icon(Icons.Filled.Download, contentDescription = "Export .txt")
                }
                IconButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Orbit Browser Logs")
                            putExtra(Intent.EXTRA_TEXT, OrbitLogger.exportText(exportHeader))
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share logs"))
                    },
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Share logs")
                }
                IconButton(
                    onClick = {
                        OrbitLogger.clear()
                        statusMessage = "Logs cleared"
                    },
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Clear logs")
                }
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = statusMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LogFilter.entries.forEach { item ->
                FilterChip(
                    selected = filter == item,
                    onClick = { filter = item },
                    label = { Text(item.label, maxLines = 1, softWrap = false) },
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Filter logs (e.g. youtube, adblock, error)...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            if (filteredLogs.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "No matching logs yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filteredLogs, key = { it.id }) { entry ->
                        LogEntryRow(entry)
                    }
                }
            }
        }
    }
}

@Composable
private fun LogEntryRow(entry: OrbitLogEntry) {
    val levelColor = when (entry.level) {
        OrbitLogLevel.ERROR -> MaterialTheme.colorScheme.error
        OrbitLogLevel.WARN -> MaterialTheme.colorScheme.tertiary
        OrbitLogLevel.BLOCK -> MaterialTheme.colorScheme.secondary
        OrbitLogLevel.ALLOW -> MaterialTheme.colorScheme.primary
        OrbitLogLevel.INFO -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "${entry.timestamp} [${entry.level.label}] [${entry.tag}]",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = levelColor,
        )
        Text(
            text = entry.message,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
