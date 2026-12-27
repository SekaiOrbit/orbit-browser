package com.sekaiorbit.browser.history

data class HistoryItem(
    val id: Long = 0L,
    val url: String,
    val title: String,
    val visitedAt: Long
)
