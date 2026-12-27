package com.sekaiorbit.browser

import com.sekaiorbit.browser.appicon.AppIconOption
import com.sekaiorbit.browser.crash.CrashHandler
import com.sekaiorbit.browser.parental.ProtectedArea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParentalAndCrashTest {
    @Test
    fun appIconsAndBugReportTemplateAreValid() {
        assertEquals(9, AppIconOption.entries.size)
        assertEquals(4, ProtectedArea.entries.size)
        val template = CrashHandler.buildBugReportTemplate()
        assertTrue(template.contains("Orbit Browser"))
        assertTrue(template.contains("Steps to reproduce"))
    }
}
