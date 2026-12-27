package com.sekaiorbit.browser.settings

import android.app.Activity
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentPasteOff
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Https
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.PublicOff
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.privacy.DohProvider
import com.sekaiorbit.browser.privacy.PrivacyPrefs
import com.sekaiorbit.browser.ui.OrbitDialog
import com.sekaiorbit.browser.ui.OrbitOutlinedTextField

@Composable
internal fun PrivacySettingsPane(
    onPrivacyChanged: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }

    var etpLevel by remember { mutableStateOf(prefs.getString("etp_level", "standard") ?: "standard") }
    var cookiePolicy by remember { mutableStateOf(prefs.getString("cookie_policy", "cross_site_trackers") ?: "cross_site_trackers") }
    var customUserAgent by remember { mutableStateOf(prefs.getBoolean("custom_user_agent", true)) }
    var httpsOnly by remember { mutableStateOf(prefs.getBoolean("https_only", true)) }
    var doNotTrack by remember { mutableStateOf(prefs.getBoolean("do_not_track", true)) }
    var strictCerts by remember { mutableStateOf(prefs.getBoolean("strict_certificates", true)) }
    var websiteIsolation by remember { mutableStateOf(prefs.getBoolean("website_isolation", true)) }
    var stripTracking by remember { mutableStateOf(prefs.getBoolean("strip_tracking_params", true)) }

    var privacy by remember { mutableStateOf(PrivacyPrefs.read(context)) }
    var clearOnExit by remember { mutableStateOf(prefs.getBoolean("clear_on_exit", false)) }
    var clearHistoryExit by remember { mutableStateOf(prefs.getBoolean("clear_on_exit_history", false)) }
    var clearCookiesExit by remember { mutableStateOf(prefs.getBoolean("clear_on_exit_cookies", false)) }
    var clearCacheExit by remember { mutableStateOf(prefs.getBoolean("clear_on_exit_cache", false)) }
    var clearTabsExit by remember { mutableStateOf(prefs.getBoolean("clear_on_exit_tabs", false)) }

    var appLockTimeout by remember { mutableStateOf(prefs.getInt("app_lock_timeout", 0)) }
    var screenshotBlocking by remember { mutableStateOf(prefs.getBoolean("screenshot_blocking", false)) }
    var clipboardClearSec by remember { mutableStateOf(prefs.getInt("clipboard_clear_seconds", 0)) }

    var activeDialog by remember { mutableStateOf<String?>(null) }
    var customDohInput by remember { mutableStateOf(privacy.customDohUri) }

    val etpOptions = listOf("standard" to "Standard", "strict" to "Strict", "off" to "Off")
    val cookieOptions = listOf(
        "all_third_party" to "Block all third-party cookies",
        "cross_site_trackers" to "Block cross-site trackers",
        "allow_all" to "Allow all cookies"
    )
    val timeoutOptions = listOf(0 to "Immediately", 30 to "30 seconds", 60 to "1 minute", 300 to "5 minutes")
    val clipboardOptions = listOf(0 to "Off", 30 to "30 seconds", 60 to "1 minute")

    Column {
        SettingsSectionTitle("Tracking protection")
        GroupedSettingsCard {
            SettingsNavRow(
                icon = Icons.Filled.Shield,
                title = "Enhanced Tracking Protection",
                summary = etpOptions.firstOrNull { it.first == etpLevel }?.second ?: "Standard"
            ) { activeDialog = "etp" }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.Cookie,
                title = "Cookies",
                summary = cookieOptions.firstOrNull { it.first == cookiePolicy }?.second ?: "Block cross-site trackers"
            ) { activeDialog = "cookies" }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.LinkOff,
                title = "Strip tracking parameters",
                summary = "Remove known tracking query parameters from URLs",
                checked = stripTracking
            ) { next ->
                stripTracking = next
                prefs.edit().putBoolean("strip_tracking_params", next).apply()
            }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.PrivacyTip,
                title = "Global Privacy Control (GPC)",
                summary = "Tell websites not to sell or share your personal data",
                checked = privacy.globalPrivacyControl
            ) { next ->
                privacy = privacy.copy(globalPrivacyControl = next)
                PrivacyPrefs.save(context, privacy)
                onPrivacyChanged()
            }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.Fingerprint,
                title = "Fingerprinting protection",
                summary = "Limit browser signals used to fingerprint your device",
                checked = privacy.fingerprintingProtection
            ) { next ->
                privacy = privacy.copy(fingerprintingProtection = next)
                PrivacyPrefs.save(context, privacy)
                onPrivacyChanged()
            }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.PublicOff,
                title = "WebRTC leak protection",
                summary = "Prevent local IP address leaks via WebRTC",
                checked = privacy.webrtcLeakProtection
            ) { next ->
                privacy = privacy.copy(webrtcLeakProtection = next)
                PrivacyPrefs.save(context, privacy)
                onPrivacyChanged()
            }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.VisibilityOff,
                title = "Do Not Track",
                summary = "Send a Do Not Track header with requests",
                checked = doNotTrack
            ) { next ->
                doNotTrack = next
                prefs.edit().putBoolean("do_not_track", next).apply()
            }
        }

        SettingsSectionTitle("Security & DNS")
        GroupedSettingsCard {
            SettingsToggleRow(
                icon = Icons.Filled.Https,
                title = "HTTPS-Only Mode",
                summary = "Automatically upgrade connections to HTTPS",
                checked = httpsOnly
            ) { next ->
                httpsOnly = next
                prefs.edit().putBoolean("https_only", next).apply()
            }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.VerifiedUser,
                title = "Strict certificates",
                summary = "Block pages with invalid or untrusted TLS certificates",
                checked = strictCerts
            ) { next ->
                strictCerts = next
                prefs.edit().putBoolean("strict_certificates", next).apply()
            }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.Security,
                title = "Website isolation (Fission)",
                summary = "Isolate each site in its own content process",
                checked = websiteIsolation
            ) { next ->
                websiteIsolation = next
                prefs.edit().putBoolean("website_isolation", next).apply()
            }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.PrivacyTip,
                title = "Custom User-Agent",
                summary = "Use privacy-hardened mobile User-Agent",
                checked = customUserAgent
            ) { next ->
                customUserAgent = next
                prefs.edit().putBoolean("custom_user_agent", next).apply()
            }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.Dns,
                title = "Secure DNS (DoH)",
                summary = privacy.dohProvider.label
            ) { activeDialog = "doh" }
            if (privacy.dohProvider == DohProvider.CUSTOM) {
                SettingsRowDivider()
                SettingsNavRow(
                    icon = Icons.Filled.Dns,
                    title = "Custom DoH Server",
                    summary = privacy.customDohUri.ifBlank { "Tap to enter URL" }
                ) {
                    customDohInput = privacy.customDohUri
                    activeDialog = "custom_doh"
                }
            }
        }

        SettingsSectionTitle("App security")
        GroupedSettingsCard {
            SettingsToggleRow(
                icon = Icons.Filled.Lock,
                title = "App Lock",
                summary = "Require biometric or device PIN to open Orbit",
                checked = privacy.appLockEnabled
            ) { next ->
                privacy = privacy.copy(appLockEnabled = next)
                PrivacyPrefs.save(context, privacy)
            }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.Timer,
                title = "App Lock timeout",
                summary = timeoutOptions.firstOrNull { it.first == appLockTimeout }?.second ?: "Immediately",
                enabled = privacy.appLockEnabled
            ) { activeDialog = "lock_timeout" }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.Screenshot,
                title = "Block screenshots",
                summary = "Prevent screenshots and hide app preview in recents",
                checked = screenshotBlocking
            ) { next ->
                screenshotBlocking = next
                prefs.edit().putBoolean("screenshot_blocking", next).apply()
                (context as? Activity)?.window?.let { win ->
                    if (next) win.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    else win.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.Keyboard,
                title = "Incognito keyboard",
                summary = "Ask keyboard not to learn from private typing",
                checked = privacy.incognitoKeyboard
            ) { next ->
                privacy = privacy.copy(incognitoKeyboard = next)
                PrivacyPrefs.save(context, privacy)
            }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.ContentPasteOff,
                title = "Auto-clear clipboard",
                summary = clipboardOptions.firstOrNull { it.first == clipboardClearSec }?.second ?: "Off"
            ) { activeDialog = "clipboard" }
        }

        SettingsSectionTitle("Data")
        GroupedSettingsCard {
            SettingsToggleRow(
                icon = Icons.Filled.CleaningServices,
                title = "Delete browsing data on exit",
                summary = "Automatically clear selected data when exiting",
                checked = clearOnExit
            ) { next ->
                clearOnExit = next
                prefs.edit().putBoolean("clear_on_exit", next).apply()
            }
            if (clearOnExit) {
                SettingsRowDivider()
                SettingsToggleRow(title = "History", checked = clearHistoryExit) { next ->
                    clearHistoryExit = next; prefs.edit().putBoolean("clear_on_exit_history", next).apply()
                }
                SettingsRowDivider()
                SettingsToggleRow(title = "Cookies & site data", checked = clearCookiesExit) { next ->
                    clearCookiesExit = next; prefs.edit().putBoolean("clear_on_exit_cookies", next).apply()
                }
                SettingsRowDivider()
                SettingsToggleRow(title = "Cached files", checked = clearCacheExit) { next ->
                    clearCacheExit = next; prefs.edit().putBoolean("clear_on_exit_cache", next).apply()
                }
                SettingsRowDivider()
                SettingsToggleRow(title = "Open tabs", checked = clearTabsExit) { next ->
                    clearTabsExit = next; prefs.edit().putBoolean("clear_on_exit_tabs", next).apply()
                }
            }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.DeleteForever,
                title = "Delete browsing data",
                summary = "Clear history, cookies, cache, and site permissions now"
            ) {
                Toast.makeText(context, "Use Site Info or History clear to wipe data", Toast.LENGTH_SHORT).show()
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    when (activeDialog) {
        "etp" -> SettingsChoiceDialog("Enhanced Tracking Protection", etpOptions, etpLevel, onSelect = {
            etpLevel = it
            prefs.edit().putString("etp_level", it).apply()
        }) { activeDialog = null }

        "cookies" -> SettingsChoiceDialog("Cookies", cookieOptions, cookiePolicy, onSelect = {
            cookiePolicy = it
            prefs.edit().putString("cookie_policy", it).apply()
        }) { activeDialog = null }

        "doh" -> SettingsChoiceDialog(
            "Secure DNS (DoH)",
            DohProvider.entries.map { it to it.label },
            privacy.dohProvider,
            onSelect = { provider ->
                privacy = privacy.copy(dohProvider = provider)
                PrivacyPrefs.save(context, privacy)
                onPrivacyChanged()
            }
        ) { activeDialog = null }

        "custom_doh" -> OrbitDialog(
            title = "Custom DoH Server",
            onDismiss = { activeDialog = null },
            confirmText = "Save",
            onConfirm = {
                privacy = privacy.copy(customDohUri = customDohInput.trim())
                PrivacyPrefs.save(context, privacy)
                onPrivacyChanged()
                activeDialog = null
            }
        ) {
            OrbitOutlinedTextField(
                value = customDohInput,
                onValueChange = { customDohInput = it },
                label = "DoH URL",
                placeholder = "https://dns.example/dns-query",
                modifier = Modifier.fillMaxWidth()
            )
        }

        "lock_timeout" -> SettingsChoiceDialog("App Lock timeout", timeoutOptions, appLockTimeout, onSelect = {
            appLockTimeout = it
            prefs.edit().putInt("app_lock_timeout", it).apply()
        }) { activeDialog = null }

        "clipboard" -> SettingsChoiceDialog("Auto-clear clipboard", clipboardOptions, clipboardClearSec, onSelect = {
            clipboardClearSec = it
            prefs.edit().putInt("clipboard_clear_seconds", it).apply()
        }) { activeDialog = null }
    }
}
