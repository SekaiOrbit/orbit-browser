package com.sekaiorbit.browser.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExternalLinkValidatorTest {

    @Test
    fun validHttpAndHttpsUrisAreAllowed() {
        assertEquals(
            "https://example.com/path",
            ExternalLinkValidator.validateExternalUri("https://example.com/path")
        )
        assertEquals(
            "http://example.com",
            ExternalLinkValidator.validateExternalUri("  http://example.com  ")
        )
        assertEquals(
            "HTTPS://Example.COM/search?q=orbit",
            ExternalLinkValidator.validateExternalUri("HTTPS://Example.COM/search?q=orbit")
        )
    }

    @Test
    fun dangerousAndUnknownSchemesAreBlocked() {
        val blockedUris = listOf(
            "javascript:alert(1)",
            "JAVASCRIPT:alert(1)",
            "file:///sdcard/test.html",
            "intent://scan/#Intent;end",
            "content://com.example.provider/file",
            "data:text/html,<script>alert(1)</script>",
            "ftp://example.com/file",
            "about:config"
        )

        for (uri in blockedUris) {
            assertNull("Expected null for blocked URI: $uri", ExternalLinkValidator.validateExternalUri(uri))
        }
    }

    @Test
    fun nullBlankAndMissingHostUrisAreBlocked() {
        assertNull(ExternalLinkValidator.validateExternalUri(null))
        assertNull(ExternalLinkValidator.validateExternalUri(""))
        assertNull(ExternalLinkValidator.validateExternalUri("   \t\n  "))
        assertNull(ExternalLinkValidator.validateExternalUri("https://"))
        assertNull(ExternalLinkValidator.validateExternalUri("https:///path"))
        assertNull(ExternalLinkValidator.validateExternalUri("http://:8080"))
        assertNull(ExternalLinkValidator.validateExternalUri("https://user@"))
    }
}
