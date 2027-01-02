package com.sekaiorbit.browser.history

import com.sekaiorbit.browser.ui.listscreen.SelectionState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sekaiorbit.browser.parental.ParentalGateRequest
import com.sekaiorbit.browser.ui.listscreen.ConfirmDialogConfig
import com.sekaiorbit.browser.ui.listscreen.ListSortKey
import com.sekaiorbit.browser.ui.listscreen.ListSortOrder

class HistoryUiState : SelectionState<String>() {
    var items by mutableStateOf<List<HistoryItem>>(emptyList())
    var isLoading by mutableStateOf(true)

    var searchQuery by mutableStateOf("")
    var isSearchMode by mutableStateOf(false)
    var sortKey by mutableStateOf(ListSortKey.DATE_ADDED)
    var sortOrder by mutableStateOf(ListSortOrder.DESCENDING)

    var sortMenuOpen by mutableStateOf(false)
    var historyActionsMenuOpen by mutableStateOf(false)
    var selectionOptionsMenuOpen by mutableStateOf(false)

    var deleteConfirm by mutableStateOf<ConfirmDialogConfig?>(null)
    var clearAllConfirm by mutableStateOf<ConfirmDialogConfig?>(null)
    var parentalGate by mutableStateOf<ParentalGateRequest?>(null)
}
