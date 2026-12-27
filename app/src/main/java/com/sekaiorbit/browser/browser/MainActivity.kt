package com.sekaiorbit.browser.browser

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.base.OrbitActivity
import com.sekaiorbit.browser.engine.EngineSessionState
import com.sekaiorbit.browser.engine.GeckoEngineAdapter
import com.sekaiorbit.browser.engine.TabAudioState
import com.sekaiorbit.browser.profiles.ActiveProfile
import com.sekaiorbit.browser.tabs.BrowserTab
import com.sekaiorbit.browser.tabs.ClosedTabRecord
import com.sekaiorbit.browser.tabs.OrbitTabStrip
import com.sekaiorbit.browser.tabs.TabManager
import com.sekaiorbit.browser.tabs.TabMenuScreen
import com.sekaiorbit.browser.tabs.TabSessionManager
import com.sekaiorbit.browser.tabs.TabSortMode
import com.sekaiorbit.browser.tabs.TabStripPrefs
import com.sekaiorbit.browser.tabs.TabThumbnailCache
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors
import com.sekaiorbit.browser.ui.theme.OrbitComposeTheme
import com.sekaiorbit.browser.util.formatUrlForDisplay

class MainActivity : OrbitActivity() {
    private val tabManager = TabManager()
    private lateinit var sessionManager: TabSessionManager
    private lateinit var thumbnailCache: TabThumbnailCache
    private var uiRevision by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionManager = TabSessionManager(this)
        thumbnailCache = TabThumbnailCache(this)
        tabManager.activeProfileId = ActiveProfile.get(this)

        val restored = sessionManager.restoreSession(tabManager)
        if (restored == 0) {
            createAndSelectTab(url = null, isIncognito = false)
        }
        handleIncomingIntent(intent)?.let { url ->
            createAndSelectTab(url = url, isIncognito = false)
        }

        setContent {
            OrbitComposeTheme {
                OrbitBrowserRoot(
                    revision = uiRevision,
                    tabManager = tabManager,
                    sessionManager = sessionManager,
                    thumbnailCache = thumbnailCache,
                    onCreateTab = { url, incognito -> createAndSelectTab(url, incognito) },
                    onSelectTab = { tabId ->
                        val idx = tabManager.indexOf(tabId)
                        if (idx >= 0) {
                            tabManager.switchTo(idx)
                            tabManager.activeTab?.let { tab ->
                                tab.pendingUrl?.let { pending ->
                                    tab.pendingUrl = null
                                    tab.engine.loadUrl(pending)
                                }
                            }
                            bumpRevision()
                        }
                    },
                    onCloseTab = { tabId -> closeTabById(tabId) },
                    onMutated = { bumpRevision() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)?.let { url ->
            createAndSelectTab(url = url, isIncognito = false)
        }
    }

    override fun onStop() {
        super.onStop()
        sessionManager.saveSession(tabManager)
    }

    override fun onDestroy() {
        if (isFinishing) {
            tabManager.tabs.forEach { it.engine.release() }
        }
        super.onDestroy()
    }

    private fun bumpRevision() {
        uiRevision++
    }

    private fun createAndSelectTab(url: String?, isIncognito: Boolean): BrowserTab {
        val profileId = ActiveProfile.get(this)
        val engine = GeckoEngineAdapter(isIncognito = isIncognito, profileId = profileId).also {
            it.initialize(this)
            if (!url.isNullOrBlank()) it.loadUrl(url)
        }
        val tab = BrowserTab(
            title = "New Tab",
            url = url.orEmpty(),
            isIncognito = isIncognito,
            profileId = profileId,
            engine = engine
        )
        tabManager.add(tab)
        bumpRevision()
        return tab
    }

    private fun closeTabById(tabId: String) {
        val idx = tabManager.indexOf(tabId)
        if (idx < 0) return
        val tab = tabManager.tabs[idx]
        val group = tab.groupId?.let { gid -> tabManager.groups.firstOrNull { it.id == gid } }
        sessionManager.recordClosedTab(tab, group)
        thumbnailCache.remove(tab.id)
        tabManager.closeTab(idx)
        if (tabManager.count == 0) {
            createAndSelectTab(url = null, isIncognito = false)
        } else {
            bumpRevision()
        }
    }

    private fun handleIncomingIntent(intent: Intent?): String? {
        val raw = intent?.dataString ?: return null
        val scheme = Uri.parse(raw).scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        return raw
    }
}

@Composable
private fun OrbitBrowserRoot(
    revision: Int,
    tabManager: TabManager,
    sessionManager: TabSessionManager,
    thumbnailCache: TabThumbnailCache,
    onCreateTab: (String?, Boolean) -> BrowserTab,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onMutated: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val showTabStrip = remember(revision) { TabStripPrefs.isEnabled(context, prefs) }
    var showTabMenu by remember { mutableStateOf(false) }

    val activeTab = remember(revision) { tabManager.activeTab }
    val sessionState by activeTab?.engine?.state?.collectAsState() ?: remember { mutableStateOf(EngineSessionState()) }
    if (activeTab != null) {
        if (sessionState.title.isNotBlank()) activeTab.title = sessionState.title
        if (sessionState.url.isNotBlank()) activeTab.url = sessionState.url
    }

    val colors = LocalOrbitColors.current
    var input by remember(activeTab?.id, sessionState.url) {
        mutableStateOf(formatUrlForDisplay(sessionState.url))
    }

    BackHandler(enabled = showTabMenu || sessionState.canGoBack) {
        if (showTabMenu) {
            showTabMenu = false
        } else if (sessionState.canGoBack) {
            activeTab?.engine?.goBack()
        }
    }

    if (showTabMenu) {
        val closedTabs = remember(revision) { sessionManager.listClosedTabs() }
        TabMenuScreen(
            tabs = remember(revision) { tabManager.previews() },
            groups = remember(revision) { tabManager.groups.toList() },
            activeTabId = activeTab?.id,
            closedTabs = closedTabs,
            thumbnailProvider = { id -> thumbnailCache.get(id) },
            onSelectTab = { id ->
                onSelectTab(id)
                showTabMenu = false
            },
            onCloseTab = onCloseTab,
            onNewTab = { incognito ->
                onCreateTab(null, incognito)
                showTabMenu = false
            },
            onTogglePin = { id ->
                tabManager.togglePinTab(id)
                onMutated()
            },
            onToggleMute = { id ->
                tabManager.find(id)?.let { t ->
                    t.engine.setMuted(t.engine.audioState != TabAudioState.MUTED)
                    onMutated()
                }
            },
            onCreateGroup = { id, name ->
                tabManager.createGroup(listOf(id), name = name)
                onMutated()
            },
            onToggleGroupCollapsed = { gid ->
                tabManager.toggleGroupCollapsed(gid)
                onMutated()
            },
            onCloseGroup = { gid ->
                tabManager.closeGroup(gid)
                if (tabManager.count == 0) onCreateTab(null, false)
                onMutated()
            },
            onSortTabs = { mode ->
                tabManager.sortTabs(mode)
                onMutated()
            },
            onCloseAllInMode = { incognito ->
                val indices = tabManager.tabs.indices
                    .filter { tabManager.tabs[it].isIncognito == incognito }
                    .sortedDescending()
                indices.forEach { tabManager.closeTab(it) }
                if (tabManager.count == 0) onCreateTab(null, false)
                onMutated()
            },
            onRestoreClosedTab = { record: ClosedTabRecord ->
                sessionManager.deleteClosedTab(record.id)
                onCreateTab(record.url, false)
                showTabMenu = false
            },
            onClearClosedTabs = {
                sessionManager.clearClosedTabs()
                onMutated()
            },
            onDismiss = { showTabMenu = false }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding()
            .imePadding()
    ) {
        if (showTabStrip) {
            OrbitTabStrip(
                tabs = remember(revision) { tabManager.previews() },
                groups = remember(revision) { tabManager.groups.toList() },
                activeTabId = activeTab?.id,
                onSelectTab = onSelectTab,
                onCloseTab = onCloseTab,
                onNewTab = { onCreateTab(null, activeTab?.isIncognito ?: false) }
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (activeTab != null) {
                AndroidView(
                    factory = { ctx -> activeTab.engine.attachView(ctx) },
                    update = { activeTab.engine.attachView(context) },
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (sessionState.url.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().background(colors.background),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (activeTab?.isIncognito == true) "Private Tab" else "Orbit Browser",
                        color = colors.onSurface,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            if (sessionState.isLoading) {
                LinearProgressIndicator(
                    progress = { (sessionState.progress.coerceIn(0, 100)) / 100f },
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                    color = colors.primary
                )
            }
        }

        Surface(
            color = colors.surface,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = { activeTab?.engine?.goBack() },
                    enabled = sessionState.canGoBack,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.iconTint
                    )
                }
                IconButton(
                    onClick = { activeTab?.engine?.goForward() },
                    enabled = sessionState.canGoForward,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Forward",
                        tint = colors.iconTint
                    )
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    color = colors.addressBarColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (sessionState.isSecure) Icons.Rounded.Lock else Icons.Rounded.Public,
                            contentDescription = null,
                            tint = if (sessionState.isSecure) colors.primary else colors.secondaryText,
                            modifier = Modifier.size(15.dp)
                        )
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it },
                            singleLine = true,
                            textStyle = TextStyle(color = colors.onSurface, fontSize = 14.sp),
                            cursorBrush = SolidColor(colors.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    val target = normalizeNavigationInput(input)
                                    if (target.isNotEmpty()) activeTab?.engine?.loadUrl(target)
                                }
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        if (sessionState.isLoading) activeTab?.engine?.stop() else activeTab?.engine?.reload()
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = if (sessionState.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                        contentDescription = if (sessionState.isLoading) "Stop" else "Reload",
                        tint = colors.iconTint
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceVariant,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .clickable { showTabMenu = true }
                ) {
                    Text(
                        text = tabManager.previews().size.toString(),
                        color = colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

internal fun normalizeNavigationInput(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    val lower = trimmed.lowercase()
    if (lower.startsWith("javascript:") || lower.startsWith("file:") || lower.startsWith("intent:")) {
        return ""
    }
    if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
        return trimmed
    }
    if (!trimmed.contains(' ') && trimmed.contains('.')) {
        return "https://$trimmed"
    }
    return "https://duckduckgo.com/?q=${Uri.encode(trimmed)}"
}
