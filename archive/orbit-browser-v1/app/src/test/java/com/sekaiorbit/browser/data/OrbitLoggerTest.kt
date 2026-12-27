package com.sekaiorbit.browser.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OrbitLoggerTest {

    @Before
    fun setUp() {
        OrbitLogger.clear()
    }

    @Test
    fun logsAndExportsFormattedEntries() {
        OrbitLogger.i("Engine", "GeckoView ready")
        OrbitLogger.block("Adblock", "Blocked https://ads.example.com/a.js")
        OrbitLogger.e("FilterList", "Timeout", IllegalStateException("read timed out"))

        val list = OrbitLogger.logs.value
        assertEquals(3, list.size)
        assertEquals(OrbitLogLevel.INFO, list[0].level)
        assertEquals(OrbitLogLevel.BLOCK, list[1].level)
        assertEquals(OrbitLogLevel.ERROR, list[2].level)

        val exported = OrbitLogger.exportText("Orbit Browser Diagnostics")
        assertTrue(exported.contains("Orbit Browser Diagnostics"))
        assertTrue(exported.contains("[BLOCK] [Adblock] Blocked https://ads.example.com/a.js"))
        assertTrue(exported.contains("IllegalStateException: read timed out"))
    }

    @Test
    fun clearEmptiesLogs() {
        OrbitLogger.w("Nav", "Test warning")
        assertEquals(1, OrbitLogger.logs.value.size)
        OrbitLogger.clear()
        assertEquals(0, OrbitLogger.logs.value.size)
    }
}
