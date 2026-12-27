package com.sekaiorbit.browser.util

const val PREF_STRIP_URL_SCHEME = "strip_url_scheme"

fun formatUrlForDisplay(url: String): String {
    val isHttp = url.startsWith("http://", ignoreCase = true) ||
        url.startsWith("https://", ignoreCase = true)
    if (!isHttp) return url
    val noScheme = url.substringAfter("://")
    val noWww = if (noScheme.startsWith("www.", ignoreCase = true)) {
        noScheme.substring(4)
    } else {
        noScheme
    }
    return noWww.removeSuffix("/").ifEmpty { url }
}
