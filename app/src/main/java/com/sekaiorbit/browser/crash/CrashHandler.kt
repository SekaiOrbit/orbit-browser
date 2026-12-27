package com.sekaiorbit.browser.crash

import android.content.Context
import android.os.Build
import com.sekaiorbit.browser.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashHandler {
    private const val CRASH_DIR = "crashes"

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { writeCrashReport(appContext, thread.name, throwable) }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun listReports(context: Context): List<File> {
        val dir = File(context.filesDir, CRASH_DIR)
        return dir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    fun clearReports(context: Context) {
        File(context.filesDir, CRASH_DIR).listFiles()?.forEach { it.delete() }
    }

    fun buildBugReportTemplate(): String = buildString {
        appendLine("Orbit Browser v${BuildConfig.VERSION_NAME} (${BuildConfig.FLAVOR})")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, SDK ${Build.VERSION.SDK_INT})")
        appendLine("Steps to reproduce:")
        appendLine("1. ")
        appendLine("2. ")
    }

    private fun writeCrashReport(context: Context, threadName: String, throwable: Throwable) {
        val dir = File(context.filesDir, CRASH_DIR).apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val text = buildString {
            appendLine("Time: $stamp")
            appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.FLAVOR})")
            appendLine("Thread: $threadName")
            appendLine(sw.toString())
        }
        File(dir, "crash_$stamp.txt").writeText(text)
    }
}
