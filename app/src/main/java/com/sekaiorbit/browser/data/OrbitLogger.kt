package com.sekaiorbit.browser.data

import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class OrbitLogLevel(val label: String) {
    INFO("INFO"),
    WARN("WARN"),
    ERROR("ERR"),
    BLOCK("BLOCK"),
    ALLOW("ALLOW"),
}

data class OrbitLogEntry(
    val id: Long,
    val timestamp: String,
    val level: OrbitLogLevel,
    val tag: String,
    val message: String,
)

/**
 * Thread-safe in-app ring-buffer logger for live diagnostics and `.txt` export.
 * Safe to call from any thread or JVM unit tests.
 */
object OrbitLogger {

    private const val MAX_ENTRIES = 1000
    private val lock = Any()
    private var nextId = 1L
    private val entries = ArrayDeque<OrbitLogEntry>(MAX_ENTRIES)
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    private val _logs = MutableStateFlow<List<OrbitLogEntry>>(emptyList())
    val logs: StateFlow<List<OrbitLogEntry>> = _logs.asStateFlow()

    fun i(tag: String, message: String) = log(OrbitLogLevel.INFO, tag, message)

    fun w(tag: String, message: String) = log(OrbitLogLevel.WARN, tag, message)

    fun e(tag: String, message: String, error: Throwable? = null) {
        val full = if (error != null) "$message (${error::class.simpleName}: ${error.message})" else message
        log(OrbitLogLevel.ERROR, tag, full)
    }

    fun block(tag: String, message: String) = log(OrbitLogLevel.BLOCK, tag, message)

    fun allow(tag: String, message: String) = log(OrbitLogLevel.ALLOW, tag, message)

    fun log(level: OrbitLogLevel, tag: String, message: String) {
        val entry = synchronized(lock) {
            if (entries.size >= MAX_ENTRIES) {
                entries.removeFirst()
            }
            val item = OrbitLogEntry(
                id = nextId++,
                timestamp = timeFormat.format(Date()),
                level = level,
                tag = tag,
                message = message,
            )
            entries.addLast(item)
            _logs.value = entries.toList()
            item
        }
        runCatching {
            when (level) {
                OrbitLogLevel.ERROR -> Log.e("Orbit/$tag", entry.message)
                OrbitLogLevel.WARN -> Log.w("Orbit/$tag", entry.message)
                else -> Log.i("Orbit/$tag", "${level.label}: ${entry.message}")
            }
        }
    }

    fun clear() {
        synchronized(lock) {
            entries.clear()
            _logs.value = emptyList()
        }
    }

    fun exportText(header: String = ""): String {
        val snapshot = synchronized(lock) { entries.toList() }
        return buildString {
            if (header.isNotBlank()) {
                appendLine(header.trim())
                appendLine("----------------------------------------")
            }
            snapshot.forEach { entry ->
                append(entry.timestamp)
                append(" [")
                append(entry.level.label)
                append("] [")
                append(entry.tag)
                append("] ")
                appendLine(entry.message)
            }
        }
    }
}
