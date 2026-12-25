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
}
