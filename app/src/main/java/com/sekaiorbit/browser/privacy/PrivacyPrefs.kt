package com.sekaiorbit.browser.privacy

import android.content.Context
import androidx.preference.PreferenceManager

enum class DohProvider(val key: String, val label: String, val trrMode: Int, val uri: String) {
    OFF("off", "Off (System DNS)", 0, ""),
    CLOUDFLARE("cloudflare", "Cloudflare (1.1.1.1)", 2, "https://mozilla.cloudflare-dns.com/dns-query"),
    GOOGLE("google", "Google Public DNS", 2, "https://dns.google/dns-query"),
    QUAD9("quad9", "Quad9", 2, "https://dns.quad9.net/dns-query"),
    CUSTOM("custom", "Custom DoH", 2, "")
}

data class PrivacyConfig(
    val dohProvider: DohProvider = DohProvider.OFF,
    val customDohUri: String = "",
    val globalPrivacyControl: Boolean = true,
    val fingerprintingProtection: Boolean = false,
    val webrtcLeakProtection: Boolean = true,
    val appLockEnabled: Boolean = false,
    val incognitoKeyboard: Boolean = true,
    val autoClearClipboard: Boolean = false
)

object PrivacyPrefs {
    private const val PREF_DOH_PROVIDER = "privacy_doh_provider"
    private const val PREF_CUSTOM_DOH = "privacy_custom_doh_uri"
    private const val PREF_GPC = "privacy_gpc_enabled"
    private const val PREF_FINGERPRINTING = "privacy_fingerprinting_protection"
    private const val PREF_WEBRTC = "privacy_webrtc_protection"
    private const val PREF_APP_LOCK = "privacy_app_lock"
    private const val PREF_INCOGNITO_KB = "privacy_incognito_keyboard"
    private const val PREF_AUTO_CLIPBOARD = "privacy_auto_clear_clipboard"

    fun read(context: Context): PrivacyConfig {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val rawDoh = prefs.getString(PREF_DOH_PROVIDER, DohProvider.OFF.key)
        val doh = DohProvider.entries.firstOrNull { it.key == rawDoh } ?: DohProvider.OFF
        return PrivacyConfig(
            dohProvider = doh,
            customDohUri = prefs.getString(PREF_CUSTOM_DOH, "").orEmpty(),
            globalPrivacyControl = prefs.getBoolean(PREF_GPC, true),
            fingerprintingProtection = prefs.getBoolean(PREF_FINGERPRINTING, false),
            webrtcLeakProtection = prefs.getBoolean(PREF_WEBRTC, true),
            appLockEnabled = prefs.getBoolean(PREF_APP_LOCK, false),
            incognitoKeyboard = prefs.getBoolean(PREF_INCOGNITO_KB, true),
            autoClearClipboard = prefs.getBoolean(PREF_AUTO_CLIPBOARD, false)
        )
    }

    fun save(context: Context, config: PrivacyConfig) {
        PreferenceManager.getDefaultSharedPreferences(context).edit()
            .putString(PREF_DOH_PROVIDER, config.dohProvider.key)
            .putString(PREF_CUSTOM_DOH, config.customDohUri)
            .putBoolean(PREF_GPC, config.globalPrivacyControl)
            .putBoolean(PREF_FINGERPRINTING, config.fingerprintingProtection)
            .putBoolean(PREF_WEBRTC, config.webrtcLeakProtection)
            .putBoolean(PREF_APP_LOCK, config.appLockEnabled)
            .putBoolean(PREF_INCOGNITO_KB, config.incognitoKeyboard)
            .putBoolean(PREF_AUTO_CLIPBOARD, config.autoClearClipboard)
            .apply()
    }
}
