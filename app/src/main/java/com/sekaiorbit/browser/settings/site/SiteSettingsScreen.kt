package com.sekaiorbit.browser.settings.site
import com.sekaiorbit.browser.settings.common.SettingsGroup

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sekaiorbit.browser.R
import com.sekaiorbit.browser.settings.common.RowDivider
import com.sekaiorbit.browser.settings.common.SettingsRow
import com.sekaiorbit.browser.settings.common.SettingsScreenScaffold
import com.sekaiorbit.browser.settings.desktopmode.DesktopModeActivity
import com.sekaiorbit.browser.settings.sitepermissions.SitePermissionActivity
import com.sekaiorbit.browser.ui.theme.LocalClintColors

@Composable
fun SiteSettingsScreen(
    state: SiteSettingsUiState,
    onCameraClick: () -> Unit,
    onMicClick: () -> Unit,
    onLocationClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onClipboardClick: () -> Unit,
    onOpenInAppClick: () -> Unit,
    onDesktopModeClick: () -> Unit,
    onDataSaverClick: () -> Unit
) {
    val colors = LocalClintColors.current

    SettingsScreenScaffold {
        SettingsGroup(SiteSettings.PERMISSIONS) {
            SettingsRow(
                SiteSettings.CAMERA,
                onClick = onCameraClick,
                summary = stringResource(permissionSummaryRes(state.cameraBehavior))
            )
            RowDivider(colors.divider)
            SettingsRow(
                SiteSettings.MIC,
                onClick = onMicClick,
                summary = stringResource(permissionSummaryRes(state.micBehavior))
            )
            RowDivider(colors.divider)
            SettingsRow(
                SiteSettings.LOCATION,
                onClick = onLocationClick,
                summary = stringResource(permissionSummaryRes(state.locationBehavior))
            )
            RowDivider(colors.divider)
            SettingsRow(
                SiteSettings.NOTIFICATIONS,
                onClick = onNotificationsClick,
                summary = stringResource(permissionSummaryRes(state.notificationsBehavior))
            )
            RowDivider(colors.divider)
            SettingsRow(
                SiteSettings.CLIPBOARD,
                onClick = onClipboardClick,
                summary = stringResource(permissionSummaryRes(state.clipboardBehavior))
            )
        }

        SettingsGroup(SiteSettings.OPEN_IN_APP_SECTION) {
            SettingsRow(
                SiteSettings.OPEN_IN_APP,
                onClick = onOpenInAppClick,
                summary = stringResource(openInAppSummaryRes(state.openInAppBehavior))
            )
        }

        SettingsGroup(SiteSettings.DESKTOP_MODE_SECTION) {
            SettingsRow(
                SiteSettings.DESKTOP_MODE,
                onClick = onDesktopModeClick,
                summary = stringResource(
                    if (state.desktopModeSaveState == DesktopModeActivity.VALUE_DO_NOT_SAVE)
                        R.string.desktop_mode_do_not_save_state
                    else
                        R.string.desktop_mode_save_state
                )
            )
        }

        SettingsGroup(SiteSettings.DATA_SAVER_SECTION) {
            SettingsRow(SiteSettings.DATA_SAVER, onClick = onDataSaverClick)
        }
    }
}

private fun permissionSummaryRes(behavior: String): Int = when (behavior) {
    SitePermissionActivity.PREF_VALUE_DENY -> R.string.site_permission_always_deny
    SitePermissionActivity.PREF_VALUE_ALLOW -> R.string.site_permission_always_allow
    else -> R.string.site_permission_ask_first
}

private fun openInAppSummaryRes(behavior: String): Int = when (behavior) {
    SitePermissionActivity.PREF_VALUE_STAY -> R.string.open_in_app_mode_stay
    SitePermissionActivity.PREF_VALUE_OPEN -> R.string.open_in_app_mode_open
    else -> R.string.open_in_app_mode_ask
}
