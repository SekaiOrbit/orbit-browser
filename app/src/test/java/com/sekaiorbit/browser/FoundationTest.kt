package com.sekaiorbit.browser

import com.sekaiorbit.browser.ui.theme.ACCENT_OPTIONS
import com.sekaiorbit.browser.ui.theme.ACCENT_PALETTES
import com.sekaiorbit.browser.ui.theme.SurfaceIntensity
import com.sekaiorbit.browser.ui.theme.ThemeMode
import com.sekaiorbit.browser.util.extractHost
import com.sekaiorbit.browser.util.formatFileSize
import com.sekaiorbit.browser.util.formatUrlForDisplay
import com.sekaiorbit.browser.util.registeredDomain
import com.sekaiorbit.browser.util.setMeasurementSystemDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoundationTest {
    @Test
    fun allAccentOptionsHavePalettesOrMaterialYou() {
        assertEquals(50, ACCENT_OPTIONS.size)
        for (option in ACCENT_OPTIONS) {
            if (option.key != "material_you") {
                assertTrue("Missing palette for ${option.key}", ACCENT_PALETTES.containsKey(option.key))
            }
        }
        assertEquals(5, SurfaceIntensity.entries.size)
        assertTrue(ThemeMode.isLight(ThemeMode.LIGHT))
    }

    @Test
    fun urlDisplayAndHostExtractionWork() {
        assertEquals("youtube.com/watch?v=1", formatUrlForDisplay("https://www.youtube.com/watch?v=1"))
        assertEquals("about:blank", formatUrlForDisplay("about:blank"))
        assertEquals("m.youtube.com", extractHost("https://M.YouTube.com/watch"))
        assertEquals("youtube.com", registeredDomain("https://m.youtube.com/watch"))
    }

    @Test
    fun fileSizeFormattingRespectsDecimalToggle() {
        setMeasurementSystemDecimal(false)
        assertEquals("1.0 KB", formatFileSize(1024L))
        setMeasurementSystemDecimal(true)
        assertEquals("1.0 KB", formatFileSize(1000L))
        setMeasurementSystemDecimal(false)
    }
}
