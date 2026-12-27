package com.sekaiorbit.browser.base

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import com.sekaiorbit.browser.ui.SystemBars

open class OrbitActivity : FragmentActivity() {
    var systemBars by mutableStateOf(SystemBars(hideStatusBar = false, hideSystemNavigation = false))
        private set

    private var openDialogs by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        refreshSystemBars()
    }

    override fun onResume() {
        super.onResume()
        refreshSystemBars()
    }

    fun refreshSystemBars() {
        val next = SystemBars.read(this)
        systemBars = next
        next.applyTo(window)
    }

    fun trackDialogShown() {
        openDialogs++
    }

    fun trackDialogDismissed() {
        openDialogs = (openDialogs - 1).coerceAtLeast(0)
        if (openDialogs == 0) {
            systemBars.applyTo(window)
        }
    }
}
