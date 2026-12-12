// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.core.model

import kotlinx.serialization.Serializable

enum class Flow { NONE, SPOTTING, LIGHT, MEDIUM, HEAVY }

@Serializable
data class DayEntry(
    val date: Long, // epochDay
    val flow: Flow? = null,
    val tags: Map<String, List<String>> = emptyMap(),
    val note: String = "",
)
