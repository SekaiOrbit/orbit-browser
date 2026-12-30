package com.sekaiorbit.browser

import com.sekaiorbit.browser.parental.PinHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class PinHasherTest {
    @Test
    fun saltedHashVerifiesAndRejectsWrongPin() {
        val first = PinHasher.hash("1234")
        val second = PinHasher.hash("1234")
        assertTrue(first.startsWith("pbkdf2:"))
        assertTrue(first != second)
        assertTrue(PinHasher.verify("1234", first).valid)
        assertFalse(PinHasher.verify("1234", first).needsMigration)
        assertFalse(PinHasher.verify("9999", first).valid)
        assertFalse(PinHasher.verify("1234", "corrupt").valid)
    }

    @Test
    fun legacySha256HashVerifiesAndRequestsMigration() {
        val legacy = MessageDigest.getInstance("SHA-256")
            .digest("5678".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val result = PinHasher.verify("5678", legacy)
        assertTrue(result.valid)
        assertTrue(result.needsMigration)
        assertFalse(PinHasher.verify("0000", legacy).valid)
    }
}
