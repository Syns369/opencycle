// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.report

import kotlin.math.ceil
import kotlin.math.floor

private val NICE = generateSequence(1) { it * 10 }.take(7).flatMap { sequenceOf(it, 2 * it, 5 * it) }.toList()

/** Axis ticks from 0 up to at least [max], in round steps (1, 2, 5 × 10ⁿ), at most 4 intervals. */
fun axisTicks(max: Int): List<Int> {
    if (max <= 0) return listOf(0, 1)
    val step = NICE.first { ceil(max.toDouble() / it) <= 4 }
    val top = ceil(max.toDouble() / step).toInt() * step
    return (0..top step step).toList()
}

/** Ticks around [min]..[max] for day counts (cycle lengths): steps of 5 or more, at most 5 intervals. */
fun rangeTicks(min: Int, max: Int): List<Int> {
    val step = NICE.filter { it >= 5 }.first { s ->
        val lo = floor(min.toDouble() / s).toInt() * s
        val hi = maxOf(ceil(max.toDouble() / s).toInt() * s, lo + s)
        (hi - lo) / s <= 5
    }
    val lo = floor(min.toDouble() / step).toInt() * step
    val hi = maxOf(ceil(max.toDouble() / step).toInt() * step, lo + step)
    return (lo..hi step step).toList()
}

/** Splits legend items of [widths] into rows no wider than [maxWidth], [gap] between items; a too-wide item gets its own row. */
fun legendRows(widths: List<Float>, maxWidth: Float, gap: Float): List<List<Int>> {
    val rows = mutableListOf<MutableList<Int>>()
    var used = 0f
    widths.forEachIndexed { i, w ->
        if (rows.isEmpty() || (rows.last().isNotEmpty() && used + gap + w > maxWidth)) { rows += mutableListOf<Int>(); used = 0f }
        used += if (rows.last().isEmpty()) w else gap + w
        rows.last() += i
    }
    return rows
}
