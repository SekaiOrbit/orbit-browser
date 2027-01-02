package com.sekaiorbit.browser.browser.delegates

import com.sekaiorbit.browser.browser.MainActivity
import com.sekaiorbit.browser.browser.dialogs.JsDialogRequest

internal fun MainActivity.onJsDialogRequest(request: JsDialogRequest) {
    uiState.jsDialogRequest?.cancel()
    uiState.jsDialogRequest = request
}
