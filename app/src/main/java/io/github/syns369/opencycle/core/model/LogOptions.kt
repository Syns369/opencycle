// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.model

/**
 * Chips of one category on the log screen. [all] in display order; [clue] are the options that came from Clue.
 * When Clue options are hidden, they are left out unless the day already has them ([selected]), so they can be unselected.
 */
fun visibleOptions(all: List<String>, clue: Set<String>, selected: List<String>, showClue: Boolean): List<String> =
    if (showClue) all else all.filter { it !in clue || it in selected }
