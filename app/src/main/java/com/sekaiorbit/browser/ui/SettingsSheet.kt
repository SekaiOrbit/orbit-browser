package com.sekaiorbit.browser.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.sekaiorbit.browser.FlavorConfig
import com.sekaiorbit.browser.branding.AppBranding
import com.sekaiorbit.browser.data.BrowserSettings
import com.sekaiorbit.browser.data.SearchEngine
import com.sekaiorbit.browser.data.ThemeMode
import com.sekaiorbit.browser.security.UrlInputResolver

/**
 * Full settings and about sheet covering Appearance, Search, Privacy, Advanced engine options,
 * planned feature placeholders, and third-party notices.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSheetContent(
    settings: BrowserSettings,
    engineVersion: String,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onClearBrowsingData: () -> Unit,
) {
    var homeInput by remember(settings.homePageUrl) { mutableStateOf(settings.homePageUrl) }
    var dataCleared by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader("Appearance & UI")
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Theme Mode",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
        }

        item {
            SettingsSwitchRow(
                title = "Material You Dynamic Color",
                subtitle = "Use wallpaper-derived colors on Android 12+",
                checked = settings.dynamicColor,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(dynamicColor = checked) }
                },
            )
        }

        item {
            SettingsSwitchRow(
                title = "AMOLED Pure Black",
                subtitle = "Use true black surfaces in dark theme",
                checked = settings.amoledDark,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(amoledDark = checked) }
                },
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Address Bar Position",
                    style = MaterialTheme.typography.bodyLarge,
                )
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
        }

        item {
            SettingsSwitchRow(
                title = "Compact Toolbar",
                subtitle = "Hide Reload/Stop button for a minimal bar",
                checked = settings.compactToolbar,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(compactToolbar = checked) }
                },
            )
        }

        item {
            PlannedFeatureRow(
                title = "Reader Mode",
                subtitle = "Distraction-free article view",
            )
        }

        item {
            PlannedFeatureRow(
                title = "Custom Accent & Themes",
                subtitle = "Additional curated color palettes",
            )
        }

        item { HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp)) }

        item {
            SectionHeader("General & Search")
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Default Search Engine",
                    style = MaterialTheme.typography.bodyLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SearchEngine.entries.forEach { engine ->
                        FilterChip(
                            selected = settings.searchEngine == engine,
                            onClick = { onUpdateSettings { it.copy(searchEngine = engine) } },
                            label = { Text(engine.label) },
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Home Page URL",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = homeInput,
                        onValueChange = { homeInput = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("https://en.m.wikipedia.org") },
                    )
                    FilledTonalButton(
                        onClick = {
                            val resolved = UrlInputResolver.resolve(
                                homeInput,
                                settings.searchEngine.searchUrlTemplate,
                            )
                            homeInput = resolved
                            onUpdateSettings { it.copy(homePageUrl = resolved) }
                        },
                    ) {
                        Text("Save")
                    }
                }
            }
        }

        item { HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp)) }

        item {
            SectionHeader("Privacy & Security")
        }

        item {
            SettingsSwitchRow(
                title = "HTTPS-Only Mode",
                subtitle = "Prefer encrypted connections",
                checked = settings.httpsOnly,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(httpsOnly = checked) }
                },
            )
        }

        item {
            SettingsSwitchRow(
                title = "Enhanced Tracker Blocking",
                subtitle = "Block known cross-site trackers",
                checked = settings.trackerBlocking,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(trackerBlocking = checked) }
                },
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                FilledTonalButton(
                    onClick = {
                        onClearBrowsingData()
                        dataCleared = true
                    },
                ) {
                    Text("Clear Browsing Data")
                }
                if (dataCleared) {
                    Text(
                        text = "Browsing data cleared",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        item {
            PlannedFeatureRow(
                title = "Built-in VPN / Proxy List",
                subtitle = "Per-tab or global proxy routing",
            )
        }

        item { HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp)) }

        item {
            SectionHeader("Advanced & Content")
        }

        item {
            SettingsSwitchRow(
                title = "JavaScript Enabled",
                subtitle = "Allow pages to run scripts",
                checked = settings.javaScriptEnabled,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(javaScriptEnabled = checked) }
                },
            )
        }

        item {
            SettingsSwitchRow(
                title = "Request Desktop Site",
                subtitle = "Load desktop layout by default",
                checked = settings.desktopMode,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(desktopMode = checked) }
                },
            )
        }

        item {
            PlannedFeatureRow(
                title = "Add-ons / Extensions",
                subtitle = "Signed Mozilla add-on support",
            )
        }

        item {
            PlannedFeatureRow(
                title = "Auto-Update Engine",
                subtitle = "Automated GeckoView release updates",
            )
        }

        item { HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp)) }

        item {
            SectionHeader("About & Credits")
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${AppBranding.APP_NAME} (${AppBranding.PACKAGE_ID}, Flavor: ${FlavorConfig.FLAVOR_NAME})",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = "Engine: GeckoView $engineVersion",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Mozilla GeckoView (MPL-2.0)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "AndroidX, Jetpack Compose & Material 3 (Apache-2.0)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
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
private fun PlannedFeatureRow(
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(0.6f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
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
