package com.sekaiorbit.browser

import com.sekaiorbit.browser.util.extractHost
import com.sekaiorbit.browser.util.measurementSystemEpoch
import com.sekaiorbit.browser.util.setMeasurementSystemDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrbitEngineSanityTest {
    @Test
    fun hostExtractionAndMeasurementSystemWork() {
        assertEquals("addons.mozilla.org", extractHost("https://addons.mozilla.org/en-US/android/"))
        assertEquals("example.com", extractHost("EXAMPLE.COM:8080/path"))

        val before = measurementSystemEpoch
        setMeasurementSystemDecimal(true)
        assertTrue(measurementSystemEpoch >= before)
        setMeasurementSystemDecimal(false)
    }
}
