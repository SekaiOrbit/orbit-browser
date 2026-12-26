package com.sekaiorbit.browser.data

import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts and decrypts Orbit Browser backup JSON payloads using PBKDF2-HMAC-SHA256
 * key derivation and AES-256-GCM authenticated encryption.
 */
object BackupCrypto {
    const val FORMAT_V1 = "orbit_encrypted_backup_v1"

    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val CIPHER_ALGORITHM = "AES/GCM/NoPadding"
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_LENGTH_BITS = 128

    private val secureRandom = SecureRandom()

    fun isEncryptedBackup(raw: String): Boolean {
        return Regex("\"format\"\\s*:\\s*\"${Regex.escape(FORMAT_V1)}\"").containsMatchIn(raw)
    }

    fun encrypt(plainText: String, password: String): String {
        require(password.isNotEmpty()) { "Password must not be empty" }

        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { secureRandom.nextBytes(it) }
        val key = deriveKey(password, salt)

        val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        val encoder = Base64.getEncoder()
        val saltB64 = encoder.encodeToString(salt)
        val ivB64 = encoder.encodeToString(iv)
        val cipherB64 = encoder.encodeToString(cipherBytes)

        return """{"format":"$FORMAT_V1","salt":"$saltB64","iv":"$ivB64","cipher":"$cipherB64"}"""
    }

    fun decrypt(payload: String, password: String): String {
        if (password.isEmpty()) {
            throw IllegalArgumentException("Password must not be empty")
        }
        if (!isEncryptedBackup(payload)) {
            throw IllegalArgumentException("Invalid encrypted backup format")
        }

        val saltB64 = extractJsonField(payload, "salt")
            ?: throw IllegalArgumentException("Missing salt in encrypted backup")
        val ivB64 = extractJsonField(payload, "iv")
            ?: throw IllegalArgumentException("Missing iv in encrypted backup")
        val cipherB64 = extractJsonField(payload, "cipher")
            ?: throw IllegalArgumentException("Missing cipher in encrypted backup")

        val decoder = Base64.getDecoder()
        val salt = try {
            decoder.decode(saltB64)
        } catch (e: IllegalArgumentException) {
            throw IllegalArgumentException("Invalid base64 salt", e)
        }
        val iv = try {
            decoder.decode(ivB64)
        } catch (e: IllegalArgumentException) {
            throw IllegalArgumentException("Invalid base64 iv", e)
        }
        val cipherBytes = try {
            decoder.decode(cipherB64)
        } catch (e: IllegalArgumentException) {
            throw IllegalArgumentException("Invalid base64 cipher", e)
        }

        if (salt.isEmpty() || iv.size != IV_BYTES) {
            throw IllegalArgumentException("Invalid salt or IV length")
        }

        val key = deriveKey(password, salt)
        return try {
            val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            val plainBytes = cipher.doFinal(cipherBytes)
            String(plainBytes, Charsets.UTF_8)
        } catch (e: GeneralSecurityException) {
            throw IllegalArgumentException("Decryption failed: wrong password or corrupted payload", e)
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        val keyBytes = try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return SecretKeySpec(keyBytes, "AES")
    }

    private fun extractJsonField(json: String, key: String): String? {
        val match = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\"([^\"]*)\"").find(json)
        return match?.groupValues?.getOrNull(1)
    }
}
