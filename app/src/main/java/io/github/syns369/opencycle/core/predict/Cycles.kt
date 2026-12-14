// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.predict

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow

enum class CycleStatus { OK, EXCLUDED, FLAGGED, CONFIRMED }

data class Cycle(val start: LocalDate, val length: Int?, val status: CycleStatus)

/** Median; the mean of the two middle values for an even count. */
internal fun median(values: List<Double>): Double {
    val s = values.sorted()
    val n = s.size
    return if (n % 2 == 1) s[n / 2] else (s[n / 2 - 1] + s[n / 2]) / 2.0
}

fun cycleStarts(entries: Collection<DayEntry>): List<LocalDate> {
    val days = entries.filter { (it.flow ?: Flow.NONE) >= Flow.LIGHT }
        .map { LocalDate.ofEpochDay(it.date) }.distinct().sorted()
    val starts = mutableListOf<LocalDate>()
    var lastFlowDay: LocalDate? = null
    for (day in days) {
        val prev = lastFlowDay
        if (prev == null || ChronoUnit.DAYS.between(prev, day) > 10) starts += day
        lastFlowDay = day
    }
    return starts
}

fun cycles(starts: List<LocalDate>, confirmed: Set<LocalDate>): List<Cycle> {
    val sorted = starts.distinct().sorted()
    if (sorted.isEmpty()) return emptyList()
    val lengths = sorted.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b).toInt() }
    val usable = lengths.indices.filter { lengths[it] in 15..90 }
    val flagged = mutableSetOf<Int>()
    if (usable.isNotEmpty()) {
        val med = median(usable.map { lengths[it].toDouble() })
        val clds = usable.zipWithNext { a, b -> lengths[b] - lengths[a] }
        val medCld = if (clds.size >= 2) median(clds.map { kotlin.math.abs(it).toDouble() }) else null
        usable.forEachIndexed { k, i ->
            val len = lengths[i]
            val byRange = len >= 1.6 * med && len <= 3.6 * med
            val byCld = medCld != null && k > 0 && (len - lengths[usable[k - 1]]) > medCld + 10
            if (byRange || byCld) flagged += i
        }
    }
    val out = lengths.indices.map { i ->
        val status = when {
            lengths[i] !in 15..90 -> CycleStatus.EXCLUDED
            i in flagged -> if (sorted[i] in confirmed) CycleStatus.CONFIRMED else CycleStatus.FLAGGED
            else -> CycleStatus.OK
        }
        Cycle(sorted[i], lengths[i], status)
    }
    return out + Cycle(sorted.last(), null, CycleStatus.OK)
}
