package com.example.util

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Local password hashing utility using PBKDF2WithHmacSHA256 with a per-password random salt.
 * Never stores or compares plaintext passwords.
 */
object AdminAuthHelper {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    data class PasswordHash(
        val hashBase64: String,
        val saltBase64: String,
    )

    fun hashPassword(password: CharArray): PasswordHash {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val derived = deriveKey(password, salt)
        return PasswordHash(
            hashBase64 = Base64.encodeToString(derived, Base64.NO_WRAP),
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
        )
    }

    fun verifyPassword(password: CharArray, expectedHashBase64: String, saltBase64: String): Boolean {
        return try {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val expectedHash = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
            val actualHash = deriveKey(password, salt)
            val match = MessageDigest.isEqual(actualHash, expectedHash)
            actualHash.fill(0)
            expectedHash.fill(0)
            match
        } catch (_: Exception) {
            false
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
