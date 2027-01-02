package com.sekaiorbit.browser.settings.devtools

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.R
import com.sekaiorbit.browser.devtools.DevToolsPrefs
import com.sekaiorbit.browser.settings.SettingsActivity
import com.sekaiorbit.browser.settings.common.RowDivider
import com.sekaiorbit.browser.settings.common.SettingsGroup
import com.sekaiorbit.browser.settings.common.SettingsRow
import com.sekaiorbit.browser.settings.common.SettingsScreenScaffold
import com.sekaiorbit.browser.ui.ClintDialog
import com.sekaiorbit.browser.ui.ClintDialogButton
import com.sekaiorbit.browser.ui.ClintDialogFooter
import com.sekaiorbit.browser.ui.ClintSwitch
import com.sekaiorbit.browser.ui.theme.LocalClintColors
import com.sekaiorbit.browser.util.get
import com.sekaiorbit.browser.util.set

@Composable
fun DevToolsPane(activity: SettingsActivity) {
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(activity) }
    val uiState = remember {
        DevToolsUiState(
            initialEnabled = prefs[DevToolsPrefs.ENABLED],
            initialPreserveLog = prefs[DevToolsPrefs.PRESERVE_LOG],
            initialRemoteDebugging = DevToolsPrefs.isRemoteDebuggingEnabled(activity)
        )
    }

    fun setRemoteDebugging(enabled: Boolean) {
        DevToolsPrefs.setRemoteDebuggingEnabled(activity, enabled)
        uiState.remoteDebugging = enabled
    }

    DevToolsScreen(
        state = uiState,
        onEnableClick = {
            uiState.enabled = !uiState.enabled
            prefs[DevToolsPrefs.ENABLED] = uiState.enabled
        },
        onPreserveLogClick = {
            uiState.preserveLog = !uiState.preserveLog
            prefs[DevToolsPrefs.PRESERVE_LOG] = uiState.preserveLog
        },
        onRemoteDebuggingClick = {
            if (uiState.remoteDebugging) setRemoteDebugging(false) else uiState.remoteDebuggingConfirmOpen = true
        },
        onRemoteDebuggingConfirm = {
            uiState.remoteDebuggingConfirmOpen = false
            setRemoteDebugging(true)
        }
    )
}

@Composable
private fun RemoteDebuggingConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = LocalClintColors.current
    ClintDialog(
        title = stringResource(R.string.devtools_remote_confirm_title),
        onDismiss = onDismiss,
        footer = {
            ClintDialogFooter {
                ClintDialogButton(stringResource(R.string.action_cancel), color = colors.secondaryText, onClick = onDismiss)
                Spacer(Modifier.width(8.dp))
                ClintDialogButton(stringResource(R.string.devtools_remote_confirm_action), onClick = onConfirm)
            }
        }
    ) {
        Text(
            stringResource(R.string.devtools_remote_confirm_message),
            color = colors.onSurface,
            fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun DevToolsScreen(
    state: DevToolsUiState,
    onEnableClick: () -> Unit,
    onPreserveLogClick: () -> Unit,
    onRemoteDebuggingClick: () -> Unit,
    onRemoteDebuggingConfirm: () -> Unit
) {
    val colors = LocalClintColors.current

    SettingsScreenScaffold(
        overlay = {
            if (state.remoteDebuggingConfirmOpen) {
                RemoteDebuggingConfirmDialog(
                    onConfirm = onRemoteDebuggingConfirm,
                    onDismiss = { state.remoteDebuggingConfirmOpen = false }
                )
            }
        }
    ) {
        SettingsGroup(DevToolsSettings.TOOLS) {
            SettingsRow(
                DevToolsSettings.ENABLE,
                onClick = onEnableClick,
                trailing = { ClintSwitch(checked = state.enabled) }
            )
            RowDivider(colors.divider)
            SettingsRow(
                DevToolsSettings.PRESERVE_LOG,
                onClick = onPreserveLogClick,
                enabled = state.enabled,
                trailing = { ClintSwitch(checked = state.preserveLog) }
            )
        }
        SettingsGroup(DevToolsSettings.CONNECTION) {
            SettingsRow(
                DevToolsSettings.REMOTE_DEBUGGING,
                onClick = onRemoteDebuggingClick,
                trailing = { ClintSwitch(checked = state.remoteDebugging) }
            )
        }
    }
}
