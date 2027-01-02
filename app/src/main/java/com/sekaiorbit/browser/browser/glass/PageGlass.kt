package com.sekaiorbit.browser.browser.glass

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.sekaiorbit.browser.browser.MainActivity
import com.sekaiorbit.browser.browser.MainUiState
import com.sekaiorbit.browser.ui.glass.GlassBackdrops
import com.sekaiorbit.browser.ui.glass.GlassBarShape
import com.sekaiorbit.browser.ui.glass.GlassStyle
import com.sekaiorbit.browser.ui.glass.GlassSurface
import com.sekaiorbit.browser.ui.glass.LocalGlassStyle
import com.sekaiorbit.browser.ui.glass.glassPanel
import com.sekaiorbit.browser.ui.glass.glassStyleFor
import com.sekaiorbit.browser.ui.glass.rememberScreenGlass
import com.sekaiorbit.browser.ui.theme.LocalClintColors

@Composable
internal fun rememberPageGlass(page: PageCopy, bars: Boolean, floating: Boolean, screen: GlassSurface? = null): GlassBackdrops? {
    val streaming = bars && glassStyleFor(GlassSurface.ADDRESS_BAR) != null ||
        floating && glassStyleFor(GlassSurface.FLOATING_BARS) != null ||
        screen != null && glassStyleFor(screen) != null
    return rememberScreenGlass(LocalGlassStyle.current, remember(page) { listOf(page) }, streaming)
}

@Composable
internal fun rememberActivePageGlass(
    activity: MainActivity,
    state: MainUiState,
    covered: Boolean,
    screen: GlassSurface?
): GlassBackdrops? {
    val activePage = remember(state.activeTabId, state.tabsRevision) { activity.tabManager.find(state.activeTabId)?.webView }
    val live = LocalGlassStyle.current?.live == true
    val page = activePage.takeIf { live && !state.isHomePage }
    SideEffect { activity.glassPage.page = page }
    val shown = page != null && !covered && !state.isFullscreen
    val floating = state.find.open ||
        state.translateBarRequest != null ||
        state.video.floatingButton && state.video.candidate != null ||
        state.megaOffers[state.activeTabId] != null ||
        activity.snackbarHostState.currentSnackbarData != null
    return rememberPageGlass(
        activity.glassPage,
        bars = shown && !state.isShortcutFrameless,
        floating = shown && floating,
        screen = screen
    )
}

@Composable
internal fun Modifier.barSurface(glass: GlassStyle? = glassStyleFor(GlassSurface.ADDRESS_BAR)): Modifier {
    val colors = LocalClintColors.current
    return if (glass == null) background(colors.surface) else glassPanel(glass, GlassBarShape, colors.surface, backing = colors.background)
}
