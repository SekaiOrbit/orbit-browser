package com.sekaiorbit.browser.util

import android.util.Base64

data class DecodedDataUri(
    val mimeType: String,
    val bytes: ByteArray
)

fun decodeDataUri(uri: String): DecodedDataUri? {
    if (!uri.startsWith("data:", ignoreCase = true)) return null
    val comma = uri.indexOf(',')
    if (comma <= 5) return null
    val header = uri.substring(5, comma)
    val payload = uri.substring(comma + 1)
    val isBase64 = header.endsWith(";base64", ignoreCase = true)
    val mime = header.substringBefore(';').ifBlank { "application/octet-stream" }
    val bytes = runCatching {
        if (isBase64) Base64.decode(payload, Base64.DEFAULT)
        else payload.toByteArray(Charsets.UTF_8)
    }.getOrNull() ?: return null
    return DecodedDataUri(mime, bytes)
}
