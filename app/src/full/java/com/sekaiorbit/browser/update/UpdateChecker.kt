package com.sekaiorbit.browser.update

import android.content.Context
import com.sekaiorbit.browser.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object UpdateChecker {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun checkForUpdates(context: Context, onResult: (String?) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            val latest = runCatching {
                val req = Request.Builder()
                    .url("https://api.github.com/repos/SekaiOrbit/orbit-browser/releases/latest")
                    .header("Accept", "application/vnd.github+json")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val obj = JSONObject(resp.body?.string().orEmpty())
                    val tag = obj.optString("tag_name").removePrefix("v")
                    if (tag.isNotBlank() && tag != BuildConfig.VERSION_NAME) tag else null
                }
            }.getOrNull()
            withContext(Dispatchers.Main) { onResult(latest) }
        }
    }
}
