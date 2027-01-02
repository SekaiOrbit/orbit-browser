package com.sekaiorbit.browser.settings.backuprestore

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Restore
import com.sekaiorbit.browser.R
import com.sekaiorbit.browser.settings.common.SettingSpec
import com.sekaiorbit.browser.settings.common.SettingsGroupSpec

object BackupRestoreSettings {
    val BACKUP = SettingSpec(R.string.backup_row_title, Icons.Filled.Backup, R.string.backup_row_summary)
    val RESTORE = SettingSpec(R.string.restore_row_title, Icons.Filled.Restore, R.string.restore_row_summary)

    val ACTIONS = SettingsGroupSpec(null, BACKUP, RESTORE)

    val groups = listOf(ACTIONS)
}
