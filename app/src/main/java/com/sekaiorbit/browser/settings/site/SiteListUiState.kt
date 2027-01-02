package com.sekaiorbit.browser.settings.site

import com.sekaiorbit.browser.ui.listscreen.SelectionState
import com.sekaiorbit.browser.ui.listscreen.ListSortKey
import com.sekaiorbit.browser.ui.listscreen.ListSortOrder

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class SiteListUiState : SelectionState<String>() {
    var allItems by mutableStateOf<List<SiteEntry>>(emptyList())
    var searchQuery by mutableStateOf("")
    var isSearchMode by mutableStateOf(false)
    var sortKey by mutableStateOf(ListSortKey.DATE_ADDED)
    var sortOrder by mutableStateOf(ListSortOrder.DESCENDING)
    var sortMenuOpen by mutableStateOf(false)
    var moreOptionsMenuOpen by mutableStateOf(false)
    var addDialogOpen by mutableStateOf(false)
    var deleteConfirmOpen by mutableStateOf(false)

    fun removeSelectedItems() {
        allItems = allItems.filterNot { it.origin in selectedKeys }
        exitSelectionMode()
    }
}
