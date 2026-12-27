package com.sekaiorbit.browser.ui

import android.content.ComponentName
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sekaiorbit.browser.FlavorConfig
import com.sekaiorbit.browser.branding.AppBranding
import com.sekaiorbit.browser.data.BlockerCategory
import androidx.compose.material.icons.filled.Shield
import com.sekaiorbit.browser.data.AdmConfig
import com.sekaiorbit.browser.data.BackupSettings
import com.sekaiorbit.browser.data.BrowserSettings
import com.sekaiorbit.browser.data.ColorPalette
import com.sekaiorbit.browser.data.CustomSearchEngine
import com.sekaiorbit.browser.data.DohProvider
import com.sekaiorbit.browser.data.OrbitProfile
import com.sekaiorbit.browser.data.SearchEngine
import com.sekaiorbit.browser.data.SitePermissionMode
import com.sekaiorbit.browser.data.ThemeMode
import com.sekaiorbit.browser.engine.EngineExtension
import com.sekaiorbit.browser.data.WebsiteBlockerState
import com.sekaiorbit.browser.security.UrlInputResolver
import com.sekaiorbit.browser.ui.theme.ORBIT_50_ACCENTS
import com.sekaiorbit.browser.ui.theme.SURFACE_INTENSITIES
import java.util.UUID

enum class SettingsPage {
    HUB,
    BROWSER,
    HOMEPAGE,
    LOOK_AND_FEEL,
    ACCESSIBILITY,
    PRIVACY,
    ADBLOCK,
    WEBSITE_BLOCKER,
    SITE_SETTINGS,
    DOWNLOADS,
    DATA_SAVER,
    EXTENSIONS,
    VIDEO_PLAYER,
    TRANSLATIONS,
    VPN_PROXY,
    BACKUP_RESTORE,
    LOGS,
    ABOUT,
}

/**
 * Full-screen Material You Settings Hub and sub-pages.
 */
@Composable
fun SettingsScreen(
    settings: BrowserSettings,
    profile: OrbitProfile,
    backupSettings: BackupSettings,
    bookmarksCount: Int,
    historyCount: Int,
    downloadsCount: Int,
    admConfig: AdmConfig = AdmConfig(),
    onOpenAdm: () -> Unit = {},
    blockerState: WebsiteBlockerState,
    extensions: List<EngineExtension>,
    engineVersion: String,
    initialPage: SettingsPage = SettingsPage.HUB,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onUpdateProfileName: (String) -> Unit,
    onPickProfileAvatarUri: (Uri) -> Unit,
    onClearProfileAvatar: () -> Unit,
    onExportBackupUri: (Uri, String?) -> Boolean,
    onRestoreBackupUri: (Uri, String?) -> Boolean,
    onPickBackupFolderUri: (Uri) -> Unit,
    onUpdateBackupSettings: ((BackupSettings) -> BackupSettings) -> Unit,
    onToggleBlockerMaster: (Boolean) -> Unit,
    onToggleBlockerCategory: (BlockerCategory, Boolean) -> Unit,
    onDownloadBlockerCategory: (BlockerCategory) -> Unit,
    onAddBlockedDomain: (String) -> Boolean,
    onRemoveBlockedDomain: (String) -> Unit,
    onBrowseAddons: () -> Unit,
    onInstallExtension: (String) -> Unit,
    onRefreshExtensions: () -> Unit,
    onSetExtensionEnabled: (String, Boolean) -> Unit,
    onSetExtensionPrivateAllowed: (String, Boolean) -> Unit,
    onOpenExtensionOptions: (String) -> Unit,
    onUpdateExtensions: () -> Unit,
    onUninstallExtension: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onTranslatePage: (String, String) -> Unit,
    onRestoreTranslation: () -> Unit,
    onSaveWallpaperUri: (Uri) -> Unit,
    onClearWallpaper: () -> Unit,
    onRequestClearData: () -> Unit,
    onClose: () -> Unit,
) {
    var currentPage by remember(initialPage) { mutableStateOf(initialPage) }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onSaveWallpaperUri(uri)
        }
    }

    BackHandler {
        if (currentPage != SettingsPage.HUB) {
            currentPage = SettingsPage.HUB
        } else {
            onClose()
        }
    }

    val pageTitle = when (currentPage) {
        SettingsPage.HUB -> "Settings"
        SettingsPage.BROWSER -> "Browser"
        SettingsPage.HOMEPAGE -> "Homepage"
        SettingsPage.LOOK_AND_FEEL -> "Look & Feel"
        SettingsPage.ACCESSIBILITY -> "Accessibility"
        SettingsPage.PRIVACY -> "Privacy & Security"
        SettingsPage.ADBLOCK, SettingsPage.WEBSITE_BLOCKER -> "Shields & Blockers"
        SettingsPage.SITE_SETTINGS -> "Site Settings"
        SettingsPage.DOWNLOADS -> "Downloads"
        SettingsPage.DATA_SAVER -> "Data Saver"
        SettingsPage.EXTENSIONS -> "Extensions"
        SettingsPage.VIDEO_PLAYER -> "Video Player"
        SettingsPage.TRANSLATIONS -> "Translations"
        SettingsPage.VPN_PROXY -> "VPN & Proxy"
        SettingsPage.BACKUP_RESTORE -> "Backup and restore"
        SettingsPage.LOGS -> "Live Logs & Diagnostics"
        SettingsPage.ABOUT -> "About & Credits"
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                IconButton(
                    onClick = {
                        if (currentPage != SettingsPage.HUB) {
                            currentPage = SettingsPage.HUB
                        } else {
                            onClose()
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = pageTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (currentPage == SettingsPage.LOGS) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    LogsScreenContent(
                        engineVersion = engineVersion,
                        adblockSummary = "ETP=${settings.trackerBlocking}",
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (currentPage) {
                    SettingsPage.HUB -> {
                        item {
                            OrbitProfileCard(
                                profile = profile,
                                bookmarksCount = bookmarksCount,
                                historyCount = historyCount,
                                downloadsCount = downloadsCount,
                                onUpdateName = onUpdateProfileName,
                                onPickAvatarUri = onPickProfileAvatarUri,
                                onClearAvatar = onClearProfileAvatar,
                            )
                        }
                        item { SettingsSectionHeader("Browsing & Appearance") }
                        item {
                            SettingsCardGroup {
                                SettingsNavRow(
                                    icon = Icons.Filled.Explore,
                                    title = "Browser",
                                    subtitle = "Default search engine (${settings.searchEngine.label}), home page",
                                    onClick = { currentPage = SettingsPage.BROWSER },
                                )
                                SettingsCardDivider()
                                SettingsNavRow(
                                    icon = Icons.Filled.Home,
                                    title = "Homepage",
                                    subtitle = "Custom image, blur, dimming, shortcuts",
                                    onClick = { currentPage = SettingsPage.HOMEPAGE },
                                )
                                SettingsCardDivider()
                                SettingsNavRow(
                                    icon = Icons.Filled.Palette,
                                    title = "Look & Feel",
                                    subtitle = "Theme, color palette, AMOLED black, toolbar layout",
                                    onClick = { currentPage = SettingsPage.LOOK_AND_FEEL },
                                )
                                SettingsCardDivider()
                                SettingsNavRow(
                                    icon = Icons.Filled.AccessibilityNew,
                                    title = "Accessibility",
                                    subtitle = "Text size, automatic font sizing, zoom",
                                    onClick = { currentPage = SettingsPage.ACCESSIBILITY },
                                )
                            }
                        }

                        item { SettingsSectionHeader("Tools & Media") }
                        item {
                            SettingsCardGroup {
                                SettingsNavRow(
                                    icon = Icons.Filled.Extension,
                                    title = "Extensions",
                                    subtitle = if (extensions.isEmpty()) {
                                        "Signed Firefox add-ons & Developer Mode"
                                    } else {
                                        "${extensions.size} installed"
                                    },
                                    onClick = { currentPage = SettingsPage.EXTENSIONS },
                                )
                                SettingsCardDivider()
                                SettingsNavRow(
                                    icon = Icons.Filled.PlayCircle,
                                    title = "Video Player",
                                    subtitle = "Fullscreen gestures, 2x hold speed, auto Picture-in-Picture",
                                    onClick = { currentPage = SettingsPage.VIDEO_PLAYER },
                                )
                                SettingsCardDivider()
                                SettingsNavRow(
                                    icon = Icons.Filled.Translate,
                                    title = "Translations",
                                    subtitle = "On-device page translation & target language",
                                    onClick = { currentPage = SettingsPage.TRANSLATIONS },
                                )
                            }
                        }

                        item { SettingsSectionHeader("Privacy, Security & Network") }
                        item {
                            SettingsCardGroup {
                                SettingsNavRow(
                                    icon = Icons.Filled.Lock,
                                    title = "Privacy & Security",
                                    subtitle = "HTTPS-Only, tracker blocking, clear browsing data",
                                    onClick = { currentPage = SettingsPage.PRIVACY },
                                )
                                SettingsCardDivider()
                                SettingsNavRow(
                                    icon = Icons.Filled.Shield,
                                    title = "Shields & Blockers",
                                    subtitle = buildString {
                                        append(
                                            if (settings.trackerBlocking) {
                                                "Gecko ETP: On"
                                            } else {
                                                "Gecko ETP: Off"
                                            },
                                        )
                                        if (blockerState.enabled) {
                                            append(" • Site Blocker: On")
                                        }
                                    },
                                    onClick = { currentPage = SettingsPage.ADBLOCK },
                                )
                                SettingsCardDivider()
                                SettingsNavRow(
                                    icon = Icons.Filled.Public,
                                    title = "Site Settings",
                                    subtitle = "JavaScript, desktop mode, site permissions",
                                    onClick = { currentPage = SettingsPage.SITE_SETTINGS },
                                )
                                SettingsCardDivider()
                                SettingsNavRow(
                                    icon = Icons.Filled.Lock,
                                    title = "VPN & Proxy",
                                    subtitle = if (settings.proxyEnabled && settings.proxyHost.isNotBlank()) {
                                        "${settings.proxyType}: ${settings.proxyHost}:${settings.proxyPort}"
                                    } else {
                                        "Manual proxy & provider extensions"
                                    },
                                    onClick = { currentPage = SettingsPage.VPN_PROXY },
                                )
                            }
                        }

                        item { SettingsSectionHeader("Downloads & Data") }
                        item {
                            SettingsCardGroup {
                                SettingsNavRow(
                                    icon = Icons.Filled.Download,
                                    title = "Downloads",
                                    subtitle = "Folder, quick download, Wi-Fi only, categorization",
                                    onClick = { currentPage = SettingsPage.DOWNLOADS },
                                )
                                SettingsCardDivider()
                                SettingsNavRow(
                                    icon = Icons.Filled.Speed,
                                    title = "Data Saver",
                                    subtitle = "Block images and autoplay to save mobile data",
                                    onClick = { currentPage = SettingsPage.DATA_SAVER },
                                )
                                SettingsCardDivider()
                                SettingsNavRow(
                                    icon = Icons.Filled.CloudUpload,
                                    title = "Backup & Restore",
                                    subtitle = if (backupSettings.autoBackupEnabled) {
                                        "Auto backup on • Every ${backupSettings.frequencyDays}d"
                                    } else {
                                        "Local export, restore, and scheduled auto backup"
                                    },
                                    onClick = { currentPage = SettingsPage.BACKUP_RESTORE },
                                )
                            }
                        }

                        item { SettingsSectionHeader("About") }
                        item {
                            SettingsCardGroup {
                                SettingsNavRow(
                                    icon = Icons.Filled.Info,
                                    title = "About & Credits",
                                    subtitle = "${AppBranding.APP_NAME} · GeckoView $engineVersion",
                                    onClick = { currentPage = SettingsPage.ABOUT },
                                )
                                SettingsCardDivider()
                                SettingsNavRow(
                                    icon = Icons.Filled.Code,
                                    title = "Live Logs & Diagnostics",
                                    subtitle = "View real-time tracker, navigation, and error logs + export .txt",
                                    onClick = { currentPage = SettingsPage.LOGS },
                                )
                            }
                        }
                    }

                    SettingsPage.BROWSER -> {
                        item {
                            BrowserSettingsPage(
                                settings = settings,
                                onUpdateSettings = onUpdateSettings,
                            )
                        }
                    }

                    SettingsPage.HOMEPAGE -> {
                        item {
                            HomepageSettingsPage(
                                settings = settings,
                                onPickWallpaper = { wallpaperPicker.launch("image/*") },
                                onClearWallpaper = onClearWallpaper,
                                onUpdateSettings = onUpdateSettings,
                            )
                        }
                    }

                    SettingsPage.LOOK_AND_FEEL -> {
                        item {
                            LookAndFeelSettingsPage(
                                settings = settings,
                                onUpdateSettings = onUpdateSettings,
                            )
                        }
                    }

                    SettingsPage.ACCESSIBILITY -> {
                        item {
                            AccessibilitySettingsPage(
                                settings = settings,
                                onUpdateSettings = onUpdateSettings,
                            )
                        }
                    }

                    SettingsPage.PRIVACY -> {
                        item {
                            PrivacySettingsPage(
                                settings = settings,
                                blockerState = blockerState,
                                onUpdateSettings = onUpdateSettings,
                                onOpenWebsiteBlocker = { currentPage = SettingsPage.WEBSITE_BLOCKER },
                                onOpenVpnProxy = { currentPage = SettingsPage.VPN_PROXY },
                                onRequestClearData = onRequestClearData,
                            )
                        }
                    }

                    SettingsPage.ADBLOCK, SettingsPage.WEBSITE_BLOCKER -> {
                        item { SettingsSectionHeader("1. Gecko Tracker & Ad Protection (GeckoView ETP)") }
                        item {
                            SettingsCardGroup {
                                SettingsSwitchRow(
                                    icon = Icons.Filled.Public,
                                    title = "Gecko Enhanced Tracking Protection",
                                    subtitle = "Built-in GeckoView tracker & ad blocker",
                                    checked = settings.trackerBlocking,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(trackerBlocking = checked) }
                                    },
                                )
                            }
                        }
                        item { SettingsSectionHeader("2. Website Category Blocker") }
                        item {
                            WebsiteBlockerContent(
                                state = blockerState,
                                onToggleMaster = onToggleBlockerMaster,
                                onToggleCategory = onToggleBlockerCategory,
                                onDownloadCategory = onDownloadBlockerCategory,
                                onAddCustomDomain = onAddBlockedDomain,
                                onRemoveCustomDomain = onRemoveBlockedDomain,
                            )
                        }
                        item { SettingsSectionHeader("3. Cookie, Link & Popup Blockers") }
                        item {
                            SettingsCardGroup {
                                SettingsSwitchRow(
                                    icon = Icons.Filled.Cookie,
                                    title = "Block third-party cookies",
                                    subtitle = "Isolate or block cross-site tracking cookies",
                                    checked = settings.blockThirdPartyCookies,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(blockThirdPartyCookies = checked) }
                                    },
                                )
                                SettingsCardDivider()
                                SettingsSwitchRow(
                                    icon = Icons.Filled.LinkOff,
                                    title = "Strip tracking parameters",
                                    subtitle = "Remove utm_*, fbclid, gclid from copied and shared links",
                                    checked = settings.stripTrackingParams,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(stripTrackingParams = checked) }
                                    },
                                )
                                SettingsCardDivider()
                                SettingsSwitchRow(
                                    icon = Icons.Filled.Block,
                                    title = "Block pop-ups and redirects",
                                    subtitle = "Prevent sites from opening unwanted pop-up windows",
                                    checked = !settings.allowPopupsAndRedirects,
                                    onCheckedChange = { blocked ->
                                        onUpdateSettings { it.copy(allowPopupsAndRedirects = !blocked) }
                                    },
                                )
                                SettingsCardDivider()
                                SettingsSwitchRow(
                                    icon = Icons.Filled.Lock,
                                    title = "Upgrade connections to HTTPS",
                                    subtitle = "Always prefer encrypted HTTPS connections (HTTPS-Only)",
                                    checked = settings.httpsOnly,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(httpsOnly = checked) }
                                    },
                                )
                                SettingsCardDivider()
                                SettingsSwitchRow(
                                    icon = Icons.Filled.Code,
                                    title = "Block scripts",
                                    subtitle = "Disable JavaScript across all sites (may break web apps)",
                                    checked = !settings.javaScriptEnabled,
                                    onCheckedChange = { blockJs ->
                                        onUpdateSettings { it.copy(javaScriptEnabled = !blockJs) }
                                    },
                                )
                                SettingsCardDivider()
                                SettingsNavRow(
                                    icon = Icons.Filled.Code,
                                    title = "Live Logs & Diagnostics",
                                    subtitle = "Inspect real-time tracker/navigation logs & export .txt",
                                    onClick = { currentPage = SettingsPage.LOGS },
                                )
                            }
                        }
                    }

                    SettingsPage.SITE_SETTINGS -> {
                        item {
                            SiteSettingsPage(
                                settings = settings,
                                onUpdateSettings = onUpdateSettings,
                            )
                        }
                    }

                    SettingsPage.EXTENSIONS -> {
                        item {
                            ExtensionsContent(
                                extensions = extensions,
                                developerMode = settings.developerModeExtensions,
                                autoUpdateExtensions = settings.autoUpdateExtensions,
                                wifiOnlyExtensionUpdates = settings.wifiOnlyExtensionUpdates,
                                onToggleDeveloperMode = { enabled ->
                                    onUpdateSettings { it.copy(developerModeExtensions = enabled) }
                                },
                                onToggleAutoUpdate = { enabled ->
                                    onUpdateSettings { it.copy(autoUpdateExtensions = enabled) }
                                },
                                onToggleWifiOnlyUpdates = { enabled ->
                                    onUpdateSettings { it.copy(wifiOnlyExtensionUpdates = enabled) }
                                },
                                onUpdateExtensions = onUpdateExtensions,
                                onBrowseAddons = onBrowseAddons,
                                onInstallFromUri = onInstallExtension,
                                onRefresh = onRefreshExtensions,
                                onSetEnabled = onSetExtensionEnabled,
                                onSetPrivateAllowed = onSetExtensionPrivateAllowed,
                                onOpenOptions = onOpenExtensionOptions,
                                onUninstall = onUninstallExtension,
                            )
                        }
                    }

                    SettingsPage.VIDEO_PLAYER -> {
                        item {
                            VideoPlayerSettingsPage(
                                settings = settings,
                                onUpdateSettings = onUpdateSettings,
                            )
                        }
                    }

                    SettingsPage.TRANSLATIONS -> {
                        item {
                            TranslationsSettingsPage(
                                settings = settings,
                                onUpdateSettings = onUpdateSettings,
                                onTranslateNow = onTranslatePage,
                                onRestoreOriginal = onRestoreTranslation,
                            )
                        }
                    }

                    SettingsPage.VPN_PROXY -> {
                        item {
                            VpnProxyContent(
                                settings = settings,
                                onUpdateSettings = onUpdateSettings,
                                onOpenUrl = onOpenUrl,
                            )
                        }
                    }

                    SettingsPage.BACKUP_RESTORE -> {
                        item {
                            BackupRestoreContent(
                                backupSettings = backupSettings,
                                onExportBackupUri = onExportBackupUri,
                                onRestoreBackupUri = onRestoreBackupUri,
                                onPickBackupFolderUri = onPickBackupFolderUri,
                                onUpdateBackupSettings = onUpdateBackupSettings,
                            )
                        }
                    }

                    SettingsPage.DOWNLOADS -> {
                        item {
                            DownloadsSettingsPage(
                                settings = settings,
                                admConfig = admConfig,
                                onUpdateSettings = onUpdateSettings,
                                onOpenAdm = onOpenAdm,
                            )
                        }
                    }

                    SettingsPage.DATA_SAVER -> {
                        item {
                            DataSaverSettingsPage(
                                settings = settings,
                                onUpdateSettings = onUpdateSettings,
                            )
                        }
                    }

                    SettingsPage.LOGS -> Unit
                    SettingsPage.ABOUT -> {
                        item { AboutSettingsPage(engineVersion = engineVersion) }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun HomepageSettingsPage(
    settings: BrowserSettings,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSectionHeader("Homepage")
        SettingsCardGroup {
            SettingsNavRow(
                icon = Icons.Filled.Image,
                title = "Homepage Image",
                subtitle = if (settings.homepageImagePath != null) {
                    "Tap to choose a different photo"
                } else {
                    "Tap to choose a wallpaper photo"
                },
                onClick = onPickWallpaper,
            )
            if (settings.homepageImagePath != null) {
                SettingsCardDivider()
                SettingsNavRow(
                    icon = Icons.Filled.DeleteSweep,
                    title = "Remove Homepage Image",
                    subtitle = "Revert to clean Material You background",
                    onClick = onClearWallpaper,
                )
            }
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.WbSunny,
                title = "Full Brightness Image",
                subtitle = "Show your photo as it is, without the dimming overlay",
                checked = settings.homepageFullBrightness,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(homepageFullBrightness = checked) }
                },
            )
            SettingsCardDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = "Image Dimming", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = "${((settings.homepageDimming / 0.85f) * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Slider(
                    value = settings.homepageDimming,
                    onValueChange = { value ->
                        onUpdateSettings { it.copy(homepageDimming = value) }
                    },
                    valueRange = 0f..0.85f,
                    enabled = !settings.homepageFullBrightness,
                )
            }
            SettingsCardDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = "Image Blur", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = "${((settings.homepageBlurDp / 24f) * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Slider(
                    value = settings.homepageBlurDp,
                    onValueChange = { value ->
                        onUpdateSettings { it.copy(homepageBlurDp = value) }
                    },
                    valueRange = 0f..24f,
                )
            }
        }

        SettingsSectionHeader("Content")
        SettingsCardGroup {
            SettingsSwitchRow(
                icon = Icons.Filled.Layers,
                title = "Show Speed-Dial Shortcuts",
                subtitle = "Display shortcut icons on the Orbit homepage",
                checked = settings.showHomeShortcuts,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(showHomeShortcuts = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Explore,
                title = "Show Quick Actions",
                subtitle = "Display Bookmarks, History, Downloads, and Settings tiles",
                checked = settings.showHomeQuickActions,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(showHomeQuickActions = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Home,
                title = "Show Greeting & Logo",
                subtitle = "Display greeting and browser title on the homepage",
                checked = settings.showHomeGreeting,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(showHomeGreeting = checked) }
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrowserSettingsPage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
) {
    var homeInput by remember(settings.homePageUrl) { mutableStateOf(settings.homePageUrl) }
    var savedFeedback by remember { mutableStateOf(false) }
    var showAddCustomSearchDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSectionHeader("Default Search Engine")
        SettingsCardGroup {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SearchEngine.entries.forEach { engine ->
                    FilterChip(
                        selected = settings.selectedCustomSearchId == null && settings.searchEngine == engine,
                        onClick = {
                            onUpdateSettings {
                                it.copy(
                                    searchEngine = engine,
                                    selectedCustomSearchId = null,
                                )
                            }
                        },
                        label = { Text(engine.label) },
                    )
                }
                settings.customSearchEngines.forEach { custom ->
                    FilterChip(
                        selected = settings.selectedCustomSearchId == custom.id,
                        onClick = {
                            onUpdateSettings {
                                it.copy(selectedCustomSearchId = custom.id)
                            }
                        },
                        label = { Text(custom.name) },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    onUpdateSettings { current ->
                                        val remaining = current.customSearchEngines.filterNot { it.id == custom.id }
                                        val nextSelectedId = if (current.selectedCustomSearchId == custom.id) {
                                            null
                                        } else {
                                            current.selectedCustomSearchId
                                        }
                                        current.copy(
                                            customSearchEngines = remaining,
                                            selectedCustomSearchId = nextSelectedId,
                                        )
                                    }
                                },
                                modifier = Modifier.size(18.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Delete ${custom.name}",
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        },
                    )
                }
            }
            SettingsCardDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = { showAddCustomSearchDialog = true }) {
                    Text("+ Add Custom Search")
                }
            }
        }

        if (showAddCustomSearchDialog) {
            var customName by remember { mutableStateOf("") }
            var customTemplate by remember { mutableStateOf("") }
            val trimmedName = customName.trim()
            val trimmedTemplate = customTemplate.trim()
            val isTemplateValid = trimmedTemplate.contains("%s") &&
                (trimmedTemplate.startsWith("https://") || trimmedTemplate.startsWith("http://"))

            AlertDialog(
                onDismissRequest = { showAddCustomSearchDialog = false },
                title = { Text("Add Custom Search Engine") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text("Name") },
                            placeholder = { Text("e.g. Wikipedia") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = customTemplate,
                            onValueChange = { customTemplate = it },
                            label = { Text("Query URL template") },
                            placeholder = { Text("https://example.com/search?q=%s") },
                            supportingText = { Text("Use %s where the search query goes") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = trimmedName.isNotEmpty() && isTemplateValid,
                        onClick = {
                            val created = CustomSearchEngine(
                                id = UUID.randomUUID().toString(),
                                name = trimmedName,
                                queryUrlTemplate = trimmedTemplate,
                            )
                            onUpdateSettings { current ->
                                current.copy(
                                    customSearchEngines = current.customSearchEngines + created,
                                    selectedCustomSearchId = created.id,
                                )
                            }
                            showAddCustomSearchDialog = false
                        },
                    ) {
                        Text("Add")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddCustomSearchDialog = false }) {
                        Text("Cancel")
                    }
                },
            )
        }

        SettingsSectionHeader("Home Page")
        SettingsCardGroup {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = homeInput,
                        onValueChange = {
                            homeInput = it
                            savedFeedback = false
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("about:blank (Orbit Home)") },
                    )
                    FilledTonalButton(
                        onClick = {
                            val trimmed = homeInput.trim()
                            val resolved = if (trimmed.isBlank() || trimmed.equals("about:blank", ignoreCase = true)) {
                                BrowserSettings.DEFAULT_HOME_PAGE
                            } else {
                                UrlInputResolver.resolve(
                                    trimmed,
                                    settings.searchEngine.searchUrlTemplate,
                                )
                            }
                            homeInput = resolved
                            onUpdateSettings { it.copy(homePageUrl = resolved) }
                            savedFeedback = true
                        },
                    ) {
                        Text("Save")
                    }
                }
                if (savedFeedback) {
                    Text(
                        text = "Saved",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

private data class AppIconOption(
    val id: String,
    val label: String,
    val aliasClassName: String,
    val color: Color,
)

private val APP_ICON_OPTIONS = listOf(
    AppIconOption("default", "Default", "com.sekaiorbit.browser.LauncherDefault", Color(0xFF315DA8)),
    AppIconOption("ocean", "Ocean", "com.sekaiorbit.browser.LauncherOcean", Color(0xFF006874)),
    AppIconOption("forest", "Forest", "com.sekaiorbit.browser.LauncherForest", Color(0xFF226B3F)),
    AppIconOption("sunset", "Sunset", "com.sekaiorbit.browser.LauncherSunset", Color(0xFF8F4E00)),
    AppIconOption("rose", "Rose", "com.sekaiorbit.browser.LauncherRose", Color(0xFF984061)),
    AppIconOption("violet", "Violet", "com.sekaiorbit.browser.LauncherViolet", Color(0xFF6750A4)),
    AppIconOption("amber", "Amber", "com.sekaiorbit.browser.LauncherAmber", Color(0xFF7D5700)),
    AppIconOption("cyan", "Cyan", "com.sekaiorbit.browser.LauncherCyan", Color(0xFF006782)),
    AppIconOption("monochrome", "Mono", "com.sekaiorbit.browser.LauncherMonochrome", Color(0xFF45464F)),
)

private val CUSTOM_LIGHT_PRIMARY_PRESETS = listOf(
    0xFF315DA8L, 0xFF006874L, 0xFF226B3FL, 0xFF8F4E00L,
    0xFF984061L, 0xFF6750A4L, 0xFF475D92L, 0xFF4E5B6BL,
)

private val CUSTOM_LIGHT_SURFACE_PRESETS = listOf(
    0xFFF8F9FFL, 0xFFFAF8FFL, 0xFFF4FBFBL, 0xFFF5FBF3L,
    0xFFFFF8F4L, 0xFFFFF8F9L,
)

private val CUSTOM_DARK_PRIMARY_PRESETS = listOf(
    0xFFADC6FFL, 0xFF7AD5DFL, 0xFF8CD89EL, 0xFFFFB77CL,
    0xFFFFB0C8L, 0xFFD0BCFFL, 0xFFB0C6FFL, 0xFFBDC3D1L,
)

private val CUSTOM_DARK_SURFACE_PRESETS = listOf(
    0xFF11131AL, 0xFF121318L, 0xFF0E1516L, 0xFF0F1510L,
    0xFF18120EL, 0xFF191115L,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LookAndFeelSettingsPage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSectionHeader("App Theme")
        SettingsCardGroup {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    ThemeMode.SYSTEM to "System",
                    ThemeMode.LIGHT to "Light",
                    ThemeMode.DARK to "Dark",
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                        label = { Text(label) },
                    )
                }
            }
        }

        SettingsSectionHeader("Toolbar Layout")
        SettingsCardGroup {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Address bar position", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !settings.toolbarAtBottom,
                        onClick = { onUpdateSettings { it.copy(toolbarAtBottom = false) } },
                        label = { Text("Top") },
                    )
                    FilterChip(
                        selected = settings.toolbarAtBottom,
                        onClick = { onUpdateSettings { it.copy(toolbarAtBottom = true) } },
                        label = { Text("Bottom") },
                    )
                }
            }
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Home,
                title = "Compact Toolbar",
                subtitle = "Hide Reload/Stop button for a minimal bar",
                checked = settings.compactToolbar,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(compactToolbar = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Layers,
                title = "Show Tab Strip",
                subtitle = "Display a horizontal bar of open tabs",
                checked = settings.showTabStrip,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(showTabStrip = checked) }
                },
            )
        }

        SettingsSectionHeader("Colors")
        SettingsCardGroup {
            SettingsSwitchRow(
                icon = Icons.Filled.Palette,
                title = "Material You Dynamic Color",
                subtitle = "Use wallpaper-derived colors on Android 12+",
                checked = settings.dynamicColor,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(dynamicColor = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Palette,
                title = "AMOLED Pure Black",
                subtitle = "Use true black surfaces in dark theme",
                checked = settings.amoledDark,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(amoledDark = checked) }
                },
            )
        }

        SettingsSectionHeader("50 Accent Colors")
        SettingsCardGroup {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val activeAccent = ORBIT_50_ACCENTS.getOrElse(settings.accentColorIndex) {
                    ORBIT_50_ACCENTS.first()
                }
                Text(
                    text = "Selected: ${activeAccent.first}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ORBIT_50_ACCENTS.forEachIndexed { index, (name, color) ->
                        val selected = !settings.useCustomTheme && settings.accentColorIndex == index
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                    shape = CircleShape,
                                )
                                .clickable {
                                    onUpdateSettings {
                                        it.copy(
                                            accentColorIndex = index,
                                            useCustomTheme = false,
                                            dynamicColor = false,
                                            colorPalette = ColorPalette.DEFAULT,
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = name,
                                    tint = if (color.luminance() > 0.45f) Color.Black else Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        SettingsSectionHeader("Surface Intensity")
        SettingsCardGroup {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "50 accents × 2 modes × 5 intensities = 500 combinations",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SURFACE_INTENSITIES.forEachIndexed { index, label ->
                        FilterChip(
                            selected = settings.surfaceIntensity == index,
                            onClick = {
                                onUpdateSettings {
                                    it.copy(surfaceIntensity = index, dynamicColor = false)
                                }
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }

        SettingsSectionHeader("Custom Theme Builder")
        SettingsCardGroup {
            SettingsSwitchRow(
                icon = Icons.Filled.Palette,
                title = "Use Custom Theme",
                subtitle = "Override Light & Dark primary and surface colors",
                checked = settings.useCustomTheme,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(useCustomTheme = checked) }
                },
            )
            if (settings.useCustomTheme) {
                SettingsCardDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Live Preview", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ThemePreviewTile(
                            title = "Light",
                            surface = Color(settings.customLightSurfaceHex),
                            primary = Color(settings.customLightPrimaryHex),
                            isDark = false,
                            modifier = Modifier.weight(1f),
                        )
                        ThemePreviewTile(
                            title = "Dark",
                            surface = Color(settings.customDarkSurfaceHex),
                            primary = Color(settings.customDarkPrimaryHex),
                            isDark = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    CustomHexSwatchRow(
                        label = "Light Primary",
                        presets = CUSTOM_LIGHT_PRIMARY_PRESETS,
                        selectedHex = settings.customLightPrimaryHex,
                        onSelect = { hex ->
                            onUpdateSettings { it.copy(customLightPrimaryHex = hex) }
                        },
                    )
                    CustomHexSwatchRow(
                        label = "Light Surface",
                        presets = CUSTOM_LIGHT_SURFACE_PRESETS,
                        selectedHex = settings.customLightSurfaceHex,
                        onSelect = { hex ->
                            onUpdateSettings { it.copy(customLightSurfaceHex = hex) }
                        },
                    )
                    CustomHexSwatchRow(
                        label = "Dark Primary",
                        presets = CUSTOM_DARK_PRIMARY_PRESETS,
                        selectedHex = settings.customDarkPrimaryHex,
                        onSelect = { hex ->
                            onUpdateSettings { it.copy(customDarkPrimaryHex = hex) }
                        },
                    )
                    CustomHexSwatchRow(
                        label = "Dark Surface",
                        presets = CUSTOM_DARK_SURFACE_PRESETS,
                        selectedHex = settings.customDarkSurfaceHex,
                        onSelect = { hex ->
                            onUpdateSettings { it.copy(customDarkSurfaceHex = hex) }
                        },
                    )
                }
            }
        }

        SettingsSectionHeader("App Icon")
        SettingsCardGroup {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                APP_ICON_OPTIONS.forEach { option ->
                    val selected = settings.selectedAppIconId == option.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onUpdateSettings { it.copy(selectedAppIconId = option.id) }
                                runCatching {
                                    val pm = context.packageManager
                                    APP_ICON_OPTIONS.forEach { item ->
                                        val component = ComponentName(
                                            context.packageName,
                                            item.aliasClassName,
                                        )
                                        val state = if (item.id == option.id) {
                                            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                                        } else {
                                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                                        }
                                        pm.setComponentEnabledSetting(
                                            component,
                                            state,
                                            PackageManager.DONT_KILL_APP,
                                        )
                                    }
                                }
                            }
                            .padding(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(option.color)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = option.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewTile(
    title: String,
    surface: Color,
    primary: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val textColor = if (isDark) Color(0xFFE4E2E9) else Color(0xFF1A1B21)
    val buttonTextColor = if (primary.luminance() > 0.45f) Color(0xFF141820) else Color.White
    Surface(
        modifier = modifier,
        color = surface,
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 0.dp,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                fontWeight = FontWeight.SemiBold,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(primary)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "Orbit",
                    style = MaterialTheme.typography.labelSmall,
                    color = buttonTextColor,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomHexSwatchRow(
    label: String,
    presets: List<Long>,
    selectedHex: Long,
    onSelect: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            presets.forEach { hex ->
                val color = Color(hex)
                val selected = selectedHex == hex
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            shape = CircleShape,
                        )
                        .clickable { onSelect(hex) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = if (color.luminance() > 0.45f) Color.Black else Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrivacySettingsPage(
    settings: BrowserSettings,
    blockerState: WebsiteBlockerState,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onOpenWebsiteBlocker: () -> Unit,
    onOpenVpnProxy: () -> Unit,
    onRequestClearData: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSectionHeader("Protection")
        SettingsCardGroup {
            SettingsSwitchRow(
                icon = Icons.Filled.Lock,
                title = "HTTPS-Only Mode",
                subtitle = "Prefer encrypted connections",
                checked = settings.httpsOnly,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(httpsOnly = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Public,
                title = "Enhanced Tracker Blocking",
                subtitle = "Block known cross-site trackers",
                checked = settings.trackerBlocking,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(trackerBlocking = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Shield,
                title = "Global Privacy Control (GPC)",
                subtitle = "Send Sec-GPC: 1 header asking sites not to sell or share data",
                checked = settings.globalPrivacyControl,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(globalPrivacyControl = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Security,
                title = "Fingerprinting Protection",
                subtitle = "Resist canvas, font, and device fingerprinting",
                checked = settings.fingerprintingProtection,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(fingerprintingProtection = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Wifi,
                title = "WebRTC Leak Protection",
                subtitle = "Prevent local IP address leaks via WebRTC",
                checked = settings.webrtcLeakProtection,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(webrtcLeakProtection = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Lock,
                title = "App Lock (Biometric / Screen Lock)",
                subtitle = "Require biometrics or device PIN to open Orbit Browser",
                checked = settings.appLockEnabled,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(appLockEnabled = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.VisibilityOff,
                title = "Incognito Keyboard",
                subtitle = "Disable autocorrect and keyboard learning in private tabs",
                checked = settings.incognitoKeyboard,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(incognitoKeyboard = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.DeleteSweep,
                title = "Auto-clear Clipboard",
                subtitle = "Clear clipboard when leaving Orbit Browser",
                checked = settings.autoClearClipboard,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(autoClearClipboard = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.LinkOff,
                title = "Strip tracking parameters",
                subtitle = "Remove utm_*, fbclid, gclid when copying or sharing links",
                checked = settings.stripTrackingParams,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(stripTrackingParams = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Screenshot,
                title = "Block screenshots",
                subtitle = "Hide app preview in Recents and block screen capture",
                checked = settings.blockScreenshots,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(blockScreenshots = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.DeleteSweep,
                title = "Clear data on exit",
                subtitle = "Delete browsing data and history when closing the app",
                checked = settings.clearDataOnExit,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(clearDataOnExit = checked) }
                },
            )
            SettingsCardDivider()
            SettingsNavRow(
                icon = Icons.Filled.Security,
                title = "Website Blocker",
                subtitle = if (blockerState.enabled) {
                    "On • ${blockerState.activeBlockedDomains.size} domains blocked"
                } else {
                    "Block malware, scam, and category host lists"
                },
                onClick = onOpenWebsiteBlocker,
            )
            SettingsCardDivider()
            SettingsNavRow(
                icon = Icons.Filled.DeleteSweep,
                title = "Clear Browsing Data",
                subtitle = "Clear cookies, cache, site storage, and history",
                onClick = onRequestClearData,
            )
        }

        SettingsSectionHeader("DNS over HTTPS (DoH)")
        SettingsCardGroup {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DohProvider.entries.forEach { provider ->
                        FilterChip(
                            selected = settings.dohProvider == provider,
                            onClick = { onUpdateSettings { it.copy(dohProvider = provider) } },
                            label = { Text(provider.label) },
                        )
                    }
                }
                if (settings.dohProvider == DohProvider.CUSTOM) {
                    OutlinedTextField(
                        value = settings.dohCustomUrl,
                        onValueChange = { url ->
                            onUpdateSettings { it.copy(dohCustomUrl = url) }
                        },
                        label = { Text("Custom DoH resolver URL") },
                        placeholder = { Text("https://dns.example.com/dns-query") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        SettingsSectionHeader("Network & Routing")
        SettingsCardGroup {
            SettingsNavRow(
                icon = Icons.Filled.Lock,
                title = "VPN / Proxy List",
                subtitle = if (settings.proxyEnabled && settings.proxyHost.isNotBlank()) {
                    "${settings.proxyType}: ${settings.proxyHost}:${settings.proxyPort}"
                } else {
                    "Manual proxy & provider extensions"
                },
                onClick = onOpenVpnProxy,
            )
        }
    }
}

@Composable
private fun VideoPlayerSettingsPage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSectionHeader("Playback & PiP")
        SettingsCardGroup {
            SettingsSwitchRow(
                icon = Icons.Filled.PlayCircle,
                title = "Background playback",
                subtitle = "Keep audio and video playing when switching apps or locking screen",
                checked = settings.backgroundPlayback,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(backgroundPlayback = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.PlayCircle,
                title = "Enhanced Video Gestures",
                subtitle = "Enable fullscreen gestures on HTML5 videos",
                checked = settings.videoPlayerEnabled,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(videoPlayerEnabled = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Videocam,
                title = "Auto Picture-in-Picture",
                subtitle = "Keep fullscreen videos in a small window when leaving the app",
                checked = settings.autoPip,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(autoPip = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Speed,
                title = "Double-tap to seek",
                subtitle = "Double-tap left or right in fullscreen to skip 10s",
                checked = settings.videoDoubleTapSeek,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(videoDoubleTapSeek = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Speed,
                title = "Hold for 2x speed",
                subtitle = "Press and hold fullscreen video to play at 2x speed",
                checked = settings.videoHoldSpeed2x,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(videoHoldSpeed2x = checked) }
                },
            )
        }
    }
}

@Composable
private fun TranslationsSettingsPage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onTranslateNow: (String, String) -> Unit,
    onRestoreOriginal: () -> Unit,
) {
    val languages = listOf(
        "en" to "English",
        "es" to "Spanish",
        "fr" to "French",
        "de" to "German",
        "hi" to "Hindi",
        "ja" to "Japanese",
        "zh" to "Chinese",
        "ar" to "Arabic",
    )
    var sourceLang by remember { mutableStateOf("es") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSectionHeader("On-Device Translations")
        SettingsCardGroup {
            SettingsSwitchRow(
                icon = Icons.Filled.Translate,
                title = "Offer to translate",
                subtitle = "Show translation options for foreign-language pages",
                checked = settings.offerToTranslate,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(offerToTranslate = checked) }
                },
            )
        }

        SettingsSectionHeader("Target Language")
        SettingsCardGroup {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                languages.forEach { (code, label) ->
                    FilterChip(
                        selected = settings.translationTargetLang == code,
                        onClick = { onUpdateSettings { it.copy(translationTargetLang = code) } },
                        label = { Text(label) },
                    )
                }
            }
        }

        SettingsSectionHeader("Translate Current Page")
        SettingsCardGroup {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Source language", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    languages.forEach { (code, label) ->
                        FilterChip(
                            selected = sourceLang == code,
                            onClick = { sourceLang = code },
                            label = { Text(label) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onTranslateNow(sourceLang, settings.translationTargetLang) },
                    ) {
                        Text("Translate page")
                    }
                    TextButton(onClick = onRestoreOriginal) {
                        Text("Restore original")
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessibilitySettingsPage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSectionHeader("Text")
        SettingsCardGroup {
            SettingsSwitchRow(
                icon = Icons.Filled.FormatSize,
                title = "Automatic font sizing",
                subtitle = "Match your Android system font scale",
                checked = settings.automaticFontSize,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(automaticFontSize = checked) }
                },
            )
            SettingsCardDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (settings.automaticFontSize) 0.5f else 1f)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = "Font size", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = "${settings.fontSizePercent}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Slider(
                    value = settings.fontSizePercent.toFloat(),
                    onValueChange = { value ->
                        onUpdateSettings { it.copy(fontSizePercent = value.toInt()) }
                    },
                    valueRange = 50f..200f,
                    steps = 14,
                    enabled = !settings.automaticFontSize,
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "This is sample text showing how web pages scale at ${settings.fontSizePercent}%.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize * (settings.fontSizePercent / 100f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        SettingsSectionHeader("Zoom")
        SettingsCardGroup {
            SettingsSwitchRow(
                icon = Icons.Filled.ZoomIn,
                title = "Zoom on all websites",
                subtitle = "Allow pinch-to-zoom even on sites that block it",
                checked = settings.forceZoom,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(forceZoom = checked) }
                },
            )
        }
    }
}

@Composable
private fun SiteSettingsPage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
) {
    data class PermissionSpec(
        val title: String,
        val icon: ImageVector,
        val current: SitePermissionMode,
        val update: (SitePermissionMode) -> BrowserSettings,
    )

    val permissions = listOf(
        PermissionSpec("Location", Icons.Filled.LocationOn, settings.permLocation) {
            settings.copy(permLocation = it)
        },
        PermissionSpec("Camera", Icons.Filled.Videocam, settings.permCamera) {
            settings.copy(permCamera = it)
        },
        PermissionSpec("Microphone", Icons.Filled.Mic, settings.permMicrophone) {
            settings.copy(permMicrophone = it)
        },
        PermissionSpec("Notifications", Icons.Filled.Notifications, settings.permNotifications) {
            settings.copy(permNotifications = it)
        },
        PermissionSpec("Motion sensors", Icons.Filled.Explore, settings.permMotionSensors) {
            settings.copy(permMotionSensors = it)
        },
        PermissionSpec("NFC devices", Icons.Filled.Public, settings.permNfc) {
            settings.copy(permNfc = it)
        },
        PermissionSpec("USB", Icons.Filled.Extension, settings.permUsb) {
            settings.copy(permUsb = it)
        },
        PermissionSpec("Serial port", Icons.Filled.Code, settings.permSerialPort) {
            settings.copy(permSerialPort = it)
        },
        PermissionSpec("HID devices", Icons.Filled.Extension, settings.permHidDevices) {
            settings.copy(permHidDevices = it)
        },
        PermissionSpec("File editing", Icons.Filled.Download, settings.permFileEditing) {
            settings.copy(permFileEditing = it)
        },
        PermissionSpec("Clipboard", Icons.Filled.Layers, settings.permClipboard) {
            settings.copy(permClipboard = it)
        },
        PermissionSpec("Virtual reality", Icons.Filled.Public, settings.permVirtualReality) {
            settings.copy(permVirtualReality = it)
        },
        PermissionSpec("Augmented reality", Icons.Filled.Public, settings.permAugmentedReality) {
            settings.copy(permAugmentedReality = it)
        },
        PermissionSpec("Local network", Icons.Filled.Wifi, settings.permLocalNetwork) {
            settings.copy(permLocalNetwork = it)
        },
        PermissionSpec("Apps on device", Icons.Filled.Public, settings.permAppsOnDevice) {
            settings.copy(permAppsOnDevice = it)
        },
    )

    var editingPermission by remember { mutableStateOf<PermissionSpec?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSectionHeader("Permissions")
        SettingsCardGroup {
            permissions.forEachIndexed { idx, item ->
                if (idx > 0) SettingsCardDivider()
                SettingsNavRow(
                    icon = item.icon,
                    title = item.title,
                    subtitle = item.current.label,
                    onClick = { editingPermission = item },
                )
            }
        }

        SettingsSectionHeader("Content")
        SettingsCardGroup {
            SettingsSwitchRow(
                icon = Icons.Filled.Lock,
                title = "Block third-party cookies",
                subtitle = if (settings.blockThirdPartyCookies) {
                    "Third-party cookies are blocked"
                } else {
                    "Third-party cookies allowed"
                },
                checked = settings.blockThirdPartyCookies,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(blockThirdPartyCookies = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Code,
                title = "JavaScript",
                subtitle = if (settings.javaScriptEnabled) "Allowed" else "Blocked",
                checked = settings.javaScriptEnabled,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(javaScriptEnabled = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Layers,
                title = "Pop-ups and redirects",
                subtitle = if (settings.allowPopupsAndRedirects) "Allowed" else "Not allowed",
                checked = settings.allowPopupsAndRedirects,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(allowPopupsAndRedirects = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.PlayCircle,
                title = "Sound",
                subtitle = if (settings.allowSound) "Allowed" else "Muted",
                checked = settings.allowSound,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(allowSound = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Security,
                title = "Protected content",
                subtitle = if (settings.allowProtectedContent) "Allowed" else "Blocked",
                checked = settings.allowProtectedContent,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(allowProtectedContent = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Public,
                title = "On-device site data",
                subtitle = if (settings.allowOnDeviceSiteData) {
                    "Sites can save data on your device"
                } else {
                    "Blocked"
                },
                checked = settings.allowOnDeviceSiteData,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(allowOnDeviceSiteData = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.DesktopWindows,
                title = "Desktop site",
                subtitle = if (settings.desktopMode) "On" else "Off",
                checked = settings.desktopMode,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(desktopMode = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Download,
                title = "Automatic downloads",
                subtitle = if (settings.quickDownload) "Allowed" else "Ask first",
                checked = settings.quickDownload,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(quickDownload = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Speed,
                title = "JavaScript optimisation",
                subtitle = if (settings.jsOptimizationEnabled) {
                    "Sites are faster"
                } else {
                    "Disabled for extra hardening"
                },
                checked = settings.jsOptimizationEnabled,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(jsOptimizationEnabled = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.PlayCircle,
                title = "Auto-play",
                subtitle = if (!settings.disableAutoplay) "Allowed" else "Blocked",
                checked = !settings.disableAutoplay,
                onCheckedChange = { allowed ->
                    onUpdateSettings { it.copy(disableAutoplay = !allowed) }
                },
            )
        }

        SettingsCardGroup {
            SettingsSwitchRow(
                icon = Icons.Filled.DeleteSweep,
                title = "Automatically remove permissions",
                subtitle = "Remove permissions from sites that you haven't visited recently",
                checked = settings.autoRemoveUnusedPermissions,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(autoRemoveUnusedPermissions = checked) }
                },
            )
        }
    }

    editingPermission?.let { target ->
        AlertDialog(
            onDismissRequest = { editingPermission = null },
            title = { Text(target.title) },
            text = {
                Column {
                    SitePermissionMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateSettings { target.update(mode) }
                                    editingPermission = null
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = target.current == mode,
                                onClick = {
                                    onUpdateSettings { target.update(mode) }
                                    editingPermission = null
                                },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(mode.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingPermission = null }) {
                    Text("Close")
                }
            },
        )
    }
}

@Composable
private fun DownloadsSettingsPage(
    settings: BrowserSettings,
    admConfig: AdmConfig,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onOpenAdm: () -> Unit,
) {
    val speedLabel = when {
        admConfig.speedLimitKbps <= 0 -> "Unlimited"
        admConfig.speedLimitKbps < 1024 -> "${admConfig.speedLimitKbps} KB/s"
        else -> "${admConfig.speedLimitKbps / 1024} MB/s"
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSectionHeader("Advanced Download Manager (ADM)")
        SettingsCardGroup {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Multi-part & Scheduled Downloads",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "Default: ${admConfig.defaultThreads} threads • Speed limit: $speedLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onOpenAdm,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open ADM")
                }
            }
        }

        SettingsSectionHeader("Storage")
        SettingsCardGroup {
            SettingsInfoRow(
                icon = Icons.Filled.Download,
                title = "Download Location",
                subtitle = "/storage/emulated/0/Download/",
            )
        }

        SettingsSectionHeader("General & Network")
        SettingsCardGroup {
            SettingsSwitchRow(
                icon = Icons.Filled.Speed,
                title = "Quick download",
                subtitle = "Skip confirmation dialog and start downloading right away",
                checked = settings.quickDownload,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(quickDownload = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Wifi,
                title = "Unmetered only",
                subtitle = "Only download on Wi-Fi or unmetered connections",
                checked = settings.downloadWifiOnly,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(downloadWifiOnly = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.WbSunny,
                title = "Keep Screen On",
                subtitle = "Keep the screen awake while viewing Downloads",
                checked = settings.keepScreenOnDownloads,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(keepScreenOnDownloads = checked) }
                },
            )
        }

        SettingsSectionHeader("Organization")
        SettingsCardGroup {
            SettingsSwitchRow(
                icon = Icons.Filled.Download,
                title = "Categorize Downloads",
                subtitle = "Sort downloaded files into Orbit/<Type> subfolders",
                checked = settings.categorizeDownloads,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(categorizeDownloads = checked) }
                },
            )
        }
    }
}

@Composable
private fun DataSaverSettingsPage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSectionHeader("Bandwidth & Media")
        SettingsCardGroup {
            SettingsSwitchRow(
                icon = Icons.Filled.Speed,
                title = "Data Saver",
                subtitle = "Automatically block images and autoplay to save mobile data",
                checked = settings.dataSaver,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(dataSaver = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Public,
                title = "Disable Images",
                subtitle = "Block image loading on pages",
                checked = settings.disableImages || settings.dataSaver,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(disableImages = checked) }
                },
            )
            SettingsCardDivider()
            SettingsSwitchRow(
                icon = Icons.Filled.Videocam,
                title = "Disable Autoplay",
                subtitle = "Prevent audio and video from playing automatically",
                checked = settings.disableAutoplay || settings.dataSaver,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(disableAutoplay = checked) }
                },
            )
        }
    }
}

@Composable
private fun AboutSettingsPage(engineVersion: String) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSectionHeader("Application")
        SettingsCardGroup {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = AppBranding.APP_NAME,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${AppBranding.PACKAGE_ID} · Flavor: ${FlavorConfig.FLAVOR_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Engine: GeckoView $engineVersion",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SettingsSectionHeader("Third-Party Notices")
        SettingsCardGroup {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Mozilla GeckoView (MPL-2.0)",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "AndroidX, Jetpack Compose & Material 3 (Apache-2.0)",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 4.dp),
    )
}

@Composable
private fun SettingsCardGroup(
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content,
        )
    }
}

@Composable
private fun SettingsCardDivider() {
    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
}

@Composable
private fun SettingsIconBox(icon: ImageVector) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconBox(icon = icon)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconBox(icon = icon)
        Spacer(modifier = Modifier.width(14.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun SettingsInfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconBox(icon = icon)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsPlaceholderRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(0.6f)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconBox(icon = icon)
        Spacer(modifier = Modifier.width(14.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Text(
                text = "Planned",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}
