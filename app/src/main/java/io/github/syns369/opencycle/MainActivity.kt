// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle

import android.graphics.Color
import android.app.UiModeManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import io.github.syns369.opencycle.data.ThemeMode
import io.github.syns369.opencycle.data.isDark
import io.github.syns369.opencycle.ui.AppViewModel
import io.github.syns369.opencycle.ui.OpenCycleNav
import io.github.syns369.opencycle.ui.onboarding.SensitiveClipboard
import io.github.syns369.opencycle.ui.theme.OpenCycleTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Health data must not show in screenshots or the recents screen. Debug builds allow
        // screenshots so design feedback can be shared; release builds always block them.
        val debuggable = applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (!debuggable) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            val settings by vm.settings.collectAsState()
            val mode = settings.themeMode
            val dark = isDark(mode, isSystemInDarkTheme())
            val loaded by vm.loaded.collectAsState()
            // Forced light/dark: also tell Android (API 31+, kept by the system across launches), so the window
            // background and -night resources follow. Only once the real settings are loaded, and once per change.
            LaunchedEffect(mode, loaded) {
                if (loaded && mode != appliedMode) {
                    appliedMode = mode
                    applyNightMode(mode)
                }
            }
            LaunchedEffect(dark) {
                val bar = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bar, navigationBarStyle = bar)
            }
            OpenCycleTheme(mode) {
                OpenCycleNav(vm)
            }
        }
    }

    private fun applyNightMode(mode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val ui = getSystemService(UiModeManager::class.java) ?: return
        val want = when (mode) {
            ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
            ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
            ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
        }
        ui.setApplicationNightMode(want)
    }

    private companion object {
        /** Survives the recreation that setApplicationNightMode causes, so the mode is applied once. */
        var appliedMode: ThemeMode? = null
    }

    override fun onResume() {
        super.onResume()
        vm.refreshToday()
        SensitiveClipboard.onResume(this)
    }

    override fun onPause() {
        super.onPause()
        SensitiveClipboard.onPause()
    }
}
