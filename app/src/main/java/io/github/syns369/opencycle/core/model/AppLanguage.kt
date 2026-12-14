// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.model

/** App languages. [tag] is the per-app locale handed to Android ("" = follow the phone). */
enum class AppLanguage(val tag: String) { SYSTEM(""), EN("en"), FR("fr") }

/** Android's per-app locale list (comma-separated BCP 47 tags) -> the app language it means; unsupported -> SYSTEM. */
fun languageFromTags(tags: String): AppLanguage {
    val first = tags.split(',').firstOrNull()?.trim()?.substringBefore('-')?.lowercase().orEmpty()
    return AppLanguage.entries.firstOrNull { it != AppLanguage.SYSTEM && it.tag == first } ?: AppLanguage.SYSTEM
}
