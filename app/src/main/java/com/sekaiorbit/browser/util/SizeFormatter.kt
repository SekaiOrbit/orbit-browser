package com.sekaiorbit.browser.util

import android.content.Context
import androidx.preference.PreferenceManager
import java.util.Locale

const val PREF_MEASUREMENT_SYSTEM = "measurement_system"
const val MEASUREMENT_SYSTEM_BINARY = "binary"
const val MEASUREMENT_SYSTEM_DECIMAL = "decimal"
const val DEFAULT_MEASUREMENT_SYSTEM = MEASUREMENT_SYSTEM_BINARY

@Volatile
private var useDecimalUnits = false

@Volatile
private var measurementEpoch = 0

val currentMeasurementEpoch: Int get() = measurementEpoch

fun loadMeasurementSystemPreference(context: Context) {
    val raw = PreferenceManager.getDefaultSharedPreferences(context)
        .getString(PREF_MEASUREMENT_SYSTEM, DEFAULT_MEASUREMENT_SYSTEM)
    useDecimalUnits = (raw == MEASUREMENT_SYSTEM_DECIMAL)
}

fun setMeasurementSystemDecimal(decimal: Boolean) {
    if (useDecimalUnits != decimal) {
        useDecimalUnits = decimal
        measurementEpoch++
    }
}

fun formatFileSize(bytes: Long): String = formatWithPrecision(bytes, decimals = 1)

fun formatStorageBytes(bytes: Long): String = formatWithPrecision(bytes, decimals = 2)

private fun formatWithPrecision(bytes: Long, decimals: Int): String {
    val base = if (useDecimalUnits) 1000.0 else 1024.0
    val kb = base
    val mb = kb * base
    val gb = mb * base
    val pattern = "%.${decimals}f"
    return when {
        bytes >= gb -> String.format(Locale.US, "$pattern GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "$pattern MB", bytes / mb)
        bytes >= kb -> String.format(Locale.US, "$pattern KB", bytes / kb)
        else -> "$bytes B"
    }
}
