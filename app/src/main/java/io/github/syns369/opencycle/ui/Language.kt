// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import io.github.syns369.opencycle.core.model.AppLanguage
import io.github.syns369.opencycle.core.model.languageFromTags

/**
 * Per-app language (Android 13+), kept by the system, so it applies before the encrypted settings are open
 * (setup wizard included). Setting it recreates the activity. Older phones follow the phone's language.
 */
object Languages {
    val supported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun current(context: Context): AppLanguage {
        if (!supported) return AppLanguage.SYSTEM
        val lm = context.getSystemService(LocaleManager::class.java) ?: return AppLanguage.SYSTEM
        return languageFromTags(lm.applicationLocales.toLanguageTags())
    }

    fun set(context: Context, language: AppLanguage) {
        if (!supported) return
        val lm = context.getSystemService(LocaleManager::class.java) ?: return
        lm.applicationLocales = LocaleList.forLanguageTags(language.tag)
    }
}
