package com.sekaiorbit.browser.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WrapText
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
    GECKO("Gecko/Sys"),
    ERRORS("Errors"),
}

/**
 * Android Studio / VS Code style live diagnostic log console with line-number gutter,
 * wrap/horizontal-scroll toggle, logcat stream, category filters, search, and `.txt` export.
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
    var wrapLines by remember { mutableStateOf(true) }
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
                LogFilter.GECKO -> entry.isLogcat ||
                    entry.tag.contains("Gecko", ignoreCase = true)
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${filteredLogs.size} / ${allLogs.size} lines",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        text = if (autoScroll) "Live • Logcat + App" else "Paused • Logcat + App",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { wrapLines = !wrapLines }) {
                        Icon(
                            imageVector = Icons.Filled.WrapText,
                            contentDescription = if (wrapLines) "Switch to horizontal scroll" else "Wrap lines",
                            tint = if (wrapLines) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
                            statusMessage = "Copied ${allLogs.size} log lines"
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
        }

        if (!statusMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = statusMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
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
            placeholder = { Text("Search logs (e.g. youtube, adblock, error, Gecko)...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF14161A),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            if (filteredLogs.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Waiting for log output...",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = Color(0xFF8E95A2),
                    )
                }
            } else {
                val hScroll = rememberScrollState()
                SelectionContainer {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (wrapLines) Modifier else Modifier.horizontalScroll(hScroll))
                            .padding(vertical = 8.dp),
                    ) {
                        itemsIndexed(filteredLogs, key = { _, e -> e.id }) { index, entry ->
                            CodeEditorLogLine(
                                lineNumber = index + 1,
                                entry = entry,
                                wrapLines = wrapLines,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeEditorLogLine(
    lineNumber: Int,
    entry: OrbitLogEntry,
    wrapLines: Boolean,
) {
    val (badgeBg, badgeFg) = when (entry.level) {
        OrbitLogLevel.ERROR -> Color(0xFF5C1D24) to Color(0xFFFF8A8A)
        OrbitLogLevel.WARN -> Color(0xFF4F3B12) to Color(0xFFFFD479)
        OrbitLogLevel.BLOCK -> Color(0xFF4A2040) to Color(0xFFF3A7E3)
        OrbitLogLevel.ALLOW -> Color(0xFF18422C) to Color(0xFF8CE99A)
        OrbitLogLevel.INFO -> Color(0xFF1C3654) to Color(0xFF8AC4FF)
        OrbitLogLevel.DEBUG -> Color(0xFF282D37) to Color(0xFFB5BDCB)
        OrbitLogLevel.VERBOSE -> Color(0xFF21242B) to Color(0xFF8E95A2)
    }

    Row(
        modifier = Modifier
            .then(if (wrapLines) Modifier.fillMaxWidth() else Modifier)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = lineNumber.toString().padStart(4, ' '),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = Color(0xFF5E6573),
            modifier = Modifier.width(34.dp),
        )
        Text(
            text = entry.level.label.padEnd(5, ' '),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = badgeFg,
            modifier = Modifier
                .background(badgeBg, RoundedCornerShape(4.dp))
                .padding(horizontal = 5.dp, vertical = 1.dp),
        )
        Text(
            text = "${entry.timestamp} ${entry.tag}: ${entry.message}",
            fontFamily = FontFamily.Monospace,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            color = if (entry.level == OrbitLogLevel.ERROR) Color(0xFFFFB4B4) else Color(0xFFE3E7EE),
            softWrap = wrapLines,
        )
    }
}
