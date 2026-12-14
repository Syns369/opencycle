// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.onboarding

/** Fraction of the page height left empty at top and at bottom. */
internal const val PAGE_MARGIN = 0.1f

/**
 * Baseline y positions (points) of [lines] evenly spaced lines, the first being the title.
 * All fall inside the page, whatever its size.
 */
fun phraseLayout(pageW: Int, pageH: Int, lines: Int): List<Float> {
    if (lines <= 0) return emptyList()
    val top = pageH * PAGE_MARGIN
    val step = pageH * (1f - 2 * PAGE_MARGIN) / lines
    return List(lines) { top + (it + 1) * step }
}
