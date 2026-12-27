package com.sekaiorbit.browser.update

import android.content.Context

object UpdateChecker {
    fun checkForUpdates(context: Context, onResult: (String?) -> Unit) {
        onResult(null)
    }
}
