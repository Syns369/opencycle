// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.onboarding

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import android.os.SystemClock

/**
 * Copies the phrase marked sensitive and clears the clipboard later. Since Android 10 a background
 * app cannot read the clip, so only a timestamp is kept (never the text) and the clipboard is
 * cleared blindly: when the app is next resumed, or 60 s after the copy while it is in the
 * foreground. This may clear something the user copied elsewhere in between.
 */
object SensitiveClipboard {
    private const val KEY = "android.content.extra.IS_SENSITIVE"
    private const val CLEAR_AFTER_MS = 60_000L
    private val handler = Handler(Looper.getMainLooper())
    private var copiedAt = 0L
    private var resumed = false
    private var appContext: Context? = null

    fun copy(context: Context, label: String, text: String) {
        val app = context.applicationContext
        appContext = app
        val clip = ClipData.newPlainText(label, text)
        val key = if (Build.VERSION.SDK_INT >= 33) ClipDescription.EXTRA_IS_SENSITIVE else KEY
        clip.description.extras = PersistableBundle().apply { putBoolean(key, true) }
        manager(app).setPrimaryClip(clip)
        copiedAt = SystemClock.elapsedRealtime()
        handler.removeCallbacks(timer)
        if (resumed) handler.postDelayed(timer, CLEAR_AFTER_MS)
    }

    fun onResume(context: Context) {
        resumed = true
        appContext = context.applicationContext
        if (copiedAt != 0L) clearNow()
    }

    fun onPause() {
        resumed = false
        handler.removeCallbacks(timer)
    }

    private val timer = Runnable { if (resumed && copiedAt != 0L) clearNow() }

    private fun clearNow() {
        val app = appContext ?: return
        copiedAt = 0L
        handler.removeCallbacks(timer)
        val cm = manager(app)
        if (Build.VERSION.SDK_INT >= 28) cm.clearPrimaryClip() else cm.setPrimaryClip(ClipData.newPlainText("", ""))
    }

    private fun manager(c: Context) = c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
}
