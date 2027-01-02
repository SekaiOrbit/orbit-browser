package com.sekaiorbit.browser.settings.menucustomization

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.R
import com.sekaiorbit.browser.base.ClintActivity
import com.sekaiorbit.browser.browser.menu.BrowserMenuCustomizationStore
import com.sekaiorbit.browser.ui.listscreen.ConfirmDialogConfig
import com.sekaiorbit.browser.ui.listscreen.ConfirmDialogHost
import com.sekaiorbit.browser.ui.rememberMaxContentWidth
import com.sekaiorbit.browser.ui.theme.ClintComposeTheme
import android.content.SharedPreferences

class MenuCustomizationActivity : ClintActivity() {

    private lateinit var uiState: MenuCustomizationUiState

    private fun persist(prefs: SharedPreferences) {
        val (order, sections) = uiState.arrangement()
        BrowserMenuCustomizationStore.writeArrangement(prefs, order, sections)
        BrowserMenuCustomizationStore.writeGridColumns(prefs, uiState.gridColumns)
        BrowserMenuCustomizationStore.writeCompact(prefs, uiState.compact)
        BrowserMenuCustomizationStore.writeShowHeader(prefs, uiState.showHeader)
        BrowserMenuCustomizationStore.writeGridLabels(prefs, uiState.gridLabels)
        BrowserMenuCustomizationStore.writeNavSlots(prefs, uiState.navSlots.toList())
        BrowserMenuCustomizationStore.writeShowNavBar(prefs, uiState.showNavBar)
        BrowserMenuCustomizationStore.writeActionsAtBottom(prefs, uiState.actionsAtBottom)
        BrowserMenuCustomizationStore.writeReverseOrder(prefs, uiState.reverseOrder)
        prefs.edit().putString("menu_style", uiState.menuStyle).apply()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val prefs = PreferenceManager.getDefaultSharedPreferences(this)

        uiState = MenuCustomizationUiState(
            BrowserMenuCustomizationStore.readLayout(prefs),
            prefs.getString("menu_style", "popup") ?: "popup"
        )

        setContent {
            ClintComposeTheme {
                val maxContentWidth = rememberMaxContentWidth(this)
                var resetConfirm by remember { mutableStateOf<ConfirmDialogConfig?>(null) }

                Box {
                    MenuCustomizationScreen(
                        state = uiState,
                        maxContentWidth = maxContentWidth,
                        onExit = { finish() },
                        onChanged = { persist(prefs) },
                        onResetClick = {
                            resetConfirm = ConfirmDialogConfig(
                                title = getString(R.string.menu_customization_reset_confirm_title),
                                message = getString(R.string.menu_customization_reset_confirm_message),
                                negativeLabel = getString(R.string.action_cancel),
                                positiveLabel = getString(R.string.menu_customization_reset_action),
                                onPositive = {
                                    BrowserMenuCustomizationStore.resetToDefault(prefs)
                                    uiState.load(BrowserMenuCustomizationStore.readLayout(prefs))
                                }
                            )
                        }
                    )

                    ConfirmDialogHost(resetConfirm) { resetConfirm = null }
                }
            }
        }
    }
}
