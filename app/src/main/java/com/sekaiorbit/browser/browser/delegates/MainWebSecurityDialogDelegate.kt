package com.sekaiorbit.browser.browser.delegates

import com.sekaiorbit.browser.browser.MainActivity
import com.sekaiorbit.browser.browser.dialogs.HttpAuthRequest
import com.sekaiorbit.browser.browser.dialogs.HttpsOnlyRequest

internal fun MainActivity.onHttpAuthRequest(request: HttpAuthRequest) {
    uiState.httpAuthRequest?.cancel()
    uiState.httpAuthRequest = request
}

internal fun MainActivity.onHttpsOnlyBlockedRequest(request: HttpsOnlyRequest) {
    uiState.httpsOnlyRequest?.cancel()
    uiState.httpsOnlyRequest = request
}
