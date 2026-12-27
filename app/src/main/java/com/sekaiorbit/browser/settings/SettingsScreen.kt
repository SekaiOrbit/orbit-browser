package com.sekaiorbit.browser.settings

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WebAsset
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.BuildConfig
import com.sekaiorbit.browser.FlavorConfig
import com.sekaiorbit.browser.app.OrbitApplication
import com.sekaiorbit.browser.appicon.AppIconOption
import com.sekaiorbit.browser.browser.BuiltInSearchEngine
import com.sekaiorbit.browser.browser.SearchEngineStore
import com.sekaiorbit.browser.crash.CrashHandler
import com.sekaiorbit.browser.parental.ParentalControls
import com.sekaiorbit.browser.parental.ProtectedArea
import com.sekaiorbit.browser.privacy.DohProvider
import com.sekaiorbit.browser.privacy.PrivacyPrefs
import com.sekaiorbit.browser.tabs.TabStripPrefs
import com.sekaiorbit.browser.ui.OrbitOutlinedTextField
import com.sekaiorbit.browser.ui.OrbitSwitch
import com.sekaiorbit.browser.ui.theme.ACCENT_OPTIONS
import com.sekaiorbit.browser.ui.theme.AppearancePrefs
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors
import com.sekaiorbit.browser.ui.theme.SurfaceIntensity
import com.sekaiorbit.browser.ui.theme.ThemeMode
import com.sekaiorbit.browser.ui.theme.resolveOrbitColors
import com.sekaiorbit.browser.util.copyToClipboard
import com.sekaiorbit.browser.util.get
import com.sekaiorbit.browser.util.set

private enum class SettingsSubPage(val title: String) {
    MAIN("Settings"),
    BROWSER("Browser"),
    LOOK_AND_FEEL("Look & Feel"),
    ACCESSIBILITY("Accessibility"),
    PRIVACY("Privacy & Security"),
    SITE_SETTINGS("Site Settings"),
    PARENTAL("Parental controls"),
    DOWNLOADS("Downloads"),
    DATA_SAVER("Data Saver"),
    PERFORMANCE("Performance boost"),
    MISC("Miscellaneous"),
    DEBUG("Debug & Crash Reports"),
    ABOUT("About")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onOpenBlocker: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenBookmarks: () -> Unit = {},
    onOpenProfiles: () -> Unit = {},
    onPrivacyChanged: () -> Unit,
    onAppearanceChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val colors = LocalOrbitColors.current

    var subPage by remember { mutableStateOf(SettingsSubPage.MAIN) }
    var searchMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var revision by remember { mutableIntStateOf(0) }

    var themeMode by remember { mutableStateOf(prefs[AppearancePrefs.THEME]) }
    var accentKey by remember { mutableStateOf(prefs[AppearancePrefs.ACCENT]) }
    var surfaceIntensity by remember { mutableStateOf(prefs[AppearancePrefs.INTENSITY]) }
    var showTabStrip by remember { mutableStateOf(TabStripPrefs.isEnabled(context, prefs)) }
    var selectedEngine by remember { mutableStateOf(SearchEngineStore.getSelectedKey(context)) }
    var privacy by remember { mutableStateOf(PrivacyPrefs.read(context)) }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.onSurface
                ),
                title = { Text(subPage.title, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (subPage != SettingsSubPage.MAIN) subPage = SettingsSubPage.MAIN
                        else if (searchMode) { searchMode = false; searchQuery = "" }
                        else onDismiss()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.iconTint)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (subPage == SettingsSubPage.MAIN) {
                item {
                    if (searchMode) {
                        OrbitOutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = "Search settings...",
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .height(56.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(colors.cardBackground)
                                .clickable { searchMode = true }
                                .padding(horizontal = 20.dp)
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = colors.iconTint, modifier = Modifier.size(22.dp))
                            Text("Search settings", color = colors.secondaryText, fontSize = 16.sp, modifier = Modifier.padding(start = 16.dp))
                        }
                    }
                }

                item {
                    SettingsSectionTitle("General")
                    GroupedSettingsCard {
                        SettingsNavRow(Icons.Filled.Explore, "Browser", "Search, homepage, tabs, extensions, profiles, and website blocker") {
                            subPage = SettingsSubPage.BROWSER
                        }
                        SettingsRowDivider()
                        SettingsNavRow(Icons.Filled.Palette, "Look & Feel", "Language, theme, colors, address bar, tabs, and menu") {
                            subPage = SettingsSubPage.LOOK_AND_FEEL
                        }
                        SettingsRowDivider()
                        SettingsNavRow(Icons.Filled.Accessibility, "Accessibility", "Text size, zoom, and colors on websites") {
                            subPage = SettingsSubPage.ACCESSIBILITY
                        }
                    }
                }

                item {
                    SettingsSectionTitle("Protection")
                    GroupedSettingsCard {
                        SettingsNavRow(Icons.Filled.Lock, "Privacy & Security", "Tracking protection, cookies, secure DNS, app lock, and autofill") {
                            subPage = SettingsSubPage.PRIVACY
                        }
                        SettingsRowDivider()
                        SettingsNavRow(Icons.Filled.WebAsset, "Site Settings", "Permissions, open in app, desktop mode, and data saver") {
                            subPage = SettingsSubPage.SITE_SETTINGS
                        }
                        SettingsRowDivider()
                        SettingsNavRow(Icons.Filled.SupervisorAccount, "Parental controls", "Choose what needs a password: Website Blocker, extensions, history and backup restore") {
                            subPage = SettingsSubPage.PARENTAL
                        }
                    }
                }

                item {
                    SettingsSectionTitle("Downloads & data")
                    GroupedSettingsCard {
                        SettingsNavRow(Icons.Filled.Download, "Downloads", "Download manager, location, scheduling, speed limits, and retries") {
                            subPage = SettingsSubPage.DOWNLOADS
                        }
                        SettingsRowDivider()
                        SettingsNavRow(Icons.Filled.DataSaverOn, "Data Saver", "Use less data by limiting images, video, fonts, and scripts") {
                            subPage = SettingsSubPage.DATA_SAVER
                        }
                        SettingsRowDivider()
                        SettingsNavRow(Icons.Filled.SettingsBackupRestore, "Backup & Restore", "Save or restore your settings, tabs, bookmarks, profiles, and more") {
                            onOpenBackup()
                        }
                    }
                }

                item {
                    SettingsSectionTitle("Advanced")
                    GroupedSettingsCard {
                        SettingsNavRow(
                            if (FlavorConfig.ALLOW_SELF_UPDATE) Icons.Filled.Update else Icons.Filled.History,
                            if (FlavorConfig.ALLOW_SELF_UPDATE) "Updates" else "Changelog",
                            if (FlavorConfig.ALLOW_SELF_UPDATE) "Automatic checks, metered networks, and the beta channel" else "Recent Orbit Browser release notes"
                        ) {
                            Toast.makeText(context, "Up to date (${BuildConfig.VERSION_NAME})", Toast.LENGTH_SHORT).show()
                        }
                        SettingsRowDivider()
                        SettingsNavRow(Icons.Filled.Bolt, "Performance boost", "Make heavy pages run smoother on slower phones") {
                            subPage = SettingsSubPage.PERFORMANCE
                        }
                        SettingsRowDivider()
                        SettingsNavRow(Icons.Filled.Tune, "Miscellaneous", "Set Orbit as your default browser or rerun the setup wizard") {
                            subPage = SettingsSubPage.MISC
                        }
                        SettingsRowDivider()
                        SettingsNavRow(Icons.Filled.BugReport, "Debug & Crash Reports", "Crash logs and a ready-to-use bug report template") {
                            subPage = SettingsSubPage.DEBUG
                        }
                    }
                }

                item {
                    GroupedSettingsCard {
                        SettingsNavRow(Icons.Filled.Info, "About", "Version ${BuildConfig.VERSION_NAME}") {
                            subPage = SettingsSubPage.ABOUT
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            } else {
                item {
                    when (subPage) {
                        SettingsSubPage.BROWSER -> {
                            BrowserSettingsPane(
                                onOpenHomepageSettings = { subPage = SettingsSubPage.MISC },
                                onOpenBookmarks = onOpenBookmarks,
                                onOpenExtensions = onOpenExtensions,
                                onOpenProfiles = onOpenProfiles,
                                onOpenBlocker = onOpenBlocker
                            )
                        }
                        SettingsSubPage.LOOK_AND_FEEL -> {
                            LookAndFeelPane(onAppearanceChanged = onAppearanceChanged)
                        }
                        SettingsSubPage.PRIVACY -> {
                            PrivacySettingsPane(onPrivacyChanged = onPrivacyChanged)
                        }
                        SettingsSubPage.ACCESSIBILITY -> {
                            var forceZoom by remember(revision) { mutableStateOf(prefs.getBoolean("a11y_force_zoom", false)) }
                            var forceDarkWeb by remember(revision) { mutableStateOf(prefs.getBoolean("a11y_force_dark_web", false)) }
                            GroupedSettingsCard {
                                SettingsToggleRow(title = "Force Enable Zoom", checked = forceZoom) { next ->
                                    forceZoom = next
                                    prefs.edit().putBoolean("a11y_force_zoom", next).apply()
                                }
                                SettingsRowDivider()
                                SettingsToggleRow(title = "Force Dark on Websites", checked = forceDarkWeb) { next ->
                                    forceDarkWeb = next
                                    prefs.edit().putBoolean("a11y_force_dark_web", next).apply()
                                }
                            }
                        }
                        SettingsSubPage.DATA_SAVER -> {
                            var dsEnabled by remember(revision) { mutableStateOf(prefs.getBoolean("data_saver_enabled", false)) }
                            var dsBlockVideo by remember(revision) { mutableStateOf(prefs.getBoolean("data_saver_block_video", true)) }
                            var dsBlockFonts by remember(revision) { mutableStateOf(prefs.getBoolean("data_saver_block_fonts", true)) }
                            GroupedSettingsCard {
                                SettingsToggleRow(title = "Enable Data Saver", checked = dsEnabled) { next ->
                                    dsEnabled = next
                                    prefs.edit().putBoolean("data_saver_enabled", next).apply()
                                }
                                SettingsRowDivider()
                                SettingsToggleRow(title = "Limit Autoplay Video", checked = dsBlockVideo) { next ->
                                    dsBlockVideo = next
                                    prefs.edit().putBoolean("data_saver_block_video", next).apply()
                                }
                                SettingsRowDivider()
                                SettingsToggleRow(title = "Limit Web Fonts", checked = dsBlockFonts) { next ->
                                    dsBlockFonts = next
                                    prefs.edit().putBoolean("data_saver_block_fonts", next).apply()
                                }
                            }
                        }
                        SettingsSubPage.PERFORMANCE -> {
                            var perfBoost by remember(revision) { mutableStateOf(prefs.getBoolean("perf_boost_enabled", false)) }
                            GroupedSettingsCard {
                                SettingsToggleRow(title = "Performance Boost Mode", checked = perfBoost) { next ->
                                    perfBoost = next
                                    prefs.edit().putBoolean("perf_boost_enabled", next).apply()
                                }
                            }
                        }
                        SettingsSubPage.MISC -> {
                            GroupedSettingsCard {
                                SettingsNavRow(Icons.Filled.Tune, "Set as Default Browser", "Open Android default apps settings") {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) }
                                }
                            }
                        }
                        SettingsSubPage.PARENTAL -> {
                            var pinInput by remember { mutableStateOf("") }
                            var hasPin by remember(revision) { mutableStateOf(ParentalControls.hasPin(context)) }
                            GroupedSettingsCard {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        if (hasPin) "PIN is set" else "Set a 4+ digit Parental PIN",
                                        color = colors.onSurface,
                                        fontWeight = FontWeight.Medium
                                    )
                                    OrbitOutlinedTextField(
                                        value = pinInput,
                                        onValueChange = { pinInput = it },
                                        label = "Parental PIN",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                if (pinInput.length >= 4) {
                                                    ParentalControls.setPin(context, pinInput)
                                                    hasPin = true
                                                    pinInput = ""
                                                    revision++
                                                    Toast.makeText(context, "PIN saved", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            label = { Text("Save PIN") }
                                        )
                                        if (hasPin) {
                                            FilterChip(
                                                selected = false,
                                                onClick = {
                                                    ParentalControls.clearPin(context)
                                                    hasPin = false
                                                    revision++
                                                },
                                                label = { Text("Remove PIN") }
                                            )
                                        }
                                    }
                                }
                                ProtectedArea.entries.forEach { area ->
                                    SettingsRowDivider()
                                    val locked = remember(revision) { ParentalControls.isAreaLocked(context, area) }
                                    SettingsToggleRow(title = "Lock ${area.label}", checked = locked) { next ->
                                        ParentalControls.setAreaLocked(context, area, next)
                                        revision++
                                    }
                                }
                            }
                        }
                        SettingsSubPage.DEBUG -> {
                            val reports = remember(revision) { CrashHandler.listReports(context) }
                            GroupedSettingsCard {
                                SettingsNavRow(Icons.Filled.BugReport, "Copy Bug Report Template", "Includes version and device info") {
                                    copyToClipboard(context, CrashHandler.buildBugReportTemplate())
                                    Toast.makeText(context, "Template copied", Toast.LENGTH_SHORT).show()
                                }
                                SettingsRowDivider()
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Crash Reports (${reports.size})", color = colors.onSurface, fontWeight = FontWeight.Medium)
                                    if (reports.isEmpty()) {
                                        Text("No crash reports recorded.", color = colors.secondaryText, fontSize = 13.sp)
                                    } else {
                                        reports.take(5).forEach { file ->
                                            Text(
                                                text = file.name,
                                                color = colors.primary,
                                                fontSize = 13.sp,
                                                modifier = Modifier.padding(top = 6.dp).clickable {
                                                    copyToClipboard(context, file.readText())
                                                    Toast.makeText(context, "Copied ${file.name}", Toast.LENGTH_SHORT).show()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        SettingsSubPage.ABOUT -> {
                            GroupedSettingsCard {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Orbit Browser", color = colors.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    Text("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.FLAVOR})", color = colors.secondaryText, fontSize = 13.sp)
                                    Text("Mozilla GeckoView Engine • Zero Telemetry", color = colors.secondaryText, fontSize = 13.sp)
                                }
                            }
                        }
                        else -> {
                            GroupedSettingsCard {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        "${subPage.title} preferences are active with Orbit defaults.",
                                        color = colors.secondaryText,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
