package com.sekaiorbit.browser

import com.sekaiorbit.browser.branding.AppBranding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class EngineBoundaryTest {

    @Test
    fun brandingMatchesLockedPackageId() {
        assertEquals("com.sekaiorbit.browser", AppBranding.PACKAGE_ID)
    }

    @Test
    fun playFlavorDisablesSelfUpdate() {
        if (FlavorConfig.FLAVOR_NAME == "play") {
            assertFalse(FlavorConfig.ALLOW_SELF_UPDATE)
        }
    }
}
