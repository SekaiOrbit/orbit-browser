package com.sekaiorbit.browser.parental

import android.content.Context
import androidx.preference.PreferenceManager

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
            .putString(PREF_PIN_HASH, PinHasher.hash(pin))
            .apply()
    }

    fun clearPin(context: Context) {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit()
            .remove(PREF_PIN_HASH)
            .apply()
    }

    fun verifyPin(context: Context, pin: String): Boolean {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val stored = prefs.getString(PREF_PIN_HASH, null) ?: return false
        val result = PinHasher.verify(pin, stored)
        if (result.valid && result.needsMigration) {
            setPin(context, pin)
        }
        return result.valid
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
}
