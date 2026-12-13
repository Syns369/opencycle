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
    ("pain" to "migraine") to R.string.opt_pain_migraine,
    ("pain" to "breast_tenderness") to R.string.opt_pain_breast_tenderness,
    ("pain" to "lower_back") to R.string.opt_pain_lower_back,
    ("pain" to "leg") to R.string.opt_pain_leg,
    ("pain" to "joint") to R.string.opt_pain_joint,
    ("pain" to "ovulation") to R.string.opt_pain_ovulation,
    ("pain" to "pain_free") to R.string.opt_pain_pain_free,
    ("mood" to "happy") to R.string.opt_mood_happy,
    ("mood" to "fine") to R.string.opt_mood_fine,
    ("mood" to "sensitive") to R.string.opt_mood_sensitive,
    ("mood" to "sad") to R.string.opt_mood_sad,
    ("mood" to "mood_swings") to R.string.opt_mood_mood_swings,
    ("mood" to "irritable") to R.string.opt_mood_irritable,
    ("mood" to "angry") to R.string.opt_mood_angry,
    ("mood" to "anxious") to R.string.opt_mood_anxious,
    ("mood" to "insecure") to R.string.opt_mood_insecure,
    ("mood" to "indifferent") to R.string.opt_mood_indifferent,
    ("energy" to "exhausted") to R.string.opt_energy_exhausted,
    ("energy" to "tired") to R.string.opt_energy_tired,
    ("energy" to "ok") to R.string.opt_energy_ok,
    ("energy" to "energetic") to R.string.opt_energy_energetic,
    ("sleep" to "lt6h") to R.string.opt_sleep_lt6h,
    ("sleep" to "6to7h") to R.string.opt_sleep_6to7h,
    ("sleep" to "7to8h") to R.string.opt_sleep_7to8h,
    ("sleep" to "8to9h") to R.string.opt_sleep_8to9h,
    ("sleep" to "gt9h") to R.string.opt_sleep_gt9h,
    ("skin" to "acne") to R.string.opt_skin_acne,
    ("skin" to "oily") to R.string.opt_skin_oily,
    ("skin" to "dry") to R.string.opt_skin_dry,
    ("skin" to "itchy") to R.string.opt_skin_itchy,
    ("skin" to "ok") to R.string.opt_skin_ok,
    ("skin" to "good") to R.string.opt_skin_good,
    ("libido" to "low") to R.string.opt_libido_low,
    ("libido" to "normal") to R.string.opt_libido_normal,
    ("libido" to "high_sex_drive") to R.string.opt_libido_high_sex_drive,
    ("discharge" to "none") to R.string.opt_discharge_none,
    ("discharge" to "sticky") to R.string.opt_discharge_sticky,
    ("discharge" to "creamy") to R.string.opt_discharge_creamy,
    ("discharge" to "egg_white") to R.string.opt_discharge_egg_white,
)

@Composable
fun categoryLabel(categoryId: String): String = categoryLabels[categoryId]?.let { stringResource(it) } ?: displayName(categoryId)

@Composable
fun optionLabel(categoryId: String, optionId: String): String =
    optionLabels[categoryId to optionId]?.let { stringResource(it) } ?: displayName(optionId)
