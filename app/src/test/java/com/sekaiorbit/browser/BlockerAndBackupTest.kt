package com.sekaiorbit.browser

import com.sekaiorbit.browser.backup.BackupCrypto
import com.sekaiorbit.browser.blocker.WebsiteBlockerManager
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockerAndBackupTest {
    @Test
    fun domainMatchingHandlesSubdomainsAndExactMatches() {
        val set = setOf("doubleclick.net", "ads.youtube.com")
        assertTrue(WebsiteBlockerManager.matchesDomainSet("googleads.g.doubleclick.net", set))
        assertTrue(WebsiteBlockerManager.matchesDomainSet("ads.youtube.com", set))
        assertFalse(WebsiteBlockerManager.matchesDomainSet("m.youtube.com", set))
    }

    @Test
    fun backupCryptoRoundTripAndWrongPasswordRejection() {
        val sample = """{"hello":"orbit"}""".toByteArray(Charsets.UTF_8)
        val encrypted = BackupCrypto.encrypt(sample, "secret-pass-123")
        val decrypted = BackupCrypto.decrypt(encrypted, "secret-pass-123")
        assertArrayEquals(sample, decrypted)

        val failed = runCatching { BackupCrypto.decrypt(encrypted, "wrong-pass") }.isFailure
        assertTrue(failed)
    }
}
