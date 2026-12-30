package com.sekaiorbit.browser

import com.sekaiorbit.browser.downloads.OrbitDownloadManager
import com.sekaiorbit.browser.engine.EngineDownloadRequest
import com.sekaiorbit.browser.grabber.GrabberCategory
import com.sekaiorbit.browser.grabber.GrabberRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadsAndGrabberTest {
    @Test
    fun downloadFilenameGuessingAndSanitizingWork() {
        assertEquals("archive.zip", OrbitDownloadManager.guessFileName("https://example.com/files/archive.zip?token=1"))
        assertEquals("a_b_c.bin", OrbitDownloadManager.sanitizeFileName("a/b:c.bin"))
        val req = EngineDownloadRequest("https://example.com/file.pdf", "file.pdf", "application/pdf")
        assertEquals("file.pdf", req.fileName)
    }

    @Test
    fun grabberClassifiesAndExtractsLinks() {
        assertEquals(GrabberCategory.IMAGES, GrabberRepository.classifyUrl("https://site.com/pic.webp"))
        assertEquals(GrabberCategory.MEDIA, GrabberRepository.classifyUrl("https://site.com/video.mp4"))
        assertEquals(GrabberCategory.DOCUMENTS, GrabberRepository.classifyUrl("https://site.com/doc.pdf"))
        assertEquals(GrabberCategory.ARCHIVES, GrabberRepository.classifyUrl("https://site.com/pack.zip"))

        val html = """<a href="/docs/guide.pdf">PDF</a><img src="https://cdn.site.com/hero.png"><a href="javascript:void(0)">JS</a>"""
        val links = GrabberRepository.extractLinks("https://site.com/index.html", html)
        assertEquals(2, links.size)
        assertTrue(links.contains("https://site.com/docs/guide.pdf"))
        assertTrue(links.contains("https://cdn.site.com/hero.png"))
    }
}
