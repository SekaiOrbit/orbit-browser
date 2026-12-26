package com.sekaiorbit.browser.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdblockRepositoryTest {

    @Test
    fun isValidFilterRule_filtersCommentsHeadersAndBlankLines() {
        assertFalse(AdblockRepository.isValidFilterRule(""))
        assertFalse(AdblockRepository.isValidFilterRule("   "))
        assertFalse(AdblockRepository.isValidFilterRule("! Title: EasyList"))
        assertFalse(AdblockRepository.isValidFilterRule("[Adblock Plus 2.0]"))
        assertTrue(AdblockRepository.isValidFilterRule("||ads.example.com^"))
        assertTrue(AdblockRepository.isValidFilterRule("@@||example.com/ok.js^"))
    }
}
