package com.sekaiorbit.browser.browser.menu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ChromeReaderMode
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OverflowMenuSheet(
    canGoBack: Boolean,
    canGoForward: Boolean,
    isBookmarked: Boolean,
    isDesktopMode: Boolean,
    isBlockerActive: Boolean,
    hasUrl: Boolean,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onNewTab: () -> Unit,
    onNewIncognitoTab: () -> Unit,
    onSwitchProfile: () -> Unit,
    onCreateShortcut: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMediaCapture: () -> Unit,
    onOpenBlocker: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onOpenGrabber: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenReaderMode: () -> Unit = {},
    onOpenFindInPage: () -> Unit,
    onTranslatePage: () -> Unit = {},
    onOpenCookiesControl: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenCustomize: () -> Unit = onOpenSettings,
    onExitBrowser: () -> Unit
) {
    val colors = LocalOrbitColors.current
    var extensionsExpanded by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.popupBackground,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.divider) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top 5-icon Nav Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surfaceVariant),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavBarIcon(Icons.AutoMirrored.Filled.ArrowBack, "Back", canGoBack) { onBack(); onDismiss() }
                NavBarIcon(Icons.AutoMirrored.Filled.ArrowForward, "Forward", canGoForward) { onForward(); onDismiss() }
                NavBarIcon(Icons.Filled.Refresh, "Reload", hasUrl) { onReload(); onDismiss() }
                NavBarIcon(
                    if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    "Bookmark",
                    hasUrl
                ) { onToggleBookmark(); onDismiss() }
                NavBarIcon(Icons.Filled.Share, "Share", hasUrl) { onShare(); onDismiss() }
            }

            // 2x4 Rounded Square Grid (matching ClintGecko Screenshot 3)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MenuGridTile(Icons.Filled.Add, "New Tab", true, Modifier.weight(1f)) { onNewTab(); onDismiss() }
                    MenuGridTile(Icons.Filled.VisibilityOff, "New Incognito", true, Modifier.weight(1f)) { onNewIncognitoTab(); onDismiss() }
                    MenuGridTile(Icons.Filled.AccountCircle, "Switch profile", true, Modifier.weight(1f)) { onSwitchProfile(); onDismiss() }
                    MenuGridTile(Icons.AutoMirrored.Filled.ExitToApp, "Open in app", hasUrl, Modifier.weight(1f)) { onDismiss() }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MenuGridTile(Icons.Filled.AddToHomeScreen, "Create Shortcut", hasUrl, Modifier.weight(1f)) { onCreateShortcut(); onDismiss() }
                    MenuGridTile(Icons.Filled.Download, "Downloads", true, Modifier.weight(1f)) { onOpenDownloads(); onDismiss() }
                    MenuGridTile(Icons.Filled.Bookmarks, "Bookmarks", true, Modifier.weight(1f)) { onOpenBookmarks(); onDismiss() }
                    MenuGridTile(Icons.Filled.History, "History", true, Modifier.weight(1f)) { onOpenHistory(); onDismiss() }
                }
            }

            // Pill Toggles FlowRow
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MenuPillChip(Icons.Filled.PlayCircleOutline, "Media", active = true) { onOpenMediaCapture(); onDismiss() }
                MenuPillChip(Icons.Filled.Shield, "Website Blocker", active = isBlockerActive) { onOpenBlocker(); onDismiss() }
                MenuPillChip(Icons.Filled.Translate, "Translate page", active = false, enabled = hasUrl) { onTranslatePage(); onDismiss() }
                MenuPillChip(Icons.Filled.DesktopWindows, "Desktop Mode", active = isDesktopMode, enabled = hasUrl) { onToggleDesktopMode(); onDismiss() }
                MenuPillChip(Icons.Filled.DataSaverOn, "Data Saver", active = false) { onOpenSettings(); onDismiss() }
            }

            // Grouped List Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceVariant.copy(alpha = 0.65f))
                    .padding(vertical = 4.dp)
            ) {
                MenuListRow(Icons.Filled.StarOutline, "Create Favorite", enabled = hasUrl) { onToggleBookmark(); onDismiss() }
                MenuListRow(Icons.Filled.Language, "Grabber", enabled = hasUrl) { onOpenGrabber(); onDismiss() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clickable { extensionsExpanded = !extensionsExpanded }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Extension, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                    Text("Extensions", color = colors.onSurface, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(start = 14.dp))
                    Icon(
                        if (extensionsExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = colors.secondaryText
                    )
                }
                if (extensionsExpanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenExtensions(); onDismiss() }
                            .padding(start = 50.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Manage Extensions", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
                MenuListRow(Icons.AutoMirrored.Filled.ChromeReaderMode, "Reader Mode", enabled = hasUrl) { onOpenReaderMode(); onDismiss() }
                MenuListRow(Icons.Filled.FindInPage, "Find in page", enabled = hasUrl) { onOpenFindInPage(); onDismiss() }
                MenuListRow(Icons.Filled.Cookie, "Cookies Control", enabled = hasUrl) { onOpenCookiesControl(); onDismiss() }
                MenuListRow(Icons.Filled.PowerSettingsNew, "Exit Orbit", enabled = true) { onDismiss(); onExitBrowser() }
            }

            // Bottom Footer: Settings & Customize
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    onClick = { onOpenSettings(); onDismiss() },
                    color = colors.primary,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Settings", color = colors.onPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    onClick = { onOpenCustomize(); onDismiss() },
                    color = colors.surfaceVariant,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, tint = colors.iconTint, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Customize", color = colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.NavBarIcon(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalOrbitColors.current
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.weight(1f).fillMaxHeight()) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = colors.iconTint.copy(alpha = if (enabled) 1f else 0.35f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun MenuGridTile(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalOrbitColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = colors.iconTint, modifier = Modifier.size(21.dp))
        }
        Text(
            text = label,
            color = colors.onSurface,
            fontSize = 11.sp,
            maxLines = 2,
            lineHeight = 13.sp,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 5.dp)
        )
    }
}

@Composable
private fun MenuPillChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val colors = LocalOrbitColors.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = if (active) colors.primary else Color.Transparent,
        shape = RoundedCornerShape(18.dp),
        border = if (active) null else BorderStroke(1.dp, colors.divider),
        modifier = Modifier.alpha(if (enabled) 1f else 0.4f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (active) colors.onPrimary else colors.iconTint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = if (active) colors.onPrimary else colors.onSurface,
                fontSize = 13.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun MenuListRow(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalOrbitColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            color = colors.onSurface,
            fontSize = 14.sp,
            modifier = Modifier.padding(start = 14.dp)
        )
    }
}
