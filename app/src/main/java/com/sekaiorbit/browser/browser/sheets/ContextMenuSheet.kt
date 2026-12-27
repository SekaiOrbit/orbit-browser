package com.sekaiorbit.browser.browser.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.engine.ContextHit
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContextMenuSheet(
    hit: ContextHit,
    onOpenNewTab: (String) -> Unit,
    onOpenIncognitoTab: (String) -> Unit,
    onCopyUrl: (String) -> Unit,
    onShareUrl: (String) -> Unit,
    onDownloadUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalOrbitColors.current
    val primaryUrl = hit.linkUrl.ifBlank { hit.imageUrl }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.popupBackground,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.divider) }
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            if (hit.title.isNotBlank()) {
                Text(hit.title, color = colors.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(primaryUrl, color = colors.secondaryText, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = colors.divider)

            if (hit.linkUrl.isNotBlank()) {
                ContextActionRow(Icons.AutoMirrored.Filled.OpenInNew, "Open in new tab") {
                    onOpenNewTab(hit.linkUrl); onDismiss()
                }
                ContextActionRow(Icons.Filled.VisibilityOff, "Open in incognito tab") {
                    onOpenIncognitoTab(hit.linkUrl); onDismiss()
                }
                ContextActionRow(Icons.Filled.ContentCopy, "Copy link address") {
                    onCopyUrl(hit.linkUrl); onDismiss()
                }
                ContextActionRow(Icons.Filled.Share, "Share link") {
                    onShareUrl(hit.linkUrl); onDismiss()
                }
            }
            if (hit.imageUrl.isNotBlank()) {
                ContextActionRow(Icons.Filled.Download, "Save image") {
                    onDownloadUrl(hit.imageUrl); onDismiss()
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ContextActionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = LocalOrbitColors.current
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.iconTint)
        Text(label, color = colors.onSurface, fontSize = 15.sp)
    }
}
