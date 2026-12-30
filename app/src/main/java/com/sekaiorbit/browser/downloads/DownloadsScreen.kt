package com.sekaiorbit.browser.downloads

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.ui.OrbitDialog
import com.sekaiorbit.browser.ui.OrbitOutlinedTextField
import com.sekaiorbit.browser.ui.OrbitSlider
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors
import com.sekaiorbit.browser.util.formatFileSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    manager: OrbitDownloadManager,
    onOpenGrabber: () -> Unit,
    onOpenMediaCapture: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOrbitColors.current
    val tasks by manager.tasks.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var urlInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var segmentsInput by remember { mutableIntStateOf(4) }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    titleContentColor = colors.onSurface
                ),
                title = { Text("Downloads") },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.iconTint)
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceVariant,
                        modifier = Modifier.padding(end = 6.dp).clickable(onClick = onOpenMediaCapture)
                    ) {
                        Text(
                            "Media",
                            color = colors.onSurface,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceVariant,
                        modifier = Modifier.padding(end = 8.dp).clickable(onClick = onOpenGrabber)
                    ) {
                        Text(
                            "Grabber",
                            color = colors.onSurface,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            ) {
                Icon(Icons.Filled.Add, contentDescription = "New download")
            }
        }
    ) { innerPadding ->
        if (tasks.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Download, contentDescription = null, tint = colors.secondaryText, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("No downloads yet", color = colors.secondaryText, fontSize = 15.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(tasks, key = { it.id }) { task ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.cardBackground,
                        modifier = Modifier.fillMaxWidth().clickable(enabled = task.status == DownloadStatus.COMPLETED && !task.localPath.isNullOrBlank()) {
                            runCatching {
                                val path = task.localPath ?: return@runCatching
                                val uri = if (path.startsWith("content://")) {
                                    Uri.parse(path)
                                } else {
                                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(path))
                                }
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, task.mimeType)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(intent)
                            }.onFailure {
                                Toast.makeText(context, "No app available to open this file", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.fileName,
                                        color = colors.onSurface,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sizeLabel = if (task.totalBytes > 0L) {
                                        "${formatFileSize(task.downloadedBytes)} / ${formatFileSize(task.totalBytes)}"
                                    } else {
                                        formatFileSize(task.downloadedBytes)
                                    }
                                    val speedLabel = if (task.status == DownloadStatus.DOWNLOADING && task.speedBytesPerSec > 0L) {
                                        " • ${formatFileSize(task.speedBytesPerSec)}/s"
                                    } else ""
                                    Text(
                                        text = "${task.status.name.lowercase().replaceFirstChar { it.uppercase() }} • $sizeLabel$speedLabel",
                                        color = colors.secondaryText,
                                        fontSize = 12.sp
                                    )
                                }
                                when (task.status) {
                                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                                        IconButton(onClick = { manager.pause(task.id) }) {
                                            Icon(Icons.Filled.Pause, contentDescription = "Pause", tint = colors.iconTint)
                                        }
                                        IconButton(onClick = { manager.cancel(task.id) }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = colors.secondaryText)
                                        }
                                    }
                                    DownloadStatus.PAUSED, DownloadStatus.FAILED -> {
                                        IconButton(onClick = { manager.resume(task.id) }) {
                                            Icon(
                                                imageVector = if (task.status == DownloadStatus.FAILED) Icons.Filled.Refresh else Icons.Filled.PlayArrow,
                                                contentDescription = "Resume",
                                                tint = colors.primary
                                            )
                                        }
                                        IconButton(onClick = { manager.remove(task.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = colors.secondaryText)
                                        }
                                    }
                                    else -> {
                                        IconButton(onClick = { manager.remove(task.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = colors.secondaryText)
                                        }
                                    }
                                }
                            }
                            if (task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.PAUSED) {
                                Spacer(Modifier.height(6.dp))
                                if (task.totalBytes > 0L) {
                                    LinearProgressIndicator(
                                        progress = { task.progressFraction },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = colors.primary
                                    )
                                } else if (task.status == DownloadStatus.DOWNLOADING) {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = colors.primary
                                    )
                                }
                            }
                            task.errorMessage?.let { err ->
                                Spacer(Modifier.height(4.dp))
                                Text(err, color = colors.colorError, fontSize = 11.sp, maxLines = 2)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        OrbitDialog(
            title = "New Download",
            onDismiss = { showAddDialog = false },
            confirmText = "Download",
            confirmEnabled = urlInput.startsWith("http://", true) || urlInput.startsWith("https://", true),
            onConfirm = {
                manager.enqueue(
                    url = urlInput.trim(),
                    fileName = nameInput.trim().ifBlank { null },
                    segments = segmentsInput
                )
                urlInput = ""
                nameInput = ""
                showAddDialog = false
            }
        ) {
            OrbitOutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                label = "Download URL",
                placeholder = "https://...",
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            )
            OrbitOutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = "File name (optional)",
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            )
            Text("Parallel segments: $segmentsInput", color = colors.onSurface, fontSize = 13.sp)
            OrbitSlider(
                value = segmentsInput.toFloat(),
                onValueChange = { segmentsInput = it.toInt().coerceIn(1, 8) },
                valueRange = 1f..8f,
                steps = 6
            )
        }
    }
}
