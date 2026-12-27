package com.sekaiorbit.browser.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class DownloadSanitizerTest {

    @Test
    fun normalNamesArePreservedAndTrimmed() {
        assertEquals("report.pdf", DownloadRepository.sanitizeFileName("report.pdf"))
        assertEquals("my archive.zip", DownloadRepository.sanitizeFileName("  my archive.zip  "))
    }

    @Test
    fun pathTraversalSeparatorsAreStripped() {
        val sanitizedUnix = DownloadRepository.sanitizeFileName("../../evil.apk")
        assertFalse(sanitizedUnix.contains("/"))
        assertFalse(sanitizedUnix.contains("\\"))
        assertEquals("....evil.apk", sanitizedUnix)

        val sanitizedWindows = DownloadRepository.sanitizeFileName("..\\..\\evil.apk")
        assertFalse(sanitizedWindows.contains("/"))
        assertFalse(sanitizedWindows.contains("\\"))
        assertEquals("....evil.apk", sanitizedWindows)

        val sanitizedNested = DownloadRepository.sanitizeFileName("folder/sub\\file.txt")
        assertEquals("foldersubfile.txt", sanitizedNested)
    }

    @Test
    fun blankWhitespaceAndOnlySeparatorsFallbackToDownload() {
        assertEquals("download", DownloadRepository.sanitizeFileName(""))
        assertEquals("download", DownloadRepository.sanitizeFileName("   \t\n  "))
        assertEquals("download", DownloadRepository.sanitizeFileName("///\\\\\\"))
        assertEquals("download", DownloadRepository.sanitizeFileName("."))
        assertEquals("download", DownloadRepository.sanitizeFileName(".."))
    }

    @Test
    fun resolveSubfolder_categorizesByMimeAndExtension() {
        assertEquals("Orbit/Images", DownloadRepository.resolveSubfolder("photo.png", "image/png"))
        assertEquals("Orbit/Videos", DownloadRepository.resolveSubfolder("clip.mp4", null))
        assertEquals("Orbit/Audio", DownloadRepository.resolveSubfolder("track.mp3", "audio/mpeg"))
        assertEquals("Orbit/Documents", DownloadRepository.resolveSubfolder("doc.pdf", "application/pdf"))
        assertEquals("Orbit/Archives", DownloadRepository.resolveSubfolder("bundle.zip", null))
        assertEquals("Orbit/Apps", DownloadRepository.resolveSubfolder("app.apk", null))
        assertEquals("Orbit/Other", DownloadRepository.resolveSubfolder("data.bin", null))
    }
}
