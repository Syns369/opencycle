// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.log

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.openclue.R
import org.openclue.core.model.displayName

/** Static id -> string table (no reflection, so resource shrinking keeps every label). CategoriesTest checks it covers [org.openclue.core.model.defaultCategories]. */
val categoryLabels: Map<String, Int> = mapOf(
    "pain" to R.string.cat_pain,
    "mood" to R.string.cat_mood,
    "energy" to R.string.cat_energy,
    "sleep" to R.string.cat_sleep,
    "skin" to R.string.cat_skin,
    "libido" to R.string.cat_libido,
    "discharge" to R.string.cat_discharge,
)

val optionLabels: Map<Pair<String, String>, Int> = mapOf(
    ("pain" to "period_cramps") to R.string.opt_pain_period_cramps,
    ("pain" to "headache") to R.string.opt_pain_headache,
    ("pain" to "lower_back") to R.string.opt_pain_lower_back,
    ("pain" to "breast_tenderness") to R.string.opt_pain_breast_tenderness,
    ("pain" to "belly") to R.string.opt_pain_belly,
    ("mood" to "happy") to R.string.opt_mood_happy,
    ("mood" to "calm") to R.string.opt_mood_calm,
    ("mood" to "sensitive") to R.string.opt_mood_sensitive,
    ("mood" to "irritable") to R.string.opt_mood_irritable,
    ("mood" to "sad") to R.string.opt_mood_sad,
    ("mood" to "anxious") to R.string.opt_mood_anxious,
    ("energy" to "low") to R.string.opt_energy_low,
    ("energy" to "normal") to R.string.opt_energy_normal,
    ("energy" to "high") to R.string.opt_energy_high,
    ("sleep" to "bad") to R.string.opt_sleep_bad,
    ("sleep" to "ok") to R.string.opt_sleep_ok,
    ("sleep" to "good") to R.string.opt_sleep_good,
    ("skin" to "clear") to R.string.opt_skin_clear,
    ("skin" to "acne") to R.string.opt_skin_acne,
    ("skin" to "dry") to R.string.opt_skin_dry,
    ("skin" to "oily") to R.string.opt_skin_oily,
    ("libido" to "low") to R.string.opt_libido_low,
    ("libido" to "normal") to R.string.opt_libido_normal,
    ("libido" to "high") to R.string.opt_libido_high,
    ("discharge" to "dry") to R.string.opt_discharge_dry,
    ("discharge" to "sticky") to R.string.opt_discharge_sticky,
    ("discharge" to "creamy") to R.string.opt_discharge_creamy,
    ("discharge" to "egg_white") to R.string.opt_discharge_egg_white,
)

@Composable
fun categoryLabel(categoryId: String): String = categoryLabels[categoryId]?.let { stringResource(it) } ?: displayName(categoryId)

@Composable
fun optionLabel(categoryId: String, optionId: String): String =
    optionLabels[categoryId to optionId]?.let { stringResource(it) } ?: displayName(optionId)
