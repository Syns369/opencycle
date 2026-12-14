// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.model

/**
 * A group of symptom options (ids are stable; labels come from string resources).
 *
 * Custom categories (Settings.customCategories) are stored as label -> option labels, and an entry's
 * tags use the label as category id and the option labels as option ids. A custom label therefore must
 * not equal a default category id or another custom label (the UI that adds them enforces this).
 */
data class Category(val id: String, val options: List<String>)

/** Default categories and options, in display order. ClueImport maps Clue's ids onto these. */
val defaultCategories: List<Category> = listOf(
    Category("pain", listOf("period_cramps", "headache", "lower_back", "breast_tenderness", "belly")),
    Category("mood", listOf("happy", "calm", "sensitive", "irritable", "sad", "anxious")),
    Category("energy", listOf("low", "normal", "high")),
    Category("sleep", listOf("bad", "ok", "good")),
    Category("skin", listOf("clear", "acne", "dry", "oily")),
    Category("libido", listOf("low", "normal", "high")),
    Category("discharge", listOf("dry", "sticky", "creamy", "egg_white")),
)

fun categoryStringKey(categoryId: String) = "cat_$categoryId"

fun optionStringKey(categoryId: String, optionId: String) = "opt_${categoryId}_$optionId"
