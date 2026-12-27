package com.sekaiorbit.browser.extensions

data class OrbitExtension(
    val id: String,
    val name: String,
    val version: String,
    val enabled: Boolean,
    val optionsPageUrl: String? = null,
    val isBuiltIn: Boolean = false
)
