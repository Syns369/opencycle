// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.core.model

/**
 * A group of symptom options (ids are stable; labels come from string resources).
 *
 * Custom categories (Settings.customCategories) are stored as label -> option labels, and an entry's
 * tags use the label as category id and the option labels as option ids. A custom label therefore must
 * not equal a default category id or another custom label (the UI that adds them enforces this).
 */
data class Category(val id: String, val options: List<String>)

/** Option ids reuse Clue's ids so imports map 1:1. */
val defaultCategories: List<Category> = listOf(
    Category(
        "pain",
        listOf(
            "period_cramps", "headache", "migraine", "breast_tenderness", "lower_back",
            "leg", "joint", "ovulation", "pain_free",
        ),
    ),
    Category(
        "mood",
        listOf(
            "happy", "fine", "sensitive", "sad", "mood_swings",
            "irritable", "angry", "anxious", "insecure", "indifferent",
        ),
    ),
    Category("energy", listOf("exhausted", "tired", "ok", "energetic")),
    Category("sleep", listOf("lt6h", "6to7h", "7to8h", "8to9h", "gt9h")),
    Category("skin", listOf("acne", "oily", "dry", "itchy", "ok", "good")),
    Category("libido", listOf("low", "normal", "high_sex_drive")),
    Category("discharge", listOf("none", "sticky", "creamy", "egg_white")),
)

fun categoryStringKey(categoryId: String) = "cat_$categoryId"

fun optionStringKey(categoryId: String, optionId: String) = "opt_${categoryId}_$optionId"
