package com.sekaiorbit.browser.browser.delegates

import com.sekaiorbit.browser.browser.MainActivity
import com.sekaiorbit.browser.privacy.PrivacyPrefs
import com.sekaiorbit.browser.profiles.ProfileWiper
import com.sekaiorbit.browser.tabs.TabSessionManager
import com.sekaiorbit.browser.util.ClintExit

internal fun MainActivity.exitClint() {
    recordBrowsingMode()
    if (PrivacyPrefs.closesTabsOnExit(prefs)) {
        discardSavedTabs()
    } else {
        saveTabs()
        TabSessionManager.awaitPendingWrites()
    }
    ProfileWiper.purgeTemporary(this, synchronous = true)
    ClintExit.run(this)
}
