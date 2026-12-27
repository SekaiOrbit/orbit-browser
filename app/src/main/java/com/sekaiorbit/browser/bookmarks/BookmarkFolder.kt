package com.sekaiorbit.browser.bookmarks

data class BookmarkFolder(
    val id: Long = 0L,
    val name: String,
    val parentId: Long? = null,
    val position: Int = 0
)
