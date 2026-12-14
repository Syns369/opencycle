// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.model

sealed interface CategoryCheck {
    data class Ok(val label: String, val options: List<String>) : CategoryCheck
    enum class Error : CategoryCheck { BLANK_NAME, NO_OPTIONS, NAME_TAKEN }
}

/**
 * Validates a new custom category (see [Category]). The name must not be blank, equal a default
 * category id or an [existingCustom] label (case-insensitive). Options are comma-separated,
 * trimmed, de-duplicated case-insensitively.
 */
fun validateCustomCategory(name: String, optionsText: String, existingCustom: Set<String>): CategoryCheck {
    val label = name.trim()
    if (label.isEmpty()) return CategoryCheck.Error.BLANK_NAME
    if (defaultCategories.any { it.id.equals(label, ignoreCase = true) } ||
        existingCustom.any { it.equals(label, ignoreCase = true) }
    ) return CategoryCheck.Error.NAME_TAKEN
    val options = optionsText.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
    if (options.isEmpty()) return CategoryCheck.Error.NO_OPTIONS
    return CategoryCheck.Ok(label, options)
}

/** Display text for a custom category or option id (and unknown imported ids): underscores become spaces, first letter capitalised. */
fun displayName(id: String): String = id.replace('_', ' ').replaceFirstChar { it.titlecase() }
