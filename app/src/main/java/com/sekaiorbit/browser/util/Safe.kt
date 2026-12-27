package com.sekaiorbit.browser.util

inline fun ignoreErrors(block: () -> Unit) {
    try {
        block()
    } catch (_: Throwable) {
    }
}
