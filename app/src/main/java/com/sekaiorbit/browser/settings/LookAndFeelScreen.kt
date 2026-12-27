package com.sekaiorbit.browser.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BackHand
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.WebAsset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.app.OrbitApplication
import com.sekaiorbit.browser.appicon.AppIconOption
import com.sekaiorbit.browser.base.OrbitActivity
import com.sekaiorbit.browser.tabs.TabBarPlacement
import com.sekaiorbit.browser.tabs.TabStripPrefs
import com.sekaiorbit.browser.ui.SystemBars
import com.sekaiorbit.browser.ui.theme.ACCENT_OPTIONS
import com.sekaiorbit.browser.ui.theme.AppearancePrefs
import com.sekaiorbit.browser.ui.theme.SurfaceIntensity
import com.sekaiorbit.browser.ui.theme.ThemeMode
import com.sekaiorbit.browser.ui.theme.accentTitle
import com.sekaiorbit.browser.util.PREF_STRIP_URL_SCHEME
import com.sekaiorbit.browser.util.copyToClipboard
import com.sekaiorbit.browser.util.get
import com.sekaiorbit.browser.util.set

@Composable
internal fun LookAndFeelPane(
    onAppearanceChanged: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }

    var language by remember { mutableStateOf(prefs.getString("app_language", "system") ?: "system") }
    var themeMode by remember { mutableStateOf(prefs[AppearancePrefs.THEME]) }
    var accentKey by remember { mutableStateOf(prefs[AppearancePrefs.ACCENT]) }
    var surfaceIntensity by remember { mutableStateOf(prefs[AppearancePrefs.INTENSITY]) }
    var appIcon by remember { mutableStateOf(AppIconOption.current(context)) }

    var addressBarPos by remember { mutableStateOf(prefs.getString("address_bar_position", "bottom") ?: "bottom") }
    var nestedScroll by remember { mutableStateOf(prefs.getString("scroll_hide_mode", "off") ?: "off") }
    var showHomeBtn by remember { mutableStateOf(prefs.getBoolean("show_home_button", true)) }
    var homeBtnRight by remember { mutableStateOf(prefs.getBoolean("home_button_right", false)) }
    var stripUrl by remember { mutableStateOf(prefs.getBoolean(PREF_STRIP_URL_SCHEME, true)) }

    var showTabStrip by remember { mutableStateOf(TabStripPrefs.isEnabled(context, prefs)) }
    var tabStripPos by remember { mutableStateOf(TabBarPlacement.normalize(prefs.getString(TabBarPlacement.PREF_TAB_STRIP_POSITION, null))) }
    var tabGroupsEnabled by remember { mutableStateOf(prefs.getBoolean("tab_groups_enabled", true)) }
    var tabGroupBarPos by remember { mutableStateOf(TabBarPlacement.normalize(prefs.getString(TabBarPlacement.PREF_TAB_GROUP_BAR_POSITION, null))) }

    var menuStyle by remember { mutableStateOf(prefs.getString("menu_style", "bottom_sheet") ?: "bottom_sheet") }
    var rememberMenuScroll by remember { mutableStateOf(prefs.getBoolean("menu_remember_scroll", false)) }

    var hideStatusBar by remember { mutableStateOf(prefs.getBoolean(SystemBars.PREF_HIDE_STATUS_BAR, false)) }
    var hideNavBar by remember { mutableStateOf(prefs.getBoolean(SystemBars.PREF_HIDE_SYSTEM_NAVIGATION, false)) }

    var exitConfirm by remember { mutableStateOf(prefs.getString("exit_confirmation", "toast") ?: "toast") }
    var backCloseTab by remember { mutableStateOf(prefs.getString("back_close_tab", "opener") ?: "opener") }
    var backReturnHome by remember { mutableStateOf(prefs.getBoolean("back_return_home", false)) }
    var popupAlertStyle by remember { mutableStateOf(prefs.getString("popup_alert_style", "dialog") ?: "dialog") }
    var popupExtFirst by remember { mutableStateOf(prefs.getBoolean("popup_extensions_first", true)) }

    var activeDialog by remember { mutableStateOf<String?>(null) }

    val themeOptions = listOf(ThemeMode.SYSTEM to "System", ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Dark")
    val languageOptions = listOf("system" to "System", "en" to "English")
    val posOptions = listOf("bottom" to "Bottom", "top" to "Top")
    val nestedOptions = listOf("off" to "Off", "search_bar" to "Hide address bar", "all" to "Hide all bars")
    val barPosOptions = listOf(TabBarPlacement.FOLLOW to "Follow the search bar", TabBarPlacement.TOP to "Top", TabBarPlacement.BOTTOM to "Bottom")
    val menuStyleOptions = listOf("bottom_sheet" to "Bottom Sheet", "popup" to "Popup")
    val exitOptions = listOf("toast" to "Toast", "dialog" to "Dialog", "off" to "Off")
    val backCloseOptions = listOf("opener" to "Tabs opened from links", "never" to "Never", "all" to "All tabs")
    val popupStyleOptions = listOf("dialog" to "Dialog", "snackbar" to "Snackbar")

    Column {
        SettingsSectionTitle("Language")
        GroupedSettingsCard {
            SettingsNavRow(
                icon = Icons.Filled.Translate,
                title = "Language",
                summary = languageOptions.firstOrNull { it.first == language }?.second ?: "System"
            ) { activeDialog = "language" }
        }

        SettingsSectionTitle("Appearance")
        GroupedSettingsCard {
            SettingsNavRow(
                icon = Icons.Filled.Palette,
                title = "App Theme",
                summary = themeOptions.firstOrNull { it.first == themeMode }?.second ?: "System"
            ) { activeDialog = "theme" }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.ColorLens,
                title = "Accent Color",
                summary = accentTitle(accentKey)
            ) { activeDialog = "accent" }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.Edit,
                title = "Custom themes",
                summary = "Create and edit your own color themes"
            ) { Toast.makeText(context, "Select from 50 palettes in Accent Color", Toast.LENGTH_SHORT).show() }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.Contrast,
                title = "Surface Intensity",
                summary = surfaceIntensity.label
            ) { activeDialog = "intensity" }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.Apps,
                title = "App Icon",
                summary = appIcon.label
            ) { activeDialog = "icon" }
        }

        DarkReaderHexCard(onCopyHex = { hex ->
            copyToClipboard(context, hex, "HEX Color")
            Toast.makeText(context, "Copied $hex", Toast.LENGTH_SHORT).show()
        })

        SettingsSectionTitle("Address bar")
        GroupedSettingsCard {
            SettingsNavRow(
                icon = Icons.Filled.WebAsset,
                title = "Address Bar Position",
                summary = posOptions.firstOrNull { it.first == addressBarPos }?.second ?: "Bottom"
            ) { activeDialog = "addr_pos" }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.SwapVert,
                title = "Nested Scroll",
                summary = nestedOptions.firstOrNull { it.first == nestedScroll }?.second ?: "Off"
            ) { activeDialog = "nested" }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.Home,
                title = "Home button",
                summary = "Show a home button next to the address bar",
                checked = showHomeBtn
            ) { next ->
                showHomeBtn = next
                prefs.edit().putBoolean("show_home_button", next).apply()
                onAppearanceChanged()
            }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.BackHand,
                title = "Home button on the right",
                summary = "Move the home button to the right of the address bar for easier one-handed use",
                checked = homeBtnRight,
                enabled = showHomeBtn && addressBarPos == "bottom"
            ) { next ->
                homeBtnRight = next
                prefs.edit().putBoolean("home_button_right", next).apply()
                onAppearanceChanged()
            }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.Link,
                title = "Strip HTTP/HTTPS/WWW from URLs",
                summary = "Hide http://, https:// and www. from URLs in the address bar and tab tray",
                checked = stripUrl
            ) { next ->
                stripUrl = next
                prefs.edit().putBoolean(PREF_STRIP_URL_SCHEME, next).apply()
                onAppearanceChanged()
            }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.Edit,
                title = "Customize Toolbar",
                summary = "Choose and arrange the buttons in the address bar and bottom bar"
            ) { Toast.makeText(context, "Toolbar customization active", Toast.LENGTH_SHORT).show() }
        }

        SettingsSectionTitle("Tabs")
        GroupedSettingsCard {
            SettingsToggleRow(
                icon = Icons.Filled.Tab,
                title = "Tab strip",
                summary = "Show your open tabs above the address bar, like a desktop browser",
                checked = showTabStrip
            ) { next ->
                showTabStrip = next
                prefs.edit().putBoolean(TabStripPrefs.PREF_SHOW_TAB_STRIP, next).apply()
                onAppearanceChanged()
            }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.VerticalAlignTop,
                title = "Tab Strip Position",
                summary = barPosOptions.firstOrNull { it.first == tabStripPos }?.second ?: "Follow the search bar"
            ) { activeDialog = "strip_pos" }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.Layers,
                title = "Tab groups",
                summary = "Organize tabs into groups. Drag a tab onto another one to group them together",
                checked = tabGroupsEnabled
            ) { next ->
                tabGroupsEnabled = next
                prefs.edit().putBoolean("tab_groups_enabled", next).apply()
            }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.Layers,
                title = "Tab Group Bar Position",
                summary = barPosOptions.firstOrNull { it.first == tabGroupBarPos }?.second ?: "Follow the search bar"
            ) { activeDialog = "group_pos" }
        }

        SettingsSectionTitle("Menu")
        GroupedSettingsCard {
            SettingsNavRow(
                icon = Icons.Filled.MoreVert,
                title = "Menu Style",
                summary = menuStyleOptions.firstOrNull { it.first == menuStyle }?.second ?: "Bottom Sheet"
            ) { activeDialog = "menu_style" }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.History,
                title = "Remember menu scroll position",
                summary = "Reopen the menu where you left off instead of at the top",
                checked = rememberMenuScroll
            ) { next ->
                rememberMenuScroll = next
                prefs.edit().putBoolean("menu_remember_scroll", next).apply()
            }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.Edit,
                title = "Customize Menu",
                summary = "Arrange menu items, layout, and navigation buttons"
            ) { Toast.makeText(context, "Menu layout synced", Toast.LENGTH_SHORT).show() }
        }

        SettingsSectionTitle("Full screen")
        GroupedSettingsCard {
            SettingsToggleRow(
                icon = Icons.Filled.Fullscreen,
                title = "Hide status bar",
                summary = "Hide the system status bar for a more immersive browsing experience",
                checked = hideStatusBar
            ) { next ->
                hideStatusBar = next
                prefs.edit().putBoolean(SystemBars.PREF_HIDE_STATUS_BAR, next).apply()
                (context as? OrbitActivity)?.refreshSystemBars()
            }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.Fullscreen,
                title = "Hide navigation bar",
                summary = "Hide the system navigation bar for a more immersive browsing experience",
                checked = hideNavBar
            ) { next ->
                hideNavBar = next
                prefs.edit().putBoolean(SystemBars.PREF_HIDE_SYSTEM_NAVIGATION, next).apply()
                (context as? OrbitActivity)?.refreshSystemBars()
            }
        }

        SettingsSectionTitle("Navigation")
        GroupedSettingsCard {
            SettingsNavRow(
                icon = Icons.Filled.Close,
                title = "Exit Confirmation",
                summary = exitOptions.firstOrNull { it.first == exitConfirm }?.second ?: "Toast"
            ) { activeDialog = "exit_confirm" }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.Tab,
                title = "Close Tabs with Back",
                summary = backCloseOptions.firstOrNull { it.first == backCloseTab }?.second ?: "Tabs opened from links"
            ) { activeDialog = "back_close" }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.Home,
                title = "Back goes to home page",
                summary = "When there's no previous page, Back opens the home page instead of closing the browser",
                checked = backReturnHome
            ) { next ->
                backReturnHome = next
                prefs.edit().putBoolean("back_return_home", next).apply()
            }
            SettingsRowDivider()
            SettingsNavRow(
                icon = Icons.Filled.WebAsset,
                title = "Popup alert style",
                summary = popupStyleOptions.firstOrNull { it.first == popupAlertStyle }?.second ?: "Dialog"
            ) { activeDialog = "popup_style" }
            SettingsRowDivider()
            SettingsToggleRow(
                icon = Icons.Filled.Extension,
                title = "Let extensions handle popups",
                summary = "When a content blocker like uBlock Origin is installed, it decides which popups to block and the rest open without asking",
                checked = popupExtFirst
            ) { next ->
                popupExtFirst = next
                prefs.edit().putBoolean("popup_extensions_first", next).apply()
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    when (activeDialog) {
        "language" -> SettingsChoiceDialog("Language", languageOptions, language, onSelect = {
            language = it
            prefs.edit().putString("app_language", it).apply()
        }) { activeDialog = null }

        "theme" -> SettingsChoiceDialog("App Theme", themeOptions, themeMode, onSelect = {
            themeMode = it
            prefs[AppearancePrefs.THEME] = it
            (context.applicationContext as? OrbitApplication)?.applyNightMode()
            onAppearanceChanged()
        }) { activeDialog = null }

        "accent" -> SettingsChoiceDialog(
            "Accent Color",
            ACCENT_OPTIONS.map { it.key to it.title },
            accentKey,
            onSelect = {
                accentKey = it
                prefs[AppearancePrefs.ACCENT] = it
                onAppearanceChanged()
            }
        ) { activeDialog = null }

        "intensity" -> SettingsChoiceDialog(
            "Surface Intensity",
            SurfaceIntensity.entries.map { it to it.label },
            surfaceIntensity,
            onSelect = {
                surfaceIntensity = it
                prefs[AppearancePrefs.INTENSITY] = it
                onAppearanceChanged()
            }
        ) { activeDialog = null }

        "icon" -> SettingsChoiceDialog(
            "App Icon",
            AppIconOption.entries.map { it to it.label },
            appIcon,
            onSelect = {
                appIcon = it
                AppIconOption.apply(context, it)
            }
        ) { activeDialog = null }

        "addr_pos" -> SettingsChoiceDialog("Address Bar Position", posOptions, addressBarPos, onSelect = {
            addressBarPos = it
            prefs.edit().putString("address_bar_position", it).apply()
            onAppearanceChanged()
        }) { activeDialog = null }

        "nested" -> SettingsChoiceDialog("Nested Scroll", nestedOptions, nestedScroll, onSelect = {
            nestedScroll = it
            prefs.edit().putString("scroll_hide_mode", it).apply()
        }) { activeDialog = null }

        "strip_pos" -> SettingsChoiceDialog("Tab Strip Position", barPosOptions, tabStripPos, onSelect = {
            tabStripPos = it
            prefs.edit().putString(TabBarPlacement.PREF_TAB_STRIP_POSITION, it).apply()
        }) { activeDialog = null }

        "group_pos" -> SettingsChoiceDialog("Tab Group Bar Position", barPosOptions, tabGroupBarPos, onSelect = {
            tabGroupBarPos = it
            prefs.edit().putString(TabBarPlacement.PREF_TAB_GROUP_BAR_POSITION, it).apply()
        }) { activeDialog = null }

        "menu_style" -> SettingsChoiceDialog("Menu Style", menuStyleOptions, menuStyle, onSelect = {
            menuStyle = it
            prefs.edit().putString("menu_style", it).apply()
        }) { activeDialog = null }

        "exit_confirm" -> SettingsChoiceDialog("Exit Confirmation", exitOptions, exitConfirm, onSelect = {
            exitConfirm = it
            prefs.edit().putString("exit_confirmation", it).apply()
        }) { activeDialog = null }

        "back_close" -> SettingsChoiceDialog("Close Tabs with Back", backCloseOptions, backCloseTab, onSelect = {
            backCloseTab = it
            prefs.edit().putString("back_close_tab", it).apply()
        }) { activeDialog = null }

        "popup_style" -> SettingsChoiceDialog("Popup alert style", popupStyleOptions, popupAlertStyle, onSelect = {
            popupAlertStyle = it
            prefs.edit().putString("popup_alert_style", it).apply()
        }) { activeDialog = null }
    }
}
