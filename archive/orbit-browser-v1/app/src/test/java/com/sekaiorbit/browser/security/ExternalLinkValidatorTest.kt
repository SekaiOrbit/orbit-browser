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
        assertNull(ExternalLinkValidator.validateExternalUri("https://evil.com\\@good.com"))
        assertNull(ExternalLinkValidator.validateExternalUri("https://trusted.com@evil.com"))
        assertNull(ExternalLinkValidator.validateExternalUri("https://example.com/\r\npath"))
        assertNull(ExternalLinkValidator.validateExternalUri("https://example.com\t/path"))
    }

    @Test
    fun classifyOutgoingUriAllowsHttpHttpsAndAboutInEngine() {
        assertEquals(
            OutgoingLinkDecision.ALLOW_IN_ENGINE,
            ExternalLinkValidator.classifyOutgoingUri("https://example.com/path", hasUserGesture = false)
        )
        assertEquals(
            OutgoingLinkDecision.ALLOW_IN_ENGINE,
            ExternalLinkValidator.classifyOutgoingUri("http://example.com", hasUserGesture = true)
        )
        assertEquals(
            OutgoingLinkDecision.ALLOW_IN_ENGINE,
            ExternalLinkValidator.classifyOutgoingUri("about:blank", hasUserGesture = false)
        )
    }

    @Test
    fun classifyOutgoingUriBlocksDangerousAndBlankUris() {
        val blocked = listOf(
            null,
            "",
            "   ",
            "file:///sdcard/test.html",
            "javascript:alert(1)",
            "java\tscript:alert(1)",
            "content://com.example.provider/file",
            "data:text/html,<script>alert(1)</script>",
            "blob:https://example.com/123",
            "filesystem:https://example.com/temporary/file.txt",
            "view-source:https://example.com",
            "jar:file:///sdcard/app.apk!/assets/index.html",
            "resource://gre/modules/AppConstants.jsm",
            "moz-extension://uuid/popup.html",
            "about:config"
        )
        for (uri in blocked) {
            assertEquals(
                "Expected BLOCK for $uri",
                OutgoingLinkDecision.BLOCK,
                ExternalLinkValidator.classifyOutgoingUri(uri, hasUserGesture = true)
            )
            assertEquals(
                "Expected BLOCK for $uri",
                OutgoingLinkDecision.BLOCK,
                ExternalLinkValidator.classifyOutgoingUri(uri, hasUserGesture = false)
            )
        }
    }

    @Test
    fun classifyOutgoingUriRequiresUserGestureForExternalSchemes() {
        assertEquals(
            OutgoingLinkDecision.ASK_EXTERNAL_APP,
            ExternalLinkValidator.classifyOutgoingUri("mailto:a@b.com", hasUserGesture = true)
        )
        assertEquals(
            OutgoingLinkDecision.BLOCK,
            ExternalLinkValidator.classifyOutgoingUri("mailto:a@b.com", hasUserGesture = false)
        )
        assertEquals(
            OutgoingLinkDecision.ASK_EXTERNAL_APP,
            ExternalLinkValidator.classifyOutgoingUri("intent://scan/#Intent;end", hasUserGesture = true)
        )
        assertEquals(
            OutgoingLinkDecision.BLOCK,
            ExternalLinkValidator.classifyOutgoingUri("intent://scan/#Intent;end", hasUserGesture = false)
        )
    }
}
