package com.sekaiorbit.browser.mediacapture

enum class MediaCaptureKind {
    VIDEO,
    AUDIO,
    STREAM,
    SUBTITLE
}

data class CapturedMediaItem(
    val url: String,
    val title: String,
    val kind: MediaCaptureKind,
    val mimeType: String = "",
    val sizeBytes: Long = -1L,
    val detectedAt: Long = System.currentTimeMillis()
)
