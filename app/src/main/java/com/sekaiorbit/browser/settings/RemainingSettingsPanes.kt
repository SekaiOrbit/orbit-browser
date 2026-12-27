package com.sekaiorbit.browser.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.ui.OrbitSlider
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors

@Composable
internal fun SiteSettingsPane() {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }

    var camera by remember { mutableStateOf(prefs.getString("perm_camera", "ask") ?: "ask") }
    var mic by remember { mutableStateOf(prefs.getString("perm_mic", "ask") ?: "ask") }
    var location by remember { mutableStateOf(prefs.getString("perm_location", "ask") ?: "ask") }
    var notifications by remember { mutableStateOf(prefs.getString("perm_notifications", "ask") ?: "ask") }
    var clipboard by remember { mutableStateOf(prefs.getString("perm_clipboard", "ask") ?: "ask") }
    var openInApp by remember { mutableStateOf(prefs.getString("perm_open_in_app", "ask") ?: "ask") }
    var desktopSave by remember { mutableStateOf(prefs.getString("desktop_mode_save_state", "save") ?: "save") }

    var activeDialog by remember { mutableStateOf<String?>(null) }
    val permOptions = listOf("ask" to "Ask every time", "allow" to "Allow", "block" to "Block")
    val desktopOptions = listOf("save" to "Remember per tab", "always" to "Always Desktop", "off" to "Always Mobile")

    Column {
        SettingsSectionTitle("Permissions")
        GroupedSettingsCard {
            SettingsNavRow(Icons.Filled.CameraAlt, "Camera", permOptions.firstOrNull { it.first == camera }?.second ?: "Ask every time") { activeDialog = "camera" }
            SettingsRowDivider()
            SettingsNavRow(Icons.Filled.Mic, "Microphone", permOptions.firstOrNull { it.first == mic }?.second ?: "Ask every time") { activeDialog = "mic" }
            SettingsRowDivider()
            SettingsNavRow(Icons.Filled.LocationOn, "Location", permOptions.firstOrNull { it.first == location }?.second ?: "Ask every time") { activeDialog = "location" }
            SettingsRowDivider()
            SettingsNavRow(Icons.Filled.Notifications, "Notifications", permOptions.firstOrNull { it.first == notifications }?.second ?: "Ask every time") { activeDialog = "notifications" }
            SettingsRowDivider()
            SettingsNavRow(Icons.Filled.ContentPaste, "Clipboard", permOptions.firstOrNull { it.first == clipboard }?.second ?: "Ask every time") { activeDialog = "clipboard" }
        }

        SettingsSectionTitle("Behavior")
        GroupedSettingsCard {
            SettingsNavRow(Icons.Filled.OpenInNew, "Open links in external apps", permOptions.firstOrNull { it.first == openInApp }?.second ?: "Ask every time") { activeDialog = "open_in_app" }
            SettingsRowDivider()
            SettingsNavRow(Icons.Filled.DesktopWindows, "Desktop mode", desktopOptions.firstOrNull { it.first == desktopSave }?.second ?: "Remember per tab") { activeDialog = "desktop" }
        }
        Spacer(Modifier.height(16.dp))
    }

    when (activeDialog) {
        "camera" -> SettingsChoiceDialog("Camera permission", permOptions, camera, onSelect = { camera = it; prefs.edit().putString("perm_camera", it).apply() }) { activeDialog = null }
        "mic" -> SettingsChoiceDialog("Microphone permission", permOptions, mic, onSelect = { mic = it; prefs.edit().putString("perm_mic", it).apply() }) { activeDialog = null }
        "location" -> SettingsChoiceDialog("Location permission", permOptions, location, onSelect = { location = it; prefs.edit().putString("perm_location", it).apply() }) { activeDialog = null }
        "notifications" -> SettingsChoiceDialog("Notifications permission", permOptions, notifications, onSelect = { notifications = it; prefs.edit().putString("perm_notifications", it).apply() }) { activeDialog = null }
        "clipboard" -> SettingsChoiceDialog("Clipboard permission", permOptions, clipboard, onSelect = { clipboard = it; prefs.edit().putString("perm_clipboard", it).apply() }) { activeDialog = null }
        "open_in_app" -> SettingsChoiceDialog("Open in app", permOptions, openInApp, onSelect = { openInApp = it; prefs.edit().putString("perm_open_in_app", it).apply() }) { activeDialog = null }
        "desktop" -> SettingsChoiceDialog("Desktop mode", desktopOptions, desktopSave, onSelect = { desktopSave = it; prefs.edit().putString("desktop_mode_save_state", it).apply() }) { activeDialog = null }
    }
}

@Composable
internal fun AccessibilityPane() {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val colors = LocalOrbitColors.current

    var autoFontSize by remember { mutableStateOf(prefs.getBoolean("a11y_auto_font_size", true)) }
    var fontPercent by remember { mutableIntStateOf(prefs.getInt("a11y_font_size_percent", 100)) }
    var forceZoom by remember { mutableStateOf(prefs.getBoolean("a11y_force_zoom", false)) }
    var colorFilter by remember { mutableStateOf(prefs.getString("a11y_color_filter", "off") ?: "off") }
    var keepImages by remember { mutableStateOf(prefs.getBoolean("a11y_color_filter_keep_images", true)) }
    var showFilterDialog by remember { mutableStateOf(false) }

    val filterOptions = listOf("off" to "Off", "grayscale" to "Grayscale", "dark" to "Force Dark", "sepia" to "Warm Sepia")

    Column {
        SettingsSectionTitle("Text & zoom")
        GroupedSettingsCard {
            SettingsToggleRow(Icons.Filled.FormatSize, "Automatic font sizing", "Follow Android system font scale", autoFontSize) { next ->
                autoFontSize = next; prefs.edit().putBoolean("a11y_auto_font_size", next).apply()
            }
            SettingsRowDivider()
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Font size: $fontPercent%", color = if (autoFontSize) colors.secondaryText else colors.onSurface, fontSize = 14.sp)
                OrbitSlider(
                    value = fontPercent.toFloat(),
                    onValueChange = { if (!autoFontSize) fontPercent = it.toInt() },
                    onValueChangeFinished = { prefs.edit().putInt("a11y_font_size_percent", fontPercent).apply() },
                    valueRange = 50f..200f,
                    enabled = !autoFontSize
                )
            }
            SettingsRowDivider()
            SettingsToggleRow(Icons.Filled.ZoomIn, "Force enable zoom", "Override websites that prevent pinch-to-zoom", forceZoom) { next ->
                forceZoom = next; prefs.edit().putBoolean("a11y_force_zoom", next).apply()
            }
        }

        SettingsSectionTitle("Colors on websites")
        GroupedSettingsCard {
            SettingsNavRow(Icons.Filled.ColorLens, "Website color filter", filterOptions.firstOrNull { it.first == colorFilter }?.second ?: "Off") {
                showFilterDialog = true
            }
            SettingsRowDivider()
            SettingsToggleRow(Icons.Filled.Image, "Keep image colors", "Avoid inverting photos when Force Dark is active", keepImages, enabled = colorFilter != "off") { next ->
                keepImages = next; prefs.edit().putBoolean("a11y_color_filter_keep_images", next).apply()
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (showFilterDialog) {
        SettingsChoiceDialog("Website color filter", filterOptions, colorFilter, onSelect = {
            colorFilter = it; prefs.edit().putString("a11y_color_filter", it).apply()
        }) { showFilterDialog = false }
    }
}

@Composable
internal fun DownloadSettingsPane() {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val colors = LocalOrbitColors.current

    var segments by remember { mutableIntStateOf(prefs.getInt("adm_default_segments", 4)) }
    var wifiOnly by remember { mutableStateOf(prefs.getBoolean("adm_wifi_only", false)) }
    var autoRetry by remember { mutableStateOf(prefs.getBoolean("adm_auto_retry", true)) }
    var askLocation by remember { mutableStateOf(prefs.getBoolean("adm_ask_location", false)) }

    Column {
        SettingsSectionTitle("Download engine")
        GroupedSettingsCard {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Default parallel segments: $segments", color = colors.onSurface, fontSize = 15.sp)
                OrbitSlider(
                    value = segments.toFloat(),
                    onValueChange = { segments = it.toInt().coerceIn(1, 8) },
                    onValueChangeFinished = { prefs.edit().putInt("adm_default_segments", segments).apply() },
                    valueRange = 1f..8f,
                    steps = 6
                )
            }
            SettingsRowDivider()
            SettingsToggleRow(Icons.Filled.Wifi, "Wi-Fi only", "Pause active downloads on mobile data", wifiOnly) { next ->
                wifiOnly = next; prefs.edit().putBoolean("adm_wifi_only", next).apply()
            }
            SettingsRowDivider()
            SettingsToggleRow(Icons.Filled.Refresh, "Auto-retry failed downloads", "Automatically retry interrupted connections", autoRetry) { next ->
                autoRetry = next; prefs.edit().putBoolean("adm_auto_retry", next).apply()
            }
            SettingsRowDivider()
            SettingsToggleRow(Icons.Filled.Download, "Ask before downloading", "Confirm filename and segment count before starting", askLocation) { next ->
                askLocation = next; prefs.edit().putBoolean("adm_ask_location", next).apply()
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
internal fun DataSaverPane() {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }

    var enabled by remember { mutableStateOf(prefs.getBoolean("data_saver_enabled", false)) }
    var blockImages by remember { mutableStateOf(prefs.getBoolean("data_saver_block_images", false)) }
    var blockVideo by remember { mutableStateOf(prefs.getBoolean("data_saver_block_video", true)) }
    var blockFonts by remember { mutableStateOf(prefs.getBoolean("data_saver_block_fonts", true)) }
    var blockScripts by remember { mutableStateOf(prefs.getBoolean("data_saver_block_scripts", false)) }

    Column {
        SettingsSectionTitle("Data Saver")
        GroupedSettingsCard {
            SettingsToggleRow(Icons.Filled.DataSaverOn, "Enable Data Saver", "Reduce data usage across pages", enabled) { next ->
                enabled = next; prefs.edit().putBoolean("data_saver_enabled", next).apply()
            }
            SettingsRowDivider()
            SettingsToggleRow(Icons.Filled.Image, "Block images", "Hide heavy images on pages", blockImages, enabled = enabled) { next ->
                blockImages = next; prefs.edit().putBoolean("data_saver_block_images", next).apply()
            }
            SettingsRowDivider()
            SettingsToggleRow(Icons.Filled.PlayCircleOutline, "Limit video preload", "Prevent automatic video buffering", blockVideo, enabled = enabled) { next ->
                blockVideo = next; prefs.edit().putBoolean("data_saver_block_video", next).apply()
            }
            SettingsRowDivider()
            SettingsToggleRow(Icons.Filled.FontDownload, "Block custom web fonts", "Use system fonts instead of downloading web fonts", blockFonts, enabled = enabled) { next ->
                blockFonts = next; prefs.edit().putBoolean("data_saver_block_fonts", next).apply()
            }
            SettingsRowDivider()
            SettingsToggleRow(Icons.Filled.Speed, "Block heavy third-party scripts", "Reduce background script bandwidth", blockScripts, enabled = enabled) { next ->
                blockScripts = next; prefs.edit().putBoolean("data_saver_block_scripts", next).apply()
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
internal fun HomepageSettingsPane(onChanged: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }

    var showFavorites by remember { mutableStateOf(prefs.getBoolean("homepage_show_favorites", true)) }
    var showQuickActions by remember { mutableStateOf(prefs.getBoolean("homepage_show_quick_actions", true)) }
    var showRecent by remember { mutableStateOf(prefs.getBoolean("homepage_show_recent", true)) }
    var showGlow by remember { mutableStateOf(prefs.getBoolean("homepage_design", true)) }

    Column {
        SettingsSectionTitle("Homepage sections")
        GroupedSettingsCard {
            SettingsToggleRow(Icons.Filled.Layers, "Gradient hero glow", "Show subtle accent glow behind the Orbit hero", showGlow) { next ->
                showGlow = next; prefs.edit().putBoolean("homepage_design", next).apply(); onChanged()
            }
            SettingsRowDivider()
            SettingsToggleRow(Icons.Filled.Home, "Show Quick Actions", "Bookmarks, History, Downloads, Incognito row", showQuickActions) { next ->
                showQuickActions = next; prefs.edit().putBoolean("homepage_show_quick_actions", next).apply(); onChanged()
            }
            SettingsRowDivider()
            SettingsToggleRow(Icons.Filled.Home, "Show Favorites", "Pinned speed-dial sites", showFavorites) { next ->
                showFavorites = next; prefs.edit().putBoolean("homepage_show_favorites", next).apply(); onChanged()
            }
            SettingsRowDivider()
            SettingsToggleRow(Icons.Filled.Home, "Show Recently Visited", "Recent sites from your browsing history", showRecent) { next ->
                showRecent = next; prefs.edit().putBoolean("homepage_show_recent", next).apply(); onChanged()
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
