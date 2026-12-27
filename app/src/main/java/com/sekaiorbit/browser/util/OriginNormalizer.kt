package com.sekaiorbit.browser.util

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

fun extractHost(input: String): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return ""
    val normalized = if (trimmed.contains("://")) trimmed else "https://$trimmed"
    normalized.toHttpUrlOrNull()?.host?.let { return it.lowercase() }
    return trimmed
        .substringAfter("://")
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')
        .substringAfterLast('@')
        .substringBefore(':')
        .lowercase()
}

fun registeredDomain(host: String): String {
    val clean = extractHost(host)
    if (clean.isEmpty()) return ""
    val psl = runCatching { "https://$clean".toHttpUrlOrNull()?.topPrivateDomain() }.getOrNull()
    if (!psl.isNullOrBlank()) return psl
    val parts = clean.split('.')
    return if (parts.size >= 2) parts.takeLast(2).joinToString(".") else clean
}
