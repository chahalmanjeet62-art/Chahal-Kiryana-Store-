package com.example.data

import android.content.Context
import com.example.util.AdminAuthHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local SharedPreferences storage for store owner settings (WhatsApp number & salted admin password hash).
 * Completely offline and never stores plaintext passwords.
 */
class StorePreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _ownerWhatsAppNumber = MutableStateFlow(prefs.getString(KEY_OWNER_WHATSAPP, "") ?: "")
    val ownerWhatsAppNumber: StateFlow<String> = _ownerWhatsAppNumber.asStateFlow()

    private val _isAdminPasswordConfigured = MutableStateFlow(hasStoredAdminPassword())
    val isAdminPasswordConfigured: StateFlow<Boolean> = _isAdminPasswordConfigured.asStateFlow()

    fun saveOwnerWhatsAppNumber(rawNumber: String): Boolean {
        val digits = rawNumber.filter { it.isDigit() }.takeLast(10)
        if (digits.length != 10) return false
        prefs.edit().putString(KEY_OWNER_WHATSAPP, digits).apply()
        _ownerWhatsAppNumber.value = digits
        return true
    }

    private fun hasStoredAdminPassword(): Boolean {
        return !prefs.getString(KEY_ADMIN_HASH, null).isNullOrBlank() &&
            !prefs.getString(KEY_ADMIN_SALT, null).isNullOrBlank()
    }

    fun setAdminPassword(password: String): Boolean {
        if (password.length < MIN_PASSWORD_LENGTH) return false
        val chars = password.toCharArray()
        val hashed = AdminAuthHelper.hashPassword(chars)
        chars.fill('\u0000')
        prefs.edit()
            .putString(KEY_ADMIN_HASH, hashed.hashBase64)
            .putString(KEY_ADMIN_SALT, hashed.saltBase64)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()
        _isAdminPasswordConfigured.value = true
        return true
    }

    fun verifyAdminPassword(password: String): Boolean {
        if (remainingLockoutSeconds() > 0) return false
        val storedHash = prefs.getString(KEY_ADMIN_HASH, null) ?: return false
        val storedSalt = prefs.getString(KEY_ADMIN_SALT, null) ?: return false
        val chars = password.toCharArray()
        val valid = AdminAuthHelper.verifyPassword(chars, storedHash, storedSalt)
        chars.fill('\u0000')

        if (valid) {
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL, 0L)
                .apply()
        } else {
            val attempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
            val editor = prefs.edit().putInt(KEY_FAILED_ATTEMPTS, attempts)
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                editor.putLong(KEY_LOCKOUT_UNTIL, System.currentTimeMillis() + LOCKOUT_DURATION_MS)
                editor.putInt(KEY_FAILED_ATTEMPTS, 0)
            }
            editor.apply()
        }
        return valid
    }

    fun remainingLockoutSeconds(): Long {
        val until = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
        val remainingMs = until - System.currentTimeMillis()
        return if (remainingMs > 0) ((remainingMs + 999L) / 1000L) else 0L
    }

    companion object {
        const val MIN_PASSWORD_LENGTH = 4
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 15_000L

        private const val PREFS_NAME = "chahal_kiryana_prefs"
        private const val KEY_OWNER_WHATSAPP = "owner_whatsapp_number"
        private const val KEY_ADMIN_HASH = "admin_password_hash"
        private const val KEY_ADMIN_SALT = "admin_password_salt"
        private const val KEY_FAILED_ATTEMPTS = "admin_failed_attempts"
        private const val KEY_LOCKOUT_UNTIL = "admin_lockout_until"
    }
}
