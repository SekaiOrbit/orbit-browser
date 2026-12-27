package com.sekaiorbit.browser.util

import android.content.SharedPreferences

class BoolPref(val key: String, val default: Boolean)
class StringPref(val key: String, val default: String)
class IntPref(val key: String, val default: Int)

class EnumPref<E : Enum<E>>(
    val key: String,
    val default: E,
    private val entries: List<E>,
    private val keySelector: (E) -> String
) {
    fun decode(raw: String?): E = entries.firstOrNull { keySelector(it) == raw } ?: default
    fun encode(value: E): String = keySelector(value)
}

operator fun SharedPreferences.get(pref: BoolPref): Boolean = getBoolean(pref.key, pref.default)
operator fun SharedPreferences.set(pref: BoolPref, value: Boolean) {
    edit().putBoolean(pref.key, value).apply()
}

operator fun SharedPreferences.get(pref: StringPref): String = getString(pref.key, pref.default) ?: pref.default
operator fun SharedPreferences.set(pref: StringPref, value: String) {
    edit().putString(pref.key, value).apply()
}

operator fun SharedPreferences.get(pref: IntPref): Int = getInt(pref.key, pref.default)
operator fun SharedPreferences.set(pref: IntPref, value: Int) {
    edit().putInt(pref.key, value).apply()
}

operator fun <E : Enum<E>> SharedPreferences.get(pref: EnumPref<E>): E =
    pref.decode(getString(pref.key, null))

operator fun <E : Enum<E>> SharedPreferences.set(pref: EnumPref<E>, value: E) {
    edit().putString(pref.key, pref.encode(value)).apply()
}
