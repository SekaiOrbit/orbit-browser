package com.sekaiorbit.browser.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlInputResolverTest {

    @Test
    fun blankInputReturnsHomeUrl() {
        assertEquals("https://duckduckgo.com/", UrlInputResolver.resolve(""))
        assertEquals("https://duckduckgo.com/", UrlInputResolver.resolve("   \t\n  "))
        assertEquals(
            "https://www.google.com/search",
            UrlInputResolver.resolve("", "https://www.google.com/search?q=")
        )
        assertEquals("https://duckduckgo.com", UrlInputResolver.resolve("", ""))
    }

    @Test
    fun httpAndHttpsUrlsAreReturnedAsIs() {
        assertEquals("https://example.com", UrlInputResolver.resolve("https://example.com"))
        assertEquals("http://example.com/test?a=1", UrlInputResolver.resolve("  http://example.com/test?a=1  "))
        assertEquals("HTTPS://Example.COM/Path", UrlInputResolver.resolve("HTTPS://Example.COM/Path"))
    }

    @Test
    fun bareDomainsAndLocalhostPrependHttps() {
        assertEquals("https://wikipedia.org", UrlInputResolver.resolve("wikipedia.org"))
        assertEquals("https://example.com/path", UrlInputResolver.resolve("example.com/path"))
        assertEquals(
            "https://en.m.wikipedia.org/wiki/Kotlin",
            UrlInputResolver.resolve("en.m.wikipedia.org/wiki/Kotlin")
        )
        assertEquals("https://localhost", UrlInputResolver.resolve("localhost"))
        assertEquals("https://localhost:8080/api", UrlInputResolver.resolve("localhost:8080/api"))
    }

    @Test
    fun plainSearchQueriesAreEncoded() {
        assertEquals(
            "https://duckduckgo.com/?q=kotlin+coroutines",
            UrlInputResolver.resolve("kotlin coroutines")
        )
        assertEquals(
            "https://duckduckgo.com/?q=orbit",
            UrlInputResolver.resolve("  orbit  ")
        )
        assertEquals(
            "https://search.brave.com/search?q=kotlin+multiplatform",
            UrlInputResolver.resolve("kotlin multiplatform", "https://search.brave.com/search?q=")
        )
    }

    @Test
    fun dangerousSchemesAreBlockedAndTreatedAsSearchQueries() {
        val dangerousInputs = listOf(
            "javascript:alert(1)",
            "javascript:window.alert(1)",
            "JAVASCRIPT:alert(1)",
            "file:///etc/passwd",
            "intent://foo",
            "intent://scan/#Intent;scheme=zxing;end",
            "content://com.example.provider/data"
        )

        for (input in dangerousInputs) {
            val resolved = UrlInputResolver.resolve(input)
            assertTrue("Expected search URL for $input, got $resolved", resolved.startsWith("https://duckduckgo.com/?q="))
            assertFalse("Must not return raw javascript: scheme", resolved.startsWith("javascript:", ignoreCase = true))
            assertFalse("Must not return raw file: scheme", resolved.startsWith("file:", ignoreCase = true))
            assertFalse("Must not return raw intent: scheme", resolved.startsWith("intent:", ignoreCase = true))
            assertFalse("Must not return raw content: scheme", resolved.startsWith("content:", ignoreCase = true))
        }
    }

    @Test
    fun stripTrackingParamsRemovesUtmAndClickIdsPreservingContentParams() {
        assertEquals(
            "https://example.com/article?id=42#top",
            UrlInputResolver.stripTrackingParams(
                "https://example.com/article?utm_source=x&id=42&fbclid=abc123&gclid=xyz#top"
            )
        )
        assertEquals(
            "https://example.com/clean",
            UrlInputResolver.stripTrackingParams("https://example.com/clean?utm_medium=email")
        )
    }
}
