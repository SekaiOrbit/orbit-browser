package com.sekaiorbit.browser.blocker

import android.content.Context
import android.content.SharedPreferences
import com.sekaiorbit.browser.blocker.additional.AdditionalWebsitesDatabase
import com.sekaiorbit.browser.blocker.additional.AdditionalWebsitesState
import com.sekaiorbit.browser.blocker.engine.CompiledWebsiteBlockerManifest
import com.sekaiorbit.browser.blocker.engine.WebsiteBlockerCompileProgress
import com.sekaiorbit.browser.blocker.engine.WebsiteBlockerCompileResult
import com.sekaiorbit.browser.blocker.engine.WebsiteBlockerCompiler
import com.sekaiorbit.browser.blocker.engine.WebsiteBlockerEngine
import com.sekaiorbit.browser.blocker.engine.WebsiteBlockerNative
import com.sekaiorbit.browser.blocker.engine.WebsiteBlockerPaths
import com.sekaiorbit.browser.util.BoolPref
import com.sekaiorbit.browser.util.get
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

class WebsiteBlocker(context: Context) {
    private val appContext = context.applicationContext
    private val categoryDb = WebsiteBlockerCategoryDatabase(appContext)
    private val additionalDb = AdditionalWebsitesDatabase(appContext)

    init {
        WebsiteBlockerPaths.categoryFile(appContext, "ads").delete()
    }

    fun upgradeStorage() {
        categoryDb.readableDatabase
    }

    fun categories(overrides: Map<String, Boolean> = emptyMap()): List<WebsiteBlockerCategory> =
        categoryDb.getAll().map { row -> overrides[row.id]?.let { row.copy(isEnabled = it) } ?: row }

    fun additionalWebsitesCount(): Int = additionalDb.getAll().size

    fun additionalHosts(): List<String> =
        if (AdditionalWebsitesState.isEnabled(appContext)) additionalDb.getAll().map { it.host } else emptyList()

    fun compiledManifest(): CompiledWebsiteBlockerManifest? =
        CompiledWebsiteBlockerManifest.read(WebsiteBlockerPaths.manifestFile(appContext))

    suspend fun download(
        category: WebsiteBlockerCategory,
        force: Boolean,
        onProgress: (bytesRead: Long, contentLength: Long) -> Unit
    ): WebsiteBlockerDownloader.Result {
        val file = WebsiteBlockerPaths.categoryFile(appContext, category.id)
        val result = WebsiteBlockerDownloader.download(
            url = category.downloadUrl,
            destination = file,
            etag = if (force) null else category.etag,
            lastModified = if (force) null else category.lastModified,
            onProgress = onProgress
        )
        if (result is WebsiteBlockerDownloader.Result.Success) {
            categoryDb.updateDownloadState(
                id = category.id,
                isDownloaded = true,
                downloadedAt = System.currentTimeMillis(),
                domainCount = countDomains(file),
                fileSizeBytes = file.length(),
                etag = result.etag,
                lastModified = result.lastModified
            )
        }
        return result
    }

    fun remove(ids: Collection<String>) {
        for (id in ids) {
            categoryDb.clearDownloadState(id)
            WebsiteBlockerPaths.categoryFile(appContext, id).delete()
        }
    }

    suspend fun compile(
        overrides: Map<String, Boolean>,
        onProgress: suspend (WebsiteBlockerCompileProgress) -> Unit
    ): WebsiteBlockerCompileResult {
        val result = WebsiteBlockerCompiler.compile(appContext, categories(overrides), additionalHosts(), onProgress)
        if (result.success) {
            overrides.forEach { (id, enabled) -> categoryDb.updateEnabled(id, enabled) }
            activate(appContext)
        }
        return result
    }

    private suspend fun countDomains(file: File): Long = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext 0L
        val builderPtr = WebsiteBlockerNative.nativeCreateBuilder()
        if (builderPtr == 0L) return@withContext 0L
        try {
            JSONObject(WebsiteBlockerNative.nativeAddText(builderPtr, file.readText())).optLong("added", 0L)
        } finally {
            WebsiteBlockerNative.nativeDestroyBuilder(builderPtr)
        }
    }

    companion object {
        val ENABLED = BoolPref("website_blocker_enabled", false)
        val LISTS_CHANGED_NOTICE = BoolPref("website_blocker_lists_changed_notice", false)

        fun activate(context: Context) {
            WebsiteBlockerEngine.activate(context)
        }

        fun shouldBlock(prefs: SharedPreferences, host: String?): Boolean =
            !host.isNullOrBlank() && prefs[ENABLED] && WebsiteBlockerEngine.isBlocked(host)
    }
}
