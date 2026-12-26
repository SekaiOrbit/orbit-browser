package com.sekaiorbit.browser.data

import android.os.Process
import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class OrbitLogLevel(val label: String) {
    VERBOSE("VRB"),
    DEBUG("DBG"),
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
    val isLogcat: Boolean = false,
)

/**
 * Thread-safe in-app ring-buffer logger + Android `logcat` process capture
 * for Android Studio / VS Code style diagnostics and `.txt` export.
 */
object OrbitLogger {

    private const val MAX_ENTRIES = 2000
    private val lock = Any()
    private var nextId = 1L
    private val entries = ArrayDeque<OrbitLogEntry>(MAX_ENTRIES)
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private val logcatStarted = AtomicBoolean(false)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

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

    fun log(level: OrbitLogLevel, tag: String, message: String, isLogcat: Boolean = false) {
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
                isLogcat = isLogcat,
            )
            entries.addLast(item)
            _logs.value = entries.toList()
            item
        }
        if (!isLogcat) {
            runCatching {
                when (level) {
                    OrbitLogLevel.ERROR -> Log.e("Orbit/$tag", entry.message)
                    OrbitLogLevel.WARN -> Log.w("Orbit/$tag", entry.message)
                    else -> Log.i("Orbit/$tag", "${level.label}: ${entry.message}")
                }
            }
        }
    }

    /**
     * Streams this app process's own `logcat` (GeckoView, WebExtension, System, JNI/Rust)
     * into [logs] in real time without requiring `READ_LOGS` permission.
     */
    fun startLogcatCapture() {
        if (!logcatStarted.compareAndSet(false, true)) return
        ioScope.launch {
            runCatching {
                val pid = Process.myPid()
                val proc = Runtime.getRuntime().exec(arrayOf("logcat", "-v", "time", "--pid=$pid"))
                BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
                    while (true) {
                        val line = reader.readLine() ?: break
                        parseLogcatLine(line)?.let { (level, tag, msg) ->
                            if (!tag.startsWith("Orbit/") && tag !in NOISY_LOGCAT_TAGS) {
                                log(level, tag, msg, isLogcat = true)
                            }
                        }
                    }
                }
            }.onFailure { err ->
                log(OrbitLogLevel.WARN, "Logcat", "Logcat stream unavailable: ${err.message}")
            }
        }
    }

    private fun parseLogcatLine(line: String): Triple<OrbitLogLevel, String, String>? {
        val trimmed = line.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("---------")) return null
        val match = LOGCAT_TIME_REGEX.matchEntire(trimmed)
        if (match == null) {
            return Triple(OrbitLogLevel.DEBUG, "System", trimmed)
        }
        val level = when (match.groupValues[1]) {
            "E", "F" -> OrbitLogLevel.ERROR
            "W" -> OrbitLogLevel.WARN
            "I" -> OrbitLogLevel.INFO
            "D" -> OrbitLogLevel.DEBUG
            else -> OrbitLogLevel.VERBOSE
        }
        val tag = match.groupValues[2].trim().ifEmpty { "System" }
        val msg = match.groupValues[3].trim()
        return Triple(level, tag, msg)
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

    private val NOISY_LOGCAT_TAGS = setOf(
        "HardwareCodecCapability",
        "BLASTBufferQueue",
        "SurfaceView",
        "ViewRootImplExtImpl",
        "BufferQueueProducer",
        "BufferQueueConsumer",
        "OplusScrollToTopManager",
        "OplusViewDragTouchViewHelper",
        "OplusDisplayModeManager",
        "OplusBracketLog",
        "IJankManager",
        "GeckoIdleService",
        "QualityInfo",
        "Quality",
    )

    private val LOGCAT_TIME_REGEX = Regex("""^\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d{3}\s+([VDIWEF])/([^(:]+)(?:\(\s*\d+\))?:\s*(.*)$""")
}
