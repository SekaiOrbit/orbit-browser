package com.sekaiorbit.browser

import com.sekaiorbit.browser.util.extractHost
import com.sekaiorbit.browser.util.registeredDomain
import org.junit.Assert.assertEquals
import org.junit.Test

class OrbitEngineSanityTest {
    @Test
    fun hostAndRegisteredDomainNormalizeUrls() {
        assertEquals("addons.mozilla.org", extractHost("https://addons.mozilla.org/en-US/android/"))
        assertEquals("mozilla.org", registeredDomain("https://addons.mozilla.org/en-US/android/"))
        assertEquals("example.com", extractHost("EXAMPLE.COM:8080/path"))
    }
}
