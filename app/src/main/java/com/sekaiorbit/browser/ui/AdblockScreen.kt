package com.sekaiorbit.browser.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import com.sekaiorbit.browser.data.AdblockFilterList
import com.sekaiorbit.browser.data.AdblockMode
import com.sekaiorbit.browser.data.AdblockState

/**
 * Brave Rust Ad Blocker (`adblock-rust`) settings UI with mode selector,
 * downloadable filter lists, custom ABP rules, and blocked counter.
 */
@Composable
fun AdblockSettingsContent(
    state: AdblockState,
    onSetMode: (AdblockMode) -> Unit,
    onToggleCosmetic: (Boolean) -> Unit,
    onToggleList: (AdblockFilterList, Boolean) -> Unit,
    onDownloadList: (AdblockFilterList) -> Unit,
    onAddCustomRule: (String) -> Boolean,
    onRemoveCustomRule: (String) -> Unit,
) {
    var ruleInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Brave Ad Blocker (adblock-rust)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (state.mode == AdblockMode.OFF) {
                                "Off • ${state.activeRulesCount} rules ready"
                            } else {
                                "${state.mode.label} • ${state.blockedCount} blocked • ${state.activeRulesCount} rules"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.mode != AdblockMode.OFF,
                        onCheckedChange = { enabled ->
                            onSetMode(if (enabled) AdblockMode.STANDARD else AdblockMode.OFF)
                        },
                    )
                }

                if (state.mode != AdblockMode.OFF) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(AdblockMode.STANDARD, AdblockMode.AGGRESSIVE).forEach { mode ->
                            FilterChip(
                                selected = state.mode == mode,
                                onClick = { onSetMode(mode) },
                                label = {
                                    Text(
                                        text = if (mode == AdblockMode.STANDARD) "Standard" else mode.label,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                },
                            )
                        }
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cosmetic & Element Hiding", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Hide ad banners, empty ad slots, and skip YouTube video ads",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.cosmeticFiltering,
                            onCheckedChange = onToggleCosmetic,
                        )
                    }
                }

                Text(
                    text = if (state.mode == AdblockMode.OFF) {
                        "Brave's native Rust engine is off. Enable to block third-party ads and trackers."
                    } else {
                        "${state.mode.description} (automatically turns off Gecko Tracker Protection)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Text(
            text = "Filter Lists",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        if (!state.lastError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = state.lastError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                AdblockFilterList.entries.forEachIndexed { idx, list ->
                    if (idx > 0) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                    val isEnabled = list in state.enabledLists
                    val isDownloaded = list in state.downloadedLists
                    val isDownloading = list in state.downloadingLists
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(list.title, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "${list.description} • ${if (isDownloaded) "Downloaded" else "Not downloaded"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (isDownloading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            IconButton(onClick = { onDownloadList(list) }) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = "Update ${list.title}",
                                )
                            }
                        }
                        Switch(
                            checked = isEnabled,
                            onCheckedChange = { onToggleList(list, it) },
                        )
                    }
                }
            }
        }

        Text(
            text = "Custom Filters",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = ruleInput,
                        onValueChange = { ruleInput = it },
                        label = { Text("||ads.example.com^") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            if (onAddCustomRule(ruleInput)) {
                                ruleInput = ""
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add custom filter",
                        )
                    }
                }

                state.customRules.forEach { rule ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = rule,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onRemoveCustomRule(rule) }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Remove $rule",
                            )
                        }
                    }
                }
            }
        }
    }
}
