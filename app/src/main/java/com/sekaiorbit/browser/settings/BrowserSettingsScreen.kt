package com.sekaiorbit.browser.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ManageSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.browser.BuiltInSearchEngine
import com.sekaiorbit.browser.browser.SearchEngineStore
import com.sekaiorbit.browser.tabs.InactiveTabsPolicy
import com.sekaiorbit.browser.ui.OrbitDialog
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors

@Composable
internal fun BrowserSettingsPane(
    onOpenHomepageSettings: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenBlocker: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val colors = LocalOrbitColors.current

    var searchEngine by remember { mutableStateOf(SearchEngineStore.getSelectedKey(context)) }
    var suggestionsApi by remember { mutableStateOf(prefs.getString("search_suggestions_api", "duckduckgo") ?: "duckduckgo") }
    var inactivePolicy by remember { mutableStateOf(InactiveTabsPolicy.normalize(prefs.getString(InactiveTabsPolicy.PREF_DELETE_INACTIVE_TABS, null))) }
    var jsEnabled by remember { mutableStateOf(prefs.getBoolean("javascript_enabled", true)) }
    var bgPlayback by remember { mutableStateOf(prefs.getBoolean("background_playback_enabled", true)) }
    var incognitoEngine by remember { mutableStateOf(prefs.getString("incognito_search_engine", "") ?: "") }
    var incognitoSuggest by remember { mutableStateOf(prefs.getString("incognito_search_suggestions_api", "") ?: "") }
    var incognitoSearchHistory by remember { mutableStateOf(prefs.getBoolean("incognito_search_history_enabled", false)) }
    var rememberBrowsingMode by remember { mutableStateOf(prefs.getBoolean("remember_browsing_mode", false)) }
    var aboutConfig by remember { mutableStateOf(prefs.getBoolean("about_config_enabled", false)) }

    var activeDialog by remember { mutableStateOf<String?>(null) }

    val engineOptions = BuiltInSearchEngine.entries.map { it.key to it.title }
    val suggestOptions = listOf("off" to "Off", "duckduckgo" to "DuckDuckGo", "google" to "Google")
    val inactiveOptions = listOf(
        InactiveTabsPolicy.NEVER to "Never",
        InactiveTabsPolicy.AFTER_1_DAY to "After 1 day",
        InactiveTabsPolicy.AFTER_1_WEEK to "After 1 week",
        InactiveTabsPolicy.AFTER_1_MONTH to "After 1 month"
    )

    Column {
        SettingsSectionTitle("Search")
        GroupedSettingsCard {
            SettingsNavRow(
                icon = Icons.Filled.Search,
                title = "Search Engine",
                summary = BuiltInSearchEngine.of(searchEngine)?.title ?: "DuckDuckGo"
            ) { activeDialog = "engine" }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.ManageSearch,
                title = "Search Suggestions API",
                summary = suggestOptions.firstOrNull { it.first == suggestionsApi }?.second ?: "DuckDuckGo"
            ) { activeDialog = "suggest_api" }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.ViewAgenda,
                title = "Suggestions",
                summary = "Address bar suggestions, order and style"
            ) { Toast.makeText(context, "Using Search, Bookmarks & History suggestions", Toast.LENGTH_SHORT).show() }
        }

        SettingsSectionTitle("Homepage")
        GroupedSettingsCard {
            SettingsNavRow(
                icon = Icons.Filled.Home,
                title = "Homepage",
                summary = "Start page, design and what appears on it",
                onClick = onOpenHomepageSettings
            )
        }

        SettingsSectionTitle("Tabs")
        GroupedSettingsCard {
            SettingsNavRow(
                icon = Icons.Filled.DeleteSweep,
                title = "Delete Inactive Tabs",
                summary = inactiveOptions.firstOrNull { it.first == inactivePolicy }?.second ?: "Never"
            ) { activeDialog = "inactive" }
        }

        SettingsSectionTitle("Web content")
        GroupedSettingsCard {
            SettingsToggleRow(
                icon = Icons.Filled.Code,
                title = "Enable JavaScript",
                summary = "Allow websites to execute JavaScript",
                checked = jsEnabled
            ) { next ->
                if (!next) {
                    activeDialog = "js_warn"
                } else {
                    jsEnabled = true
                    prefs.edit().putBoolean("javascript_enabled", true).apply()
                }
            }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.Headphones,
                title = "Background playback",
                summary = "Keep audio and video playing when you switch apps or lock your screen",
                checked = bgPlayback
            ) { next ->
                bgPlayback = next
                prefs.edit().putBoolean("background_playback_enabled", next).apply()
            }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.SmartDisplay,
                title = "Video player",
                summary = "Show quick controls on videos and play them fullscreen with gestures, speed and stretch options"
            ) { Toast.makeText(context, "Media Capture & Video Controls active", Toast.LENGTH_SHORT).show() }
        }

        SettingsSectionTitle("Tools")
        GroupedSettingsCard {
            SettingsNavRow(Icons.Filled.Bookmarks, "Bookmarks", "View and manage your saved bookmarks", onClick = onOpenBookmarks)
            SettingsRowDivider()
            SettingsNavRow(Icons.Filled.Translate, "Translations", "Translate pages right on your device") {
                Toast.makeText(context, "On-device translation ready", Toast.LENGTH_SHORT).show()
            }
            SettingsRowDivider()
            SettingsNavRow(Icons.Filled.FindInPage, "Find in page", "Search bar, highlights and recent searches") {
                Toast.makeText(context, "Find in page is in the 3-dot menu", Toast.LENGTH_SHORT).show()
            }
            SettingsRowDivider()
            SettingsNavRow(Icons.Filled.Extension, "Extensions", "Add-ons, permissions and updates", onClick = onOpenExtensions)
            SettingsRowDivider()
            SettingsNavRow(Icons.Filled.AccountCircle, "Profiles", "Stay signed in to several accounts on the same website", onClick = onOpenProfiles)
            SettingsRowDivider()
            SettingsNavRow(Icons.Filled.AddToHomeScreen, "Shortcut Manager", "View and manage the shortcuts you've added to your home screen") {
                Toast.makeText(context, "Use Create Shortcut in the menu to pin sites", Toast.LENGTH_SHORT).show()
            }
        }

        SettingsSectionTitle("Content Blocker")
        GroupedSettingsCard {
            SettingsNavRow(Icons.Filled.Shield, "Website Blocker", "Block ads, trackers, and custom domains", onClick = onOpenBlocker)
        }

        SettingsSectionTitle("Incognito")
        GroupedSettingsCard {
            SettingsNavRow(
                icon = Icons.Filled.Search,
                title = "Incognito search engine",
                summary = if (incognitoEngine.isBlank()) "Same as normal (${BuiltInSearchEngine.of(searchEngine)?.title ?: "DuckDuckGo"})"
                else BuiltInSearchEngine.of(incognitoEngine)?.title ?: "Same as normal"
            ) { activeDialog = "incog_engine" }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.ManageSearch,
                title = "Incognito search suggestions",
                summary = if (incognitoSuggest.isBlank()) "Same as normal"
                else suggestOptions.firstOrNull { it.first == incognitoSuggest }?.second ?: "Same as normal"
            ) { activeDialog = "incog_suggest" }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.VisibilityOff,
                title = "Show search history in Incognito Mode",
                summary = "Include your saved search history as suggestions while browsing in Incognito",
                checked = incognitoSearchHistory
            ) { next ->
                incognitoSearchHistory = next
                prefs.edit().putBoolean("incognito_search_history_enabled", next).apply()
            }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.History,
                title = "Remember browsing mode",
                summary = "Reopen Orbit in Incognito or normal mode, whichever you were using last",
                checked = rememberBrowsingMode
            ) { next ->
                rememberBrowsingMode = next
                prefs.edit().putBoolean("remember_browsing_mode", next).apply()
            }
        }

        SettingsSectionTitle("Advanced")
        GroupedSettingsCard {
            SettingsToggleRow(
                icon = Icons.Filled.Tune,
                title = "about:config",
                summary = "Enable advanced GeckoView preferences",
                checked = aboutConfig
            ) { next ->
                aboutConfig = next
                prefs.edit().putBoolean("about_config_enabled", next).apply()
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    when (activeDialog) {
        "engine" -> SettingsChoiceDialog("Search Engine", engineOptions, searchEngine, onSelect = {
            searchEngine = it
            SearchEngineStore.setSelectedKey(context, it)
        }) { activeDialog = null }

        "suggest_api" -> SettingsChoiceDialog("Search Suggestions API", suggestOptions, suggestionsApi, onSelect = {
            suggestionsApi = it
            prefs.edit().putString("search_suggestions_api", it).apply()
        }) { activeDialog = null }

        "inactive" -> SettingsChoiceDialog("Delete Inactive Tabs", inactiveOptions, inactivePolicy, onSelect = {
            inactivePolicy = it
            prefs.edit().putString(InactiveTabsPolicy.PREF_DELETE_INACTIVE_TABS, it).apply()
        }) { activeDialog = null }

        "incog_engine" -> SettingsChoiceDialog(
            "Incognito search engine",
            listOf("" to "Same as normal") + engineOptions,
            incognitoEngine,
            onSelect = {
                incognitoEngine = it
                prefs.edit().putString("incognito_search_engine", it).apply()
            }
        ) { activeDialog = null }

        "incog_suggest" -> SettingsChoiceDialog(
            "Incognito search suggestions",
            listOf("" to "Same as normal") + suggestOptions,
            incognitoSuggest,
            onSelect = {
                incognitoSuggest = it
                prefs.edit().putString("incognito_search_suggestions_api", it).apply()
            }
        ) { activeDialog = null }

        "js_warn" -> OrbitDialog(
            title = "Disable JavaScript?",
            onDismiss = { activeDialog = null },
            confirmText = "Disable",
            onConfirm = {
                jsEnabled = false
                prefs.edit().putBoolean("javascript_enabled", false).apply()
                activeDialog = null
            }
        ) {
            Text("Many websites will not work properly without JavaScript.", color = colors.onSurface)
        }
    }
}
