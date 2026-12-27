package com.sekaiorbit.browser.tabs

import com.sekaiorbit.browser.engine.TabAudioState

data class TabPreview(
    val id: String,
    val title: String,
    val url: String,
    val isIncognito: Boolean,
    val profileId: String,
    val audioState: TabAudioState,
    val groupId: String?,
    val isPinned: Boolean
)
