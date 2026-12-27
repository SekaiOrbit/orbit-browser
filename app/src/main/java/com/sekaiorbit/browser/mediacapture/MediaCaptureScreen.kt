package com.sekaiorbit.browser.mediacapture

import android.content.Intent
import android.widget.Toast
import com.sekaiorbit.browser.media.OrbitVideoPlayerActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.downloads.OrbitDownloadManager
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaCaptureScreen(
    items: List<CapturedMediaItem>,
    downloadManager: OrbitDownloadManager,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOrbitColors.current

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    titleContentColor = colors.onSurface
                ),
                title = { Text("Captured Media") },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.iconTint)
                    }
                },
                actions = {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear", tint = colors.iconTint)
                    }
                }
            )
        }
    ) { innerPadding ->
        if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("No media streams detected on this page yet", color = colors.secondaryText, fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items, key = { it.url }) { media ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.cardBackground,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = media.title.ifBlank { media.kind.name },
                                    color = colors.onSurface,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${media.kind.name} • ${media.url}",
                                    color = colors.secondaryText,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(context, OrbitVideoPlayerActivity::class.java)
                                            .putExtra(OrbitVideoPlayerActivity.EXTRA_URL, media.url)
                                    )
                                }
                            }) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = colors.iconTint)
                            }
                            IconButton(onClick = {
                                downloadManager.enqueue(url = media.url, mimeType = media.mimeType.ifBlank { "video/mp4" })
                                Toast.makeText(context, "Added to Downloads", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Filled.Download, contentDescription = "Download", tint = colors.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
