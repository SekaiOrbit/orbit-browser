package com.sekaiorbit.browser.parental

import android.content.Context
import androidx.preference.PreferenceManager
import java.security.MessageDigest

enum class ProtectedArea(val key: String, val label: String) {
    WEBSITE_BLOCKER("parental_lock_blocker", "Website Blocker"),
    EXTENSIONS("parental_lock_extensions", "Extensions"),
    HISTORY("parental_lock_history", "History"),
    BACKUP("parental_lock_backup", "Backup & Restore")
}

object ParentalControls {
    private const val PREF_PIN_HASH = "parental_pin_hash"

    fun hasPin(context: Context): Boolean =
        !PreferenceManager.getDefaultSharedPreferences(context).getString(PREF_PIN_HASH, null).isNullOrBlank()

    fun setPin(context: Context, pin: String) {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit()
            .putString(PREF_PIN_HASH, hashPin(pin))
            .apply()
    }

    fun clearPin(context: Context) {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit()
            .remove(PREF_PIN_HASH)
            .apply()
    }

    fun verifyPin(context: Context, pin: String): Boolean {
        val stored = PreferenceManager.getDefaultSharedPreferences(context).getString(PREF_PIN_HASH, null) ?: return false
        return stored == hashPin(pin)
    }

    fun isAreaLocked(context: Context, area: ProtectedArea): Boolean {
        if (!hasPin(context)) return false
        return PreferenceManager.getDefaultSharedPreferences(context).getBoolean(area.key, false)
    }

    fun setAreaLocked(context: Context, area: ProtectedArea, locked: Boolean) {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit()
            .putBoolean(area.key, locked)
            .apply()
    }

    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
