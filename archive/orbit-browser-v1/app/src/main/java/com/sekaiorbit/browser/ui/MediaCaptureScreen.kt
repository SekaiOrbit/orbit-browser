package com.sekaiorbit.browser.ui

import android.net.Uri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sekaiorbit.browser.engine.CapturedMediaKind
import com.sekaiorbit.browser.engine.EngineCapturedMedia

private enum class MediaCaptureFilter(
    val label: String,
    val kind: CapturedMediaKind?,
) {
    ALL("All", null),
    VIDEO("Video", CapturedMediaKind.VIDEO),
    AUDIO("Audio", CapturedMediaKind.AUDIO),
    STREAMS("Streams", CapturedMediaKind.STREAM),
    SUBTITLES("Subtitles", CapturedMediaKind.SUBTITLE),
}

/**
 * Bottom sheet displaying captured media, stream, and subtitle URLs with
 * kind filtering, ADM download enqueueing, and external player launch actions.
 */
@Composable
fun MediaCaptureSheetContent(
    items: List<EngineCapturedMedia>,
    onDownloadAdm: (EngineCapturedMedia) -> Unit,
    onOpenInPlayer: (EngineCapturedMedia) -> Unit,
    onClear: () -> Unit,
) {
    var selectedFilter by remember { mutableStateOf(MediaCaptureFilter.ALL) }
    val filteredItems = remember(items, selectedFilter) {
        val targetKind = selectedFilter.kind
        if (targetKind == null) items else items.filter { it.kind == targetKind }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Media Capture (${items.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            TextButton(
                enabled = items.isNotEmpty(),
                onClick = onClear,
            ) {
                Text("Clear")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MediaCaptureFilter.entries.forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter.label) },
                )
            }
        }

        if (filteredItems.isEmpty()) {
            Text(
                text = if (items.isEmpty()) {
                    "No media streams detected yet. Play or open a video/audio page."
                } else {
                    "No ${selectedFilter.label.lowercase()} streams detected."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 20.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                items(
                    items = filteredItems,
                    key = { "${it.kind.name}:${it.url}" },
                ) { item ->
                    MediaCaptureItemCard(
                        item = item,
                        onDownloadAdm = { onDownloadAdm(item) },
                        onOpenInPlayer = { onOpenInPlayer(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaCaptureItemCard(
    item: EngineCapturedMedia,
    onDownloadAdm: () -> Unit,
    onOpenInPlayer: () -> Unit,
) {
    val displayName = remember(item.title, item.url) {
        deriveMediaDisplayName(item)
    }
    val (badgeLabel, badgeContainerColor, badgeContentColor) = when (item.kind) {
        CapturedMediaKind.VIDEO -> Triple(
            "Video",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        CapturedMediaKind.AUDIO -> Triple(
            "Audio",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
        )
        CapturedMediaKind.STREAM -> Triple(
            "Stream",
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
        )
        CapturedMediaKind.SUBTITLE -> Triple(
            "Subtitle",
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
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
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeContainerColor,
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeContentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                if (item.mimeType.isNotBlank()) {
                    Text(
                        text = item.mimeType,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onDownloadAdm,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "Download (ADM)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onOpenInPlayer,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "Play / External",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun deriveMediaDisplayName(item: EngineCapturedMedia): String {
    val cleanTitle = item.title.trim()
    if (cleanTitle.isNotBlank()) return cleanTitle
    val segment = runCatching { Uri.parse(item.url).lastPathSegment }
        .getOrNull()
        ?.trim()
        .orEmpty()
    return segment.ifBlank { item.url }
}
