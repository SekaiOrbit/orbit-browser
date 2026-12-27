package com.sekaiorbit.browser.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.bookmarks.Bookmark
import com.sekaiorbit.browser.history.HistoryItem
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors
import com.sekaiorbit.browser.util.formatUrlForDisplay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private val suggestClient = OkHttpClient.Builder()
    .connectTimeout(5, TimeUnit.SECONDS)
    .readTimeout(5, TimeUnit.SECONDS)
    .build()

private suspend fun fetchSearchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
    if (query.isBlank() || query.startsWith("http")) return@withContext emptyList()
    val encoded = URLEncoder.encode(query, "UTF-8")
    val url = "https://duckduckgo.com/ac/?q=$encoded&type=list"
    runCatching {
        suggestClient.newCall(Request.Builder().url(url).build()).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            val arr = JSONArray(body)
            val list = arr.optJSONArray(1) ?: return@use emptyList()
            (0 until list.length()).mapNotNull { i -> list.optString(i).takeIf { it.isNotBlank() } }.take(6)
        }
    }.getOrDefault(emptyList())
}

@Composable
fun SearchOverlay(
    initialQuery: String,
    isIncognito: Boolean,
    bookmarks: List<Bookmark>,
    history: List<HistoryItem>,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalOrbitColors.current
    var query by remember { mutableStateOf(initialQuery) }
    var webSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(query, isIncognito) {
        if (query.isBlank() || isIncognito) {
            webSuggestions = emptyList()
            return@LaunchedEffect
        }
        delay(180L)
        webSuggestions = fetchSearchSuggestions(query.trim())
    }

    val matchingBookmarks = remember(query, bookmarks) {
        if (query.isBlank()) bookmarks.take(4)
        else bookmarks.filter {
            it.title.contains(query, ignoreCase = true) || it.url.contains(query, ignoreCase = true)
        }.take(4)
    }
    val matchingHistory = remember(query, history) {
        if (query.isBlank()) history.distinctBy { it.url }.take(5)
        else history.filter {
            it.title.contains(query, ignoreCase = true) || it.url.contains(query, ignoreCase = true)
        }.distinctBy { it.url }.take(5)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.addressBarColor,
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 6.dp)
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.iconTint)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.onSurface, fontSize = 15.sp),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        if (query.isNotBlank()) onSubmit(query)
                    }),
                    modifier = Modifier.weight(1f).focusRequester(focusRequester)
                )
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = colors.secondaryText)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(webSuggestions) { suggestion ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSubmit(suggestion) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = colors.secondaryText, modifier = Modifier.size(18.dp))
                    Text(suggestion, color = colors.onSurface, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { query = suggestion }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.NorthWest, contentDescription = "Fill", tint = colors.secondaryText, modifier = Modifier.size(16.dp))
                    }
                }
            }
            items(matchingBookmarks, key = { "bm_${it.id}" }) { bm ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSubmit(bm.url) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Bookmark, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(bm.title, color = colors.onSurface, fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(formatUrlForDisplay(bm.url), color = colors.secondaryText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            items(matchingHistory, key = { "hist_${it.id}" }) { h ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSubmit(h.url) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = colors.secondaryText, modifier = Modifier.size(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(h.title, color = colors.onSurface, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(formatUrlForDisplay(h.url), color = colors.secondaryText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
