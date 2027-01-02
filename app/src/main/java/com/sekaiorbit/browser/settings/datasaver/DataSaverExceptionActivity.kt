package com.sekaiorbit.browser.settings.datasaver

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import com.sekaiorbit.browser.R
import com.sekaiorbit.browser.base.ClintActivity
import com.sekaiorbit.browser.settings.site.AddSiteDialog
import com.sekaiorbit.browser.settings.site.SiteEntry
import com.sekaiorbit.browser.settings.site.SiteListDeleteConfirmDialog
import com.sekaiorbit.browser.settings.site.SiteListScreen
import com.sekaiorbit.browser.settings.site.SiteListUiState
import com.sekaiorbit.browser.settings.sitepermissions.SitePermissionDatabase
import com.sekaiorbit.browser.settings.sitepermissions.SitePermissionManager
import com.sekaiorbit.browser.ui.rememberMaxContentWidth
import com.sekaiorbit.browser.ui.theme.ClintComposeTheme
import com.sekaiorbit.browser.ui.theme.LocalClintColors

class DataSaverExceptionActivity : ClintActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val type = SitePermissionDatabase.TYPE_DATA_SAVER_EXCEPTION

        val listState = SiteListUiState()
        fun reload() {
            listState.allItems = SitePermissionManager.getAllByType(this, type).map { SiteEntry(it.first, it.second, it.third) }
        }
        reload()

        setContent {
            ClintComposeTheme {
                val colors = LocalClintColors.current
                val maxContentWidth = rememberMaxContentWidth(this)

                Box {
                    SiteListScreen(
                        state = listState,
                        maxContentWidth = maxContentWidth,
                        title = stringResource(R.string.data_saver_title),
                        searchHint = stringResource(R.string.data_saver_exception_search_hint),
                        emptyText = stringResource(R.string.data_saver_exception_no_saved_sites),
                        stateLabel = { _ -> stringResource(R.string.data_saver_exception_state_label) to colors.primary },
                        onExit = { finish() },
                        onAddClick = { listState.addDialogOpen = true },
                        onDeleteClick = { listState.deleteConfirmOpen = true }
                    )

                    if (listState.addDialogOpen) {
                        AddSiteDialog(
                            title = stringResource(R.string.data_saver_exception_add_site),
                            showStateChoice = false,
                            onConfirm = { origin, _ ->
                                DataSaverSiteException.add(this@DataSaverExceptionActivity, origin)
                                reload()
                                listState.addDialogOpen = false
                            },
                            onDismiss = { listState.addDialogOpen = false }
                        )
                    }
                    if (listState.deleteConfirmOpen) {
                        SiteListDeleteConfirmDialog(
                            title = stringResource(R.string.data_saver_exception_delete_title),
                            message = stringResource(R.string.data_saver_exception_delete_message, listState.selectedKeys.size),
                            onConfirm = {
                                listState.selectedKeys.forEach { origin -> DataSaverSiteException.remove(this@DataSaverExceptionActivity, origin) }
                                listState.removeSelectedItems()
                                listState.deleteConfirmOpen = false
                                Toast.makeText(this@DataSaverExceptionActivity, getString(R.string.data_saver_exception_items_deleted), Toast.LENGTH_SHORT).show()
                            },
                            onDismiss = { listState.deleteConfirmOpen = false }
                        )
                    }
                }
            }
        }
    }
}
