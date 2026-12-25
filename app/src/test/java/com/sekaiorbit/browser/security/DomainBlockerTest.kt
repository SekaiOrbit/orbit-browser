package com.sekaiorbit.browser.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainBlockerTest {

    @Test
    fun normalizeDomainStripsSchemeWwwAndPath() {
        assertEquals("example.com", DomainBlocker.normalizeDomain("https://www.example.com/path?x=1"))
        assertEquals("sub.test.org", DomainBlocker.normalizeDomain("  sub.test.org  "))
        assertNull(DomainBlocker.normalizeDomain("not a domain"))
        assertNull(DomainBlocker.normalizeDomain(""))
    }

    @Test
    fun isUrlBlockedMatchesExactAndSubdomains() {
        val blocked = setOf("badsite.com", "tracker.net")
        assertTrue(DomainBlocker.isUrlBlocked("https://badsite.com/login", blocked))
        assertTrue(DomainBlocker.isUrlBlocked("https://sub.badsite.com/a", blocked))
        assertFalse(DomainBlocker.isUrlBlocked("https://notbadsite.com", blocked))
        assertFalse(DomainBlocker.isUrlBlocked("https://example.org", blocked))
    }

    @Test
    fun parseHostsContentExtractsDomainsIgnoringCommentsAndLocalhost() {
        val hosts = """
            # Comment line
            127.0.0.1 localhost
            0.0.0.0 ads.example.com # inline comment
            0.0.0.0 tracker.test.org
        """.trimIndent()
        val parsed = DomainBlocker.parseHostsContent(hosts)
        assertEquals(setOf("ads.example.com", "tracker.test.org"), parsed)
    }
}
