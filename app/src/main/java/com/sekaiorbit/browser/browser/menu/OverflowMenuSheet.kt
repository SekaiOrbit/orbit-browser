package com.sekaiorbit.browser.browser.menu

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.ui.OrbitSwitch
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverflowMenuSheet(
    canGoBack: Boolean,
    canGoForward: Boolean,
    isBookmarked: Boolean,
    isDesktopMode: Boolean,
    hasUrl: Boolean,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onNewTab: () -> Unit,
    onNewIncognitoTab: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenBlocker: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalOrbitColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.popupBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.cardBackground,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(onClick = { onBack(); onDismiss() }, enabled = canGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.iconTint)
                    }
                    IconButton(onClick = { onForward(); onDismiss() }, enabled = canGoForward) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward", tint = colors.iconTint)
                    }
                    IconButton(onClick = { onReload(); onDismiss() }, enabled = hasUrl) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reload", tint = colors.iconTint)
                    }
                    IconButton(onClick = { onToggleBookmark(); onDismiss() }, enabled = hasUrl) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (isBookmarked) colors.primary else colors.iconTint
                        )
                    }
                    IconButton(onClick = { onShare(); onDismiss() }, enabled = hasUrl) {
                        Icon(Icons.Filled.Share, contentDescription = "Share", tint = colors.iconTint)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            MenuRow(Icons.Filled.Add, "New tab") { onNewTab(); onDismiss() }
            MenuRow(Icons.Filled.VisibilityOff, "New private tab") { onNewIncognitoTab(); onDismiss() }
            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 4.dp))
            MenuRow(Icons.Filled.Bookmarks, "Bookmarks") { onOpenBookmarks(); onDismiss() }
            MenuRow(Icons.Filled.History, "History") { onOpenHistory(); onDismiss() }
            MenuRow(Icons.Filled.Download, "Downloads") { onOpenDownloads(); onDismiss() }
            MenuRow(Icons.Filled.Shield, "Website Blocker") { onOpenBlocker(); onDismiss() }
            MenuRow(Icons.Filled.Extension, "Extensions") { onOpenExtensions(); onDismiss() }
            if (hasUrl) {
                MenuRow(Icons.Filled.FindInPage, "Find in page") { onOpenFindInPage(); onDismiss() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleDesktopMode(); onDismiss() }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Filled.DesktopWindows, contentDescription = null, tint = colors.iconTint)
                    Text("Desktop site", color = colors.onSurface, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    OrbitSwitch(checked = isDesktopMode)
                }
            }
            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 4.dp))
            MenuRow(Icons.Filled.Settings, "Settings") { onOpenSettings(); onDismiss() }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val colors = LocalOrbitColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.iconTint)
        Text(label, color = colors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Normal)
    }
}
