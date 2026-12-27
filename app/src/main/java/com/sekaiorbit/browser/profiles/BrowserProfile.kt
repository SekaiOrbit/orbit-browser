package com.sekaiorbit.browser.profiles

data class BrowserProfile(
    val id: String,
    val name: String,
    val colorArgb: Int,
    val isDefault: Boolean = false
)
