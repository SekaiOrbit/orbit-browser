package com.sekaiorbit.browser.parental

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Salted PBKDF2 PIN hashing with migration from the legacy unsalted SHA-256 format. */
object PinHasher {
    private const val PREFIX = "pbkdf2:"
    private const val ITERATIONS = 100_000
    private const val SALT_BYTES = 16
    private const val HASH_BYTES = 32
    private val secureRandom = SecureRandom()

    fun hash(pin: String): String {
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        return PREFIX + bytesToHex(salt) + ":" + bytesToHex(pbkdf2(pin, salt))
    }

    /** Returns true if the PIN matches; [needsMigration] is true for legacy SHA-256 hashes. */
    fun verify(pin: String, stored: String): Result {
        if (stored.startsWith(PREFIX)) {
            val parts = stored.removePrefix(PREFIX).split(":")
            if (parts.size != 2) return Result(false, false)
            val salt = runCatching { hexToBytes(parts[0]) }.getOrNull() ?: return Result(false, false)
            val expected = runCatching { hexToBytes(parts[1]) }.getOrNull() ?: return Result(false, false)
            val actual = pbkdf2(pin, salt)
            return Result(actual.size == expected.size && MessageDigest.isEqual(actual, expected), false)
        }
        val legacy = runCatching { hexToBytes(stored) }.getOrNull() ?: return Result(false, false)
        val actual = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
        return Result(actual.size == legacy.size && MessageDigest.isEqual(actual, legacy), true)
    }

    data class Result(val valid: Boolean, val needsMigration: Boolean)

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, HASH_BYTES * 8)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun bytesToHex(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }

    private fun hexToBytes(hex: String): ByteArray {
        require(hex.length % 2 == 0 && hex.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' })
        return ByteArray(hex.length / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}
