package com.sekaiorbit.browser.profiles

import android.content.Context
import com.sekaiorbit.browser.bookmarks.BookmarkManager
import com.sekaiorbit.browser.downloads.ClintDownloadManager
import com.sekaiorbit.browser.downloads.torrent.feeds.TorrentFeeds
import com.sekaiorbit.browser.extensions.ProfileExtensions
import com.sekaiorbit.browser.history.SearchHistoryManager
import com.sekaiorbit.browser.settings.sitepermissions.SitePermissionManager
import com.sekaiorbit.browser.shortcuts.ShortcutStore
import com.sekaiorbit.browser.tabs.TabSessionManager

object ProfileWiper {

    fun eraseData(context: Context, profileId: String, keepDownloads: Boolean, synchronous: Boolean = false) {
        if (profileId == WebProfiles.DEFAULT_ID) return
        val app = context.applicationContext
        WebProfiles.clearData(profileId)
        if (synchronous) TabSessionManager.removeProfile(app, profileId)
        val work = {
            if (!synchronous) TabSessionManager.removeProfile(app, profileId)
            ShortcutStore.clearProfile(app, profileId)
            BookmarkManager.removeProfile(app, profileId)
            SearchHistoryManager.removeProfile(app, profileId)
            SitePermissionManager.removeProfile(app, profileId)
            ProfileExtensions.forget(app, profileId)
            TorrentFeeds.removeProfile(app, profileId)
            if (keepDownloads) ClintDownloadManager.reassignProfile(app, profileId)
            else ClintDownloadManager.removeProfileDownloads(app, profileId)
        }
        if (synchronous) work() else Thread { work() }.start()
    }

    fun purgeTemporary(context: Context, synchronous: Boolean) {
        ProfileRepository.all(context).filter { it.temporary }.forEach {
            eraseData(context, it.id, keepDownloads = false, synchronous = synchronous)
        }
    }
}
