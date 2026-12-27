package com.sekaiorbit.browser.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sekaiorbit.browser.data.BrowserSettings

private data class VpnProviderEntry(
    val name: String,
    val description: String,
    val addonUrl: String,
)

private val VPN_PROVIDERS = listOf(
    VpnProviderEntry(
        name = "Mullvad Browser Extension",
        description = "Privacy-focused proxy & anti-tracking extension (bring your own account)",
        addonUrl = "https://addons.mozilla.org/android/addon/mullvad/",
    ),
    VpnProviderEntry(
        name = "Proton VPN",
        description = "Official Firefox add-on for Proton VPN accounts",
        addonUrl = "https://addons.mozilla.org/android/addon/proton-vpn-firefox-extension/",
    ),
    VpnProviderEntry(
        name = "Windscribe",
        description = "Proxy & ad-blocking Firefox extension",
        addonUrl = "https://addons.mozilla.org/android/addon/windscribe/",
    ),
)

/**
 * Manual proxy configuration, Android VPN settings shortcut, and extension-based
 * VPN provider directory (per D13: users bring their own account).
 */
@Composable
fun VpnProxyContent(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val context = LocalContext.current
    var hostInput by remember(settings.proxyHost) { mutableStateOf(settings.proxyHost) }
    var portInput by remember(settings.proxyPort) {
        mutableStateOf(settings.proxyPort.toString())
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.VpnKey,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Manual Proxy", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Configure an HTTP or SOCKS5 proxy",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.proxyEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(proxyEnabled = enabled) }
                        },
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("HTTP", "SOCKS5").forEach { type ->
                        FilterChip(
                            selected = settings.proxyType == type,
                            onClick = { onUpdateSettings { it.copy(proxyType = type) } },
                            label = { Text(type) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = hostInput,
                        onValueChange = { hostInput = it },
                        label = { Text("Host / IP") },
                        singleLine = true,
                        modifier = Modifier.weight(2f),
                    )
                    OutlinedTextField(
                        value = portInput,
                        onValueChange = { portInput = it.filter(Char::isDigit) },
                        label = { Text("Port") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val port = portInput.toIntOrNull()?.coerceIn(1, 65535) ?: 8080
                            onUpdateSettings {
                                it.copy(
                                    proxyHost = hostInput.trim(),
                                    proxyPort = port,
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Save Proxy")
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_VPN_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    },
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("System VPN")
                    }
                }
            }
        }

        Text(
            text = "Provider Extensions (Bring Your Own Account)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
        VPN_PROVIDERS.forEach { provider ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(provider.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = provider.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(onClick = { onOpenUrl(provider.addonUrl) }) {
                        Icon(
                            imageVector = Icons.Filled.OpenInNew,
                            contentDescription = "Open add-on",
                        )
                    }
                }
            }
        }
    }
}
