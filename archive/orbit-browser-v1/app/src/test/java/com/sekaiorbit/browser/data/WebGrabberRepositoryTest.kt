package com.sekaiorbit.browser.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebGrabberRepositoryTest {

    @Test
    fun classifyExtension_mapsAllSupportedCategories() {
        assertEquals(GrabberCategory.VIDEO, WebGrabberRepository.classifyExtension("mp4"))
        assertEquals(GrabberCategory.VIDEO, WebGrabberRepository.classifyExtension(".M3U8"))
        assertEquals(GrabberCategory.IMAGE, WebGrabberRepository.classifyExtension("webp"))
        assertEquals(GrabberCategory.IMAGE, WebGrabberRepository.classifyExtension("SVG"))
        assertEquals(GrabberCategory.AUDIO, WebGrabberRepository.classifyExtension("flac"))
        assertEquals(GrabberCategory.AUDIO, WebGrabberRepository.classifyExtension("opus"))
        assertEquals(GrabberCategory.DOCUMENT, WebGrabberRepository.classifyExtension("pdf"))
        assertEquals(GrabberCategory.DOCUMENT, WebGrabberRepository.classifyExtension("epub"))
        assertEquals(GrabberCategory.ARCHIVE, WebGrabberRepository.classifyExtension("zip"))
        assertEquals(GrabberCategory.ARCHIVE, WebGrabberRepository.classifyExtension("apk"))
        assertEquals(GrabberCategory.OTHER, WebGrabberRepository.classifyExtension("vtt"))
        assertEquals(GrabberCategory.OTHER, WebGrabberRepository.classifyExtension("srt"))
        assertEquals(GrabberCategory.OTHER, WebGrabberRepository.classifyExtension("unknown"))
    }

    @Test
    fun extractResourceUrls_resolvesRelativeAndAbsoluteAndFiltersUnsafeSchemes() {
        val html = """
            <html>
              <body>
                <video poster="/thumbs/cover.jpg" src="media/clip.mp4"></video>
                <img data-src="https://cdn.example.com/pic.png?w=600" />
                <a href="docs/manual.pdf#page=2">Manual</a>
                <a href="docs/manual.pdf#page=5">Manual Duplicate</a>
                <a href="javascript:void(0)">JS</a>
                <img src="data:image/png;base64,AAA" />
                <a href="mailto:test@example.com">Mail</a>
                <a href="#top">Top</a>
              </body>
            </html>
        """.trimIndent()

        val urls = WebGrabberRepository.extractResourceUrls(html, "https://example.com/watch/index.html")

        assertEquals(
            listOf(
                "https://example.com/thumbs/cover.jpg",
                "https://example.com/watch/media/clip.mp4",
                "https://cdn.example.com/pic.png?w=600",
                "https://example.com/watch/docs/manual.pdf",
            ),
            urls,
        )
    }

    @Test
    fun isSameHost_comparesHostsCaseInsensitively() {
        assertTrue(WebGrabberRepository.isSameHost("https://Example.com/a", "http://example.com/b"))
        assertFalse(WebGrabberRepository.isSameHost("https://example.com/a", "https://cdn.example.com/b"))
        assertFalse(WebGrabberRepository.isSameHost("not a url", "https://example.com"))
    }

    @Test
    fun scan_rejectsInvalidSchemesAndClampsDepth() {
        val repo = WebGrabberRepository()

        for (badUrl in listOf("javascript:alert(1)", "file:///etc/passwd", "intent://open", "  ")) {
            repo.scan(badUrl, maxDepth = 99)
            val state = repo.state.value
            assertFalse(state.isScanning)
            assertNotNull(state.error)
            assertEquals(3, state.depth)
            assertTrue(state.items.isEmpty())
        }

        repo.scan("ftp://example.com/archive.zip", maxDepth = 0)
        assertEquals(1, repo.state.value.depth)
        assertNotNull(repo.state.value.error)
    }
}
