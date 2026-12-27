package com.sekaiorbit.browser.profiles

import android.content.Context
import androidx.preference.PreferenceManager

object ActiveProfile {
    private const val PREF_ACTIVE_PROFILE = "active_profile_id"

    fun get(context: Context): String =
        PreferenceManager.getDefaultSharedPreferences(context)
            .getString(PREF_ACTIVE_PROFILE, WebProfiles.DEFAULT_ID)
            ?.ifBlank { WebProfiles.DEFAULT_ID }
            ?: WebProfiles.DEFAULT_ID

    fun set(context: Context, profileId: String) {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit()
            .putString(PREF_ACTIVE_PROFILE, profileId.ifBlank { WebProfiles.DEFAULT_ID })
            .apply()
    }
}
