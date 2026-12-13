// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import org.openclue.ui.AppViewModel
import org.openclue.ui.OpenClueNav
import org.openclue.ui.onboarding.SensitiveClipboard
import org.openclue.ui.theme.OpenClueTheme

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
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            OpenClueTheme {
                OpenClueNav(vm)
            }
        }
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
