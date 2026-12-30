package com.sekaiorbit.browser

import com.sekaiorbit.browser.util.UrlSafety
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlSafetyTest {
    @Test
    fun allowsOnlyWellFormedHttpAndHttpsUrls() {
        assertEquals("https://example.com/path?a=1", UrlSafety.sanitizeLink("  https://example.com/path?a=1  "))
        assertEquals("http://localhost:8080/", UrlSafety.sanitizeLink("http://localhost:8080/"))
        assertNull(UrlSafety.sanitizeLink("https://"))
        assertNull(UrlSafety.sanitizeLink("https://exa mple.com"))
        assertNull(UrlSafety.sanitizeLink(""))
        assertNull(UrlSafety.sanitizeLink(null))
    }

    @Test
    fun blocksDangerousSchemesFromWebContentAndIntents() {
        val dangerous = listOf(
            "javascript:alert(1)",
            "JAVASCRIPT:void(0)",
            "file:///sdcard/secret.txt",
            "intent://scan/#Intent;scheme=zxing;end",
            "data:text/html,<script>alert(1)</script>",
            "content://com.example.provider/secret"
        )
        for (url in dangerous) {
            assertFalse("Should reject $url", UrlSafety.isAllowedHttpUrl(url))
            assertTrue("Should flag scheme in $url", UrlSafety.hasBlockedScheme(url))
            assertNull(UrlSafety.sanitizeLink(url))
        }
    }

    @Test
    fun onlyHttpsMozillaAddonsUrlsAreAllowedForAddons() {
        assertTrue(UrlSafety.isMozillaAddonUrl("https://addons.mozilla.org/firefox/downloads/file/123/ublock_origin.xpi"))
        assertFalse(UrlSafety.isMozillaAddonUrl("http://addons.mozilla.org/firefox/downloads/file/123/ublock.xpi"))
        assertFalse(UrlSafety.isMozillaAddonUrl("https://evil.example.com/ublock.xpi"))
        assertFalse(UrlSafety.isMozillaAddonUrl("https://addons.mozilla.org.evil.com/ublock.xpi"))
    }
}
