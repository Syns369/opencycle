// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.stats

import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.predict.cycleStarts
import io.github.syns369.opencycle.core.predict.median

/** FIGO: a spread of at most 7 days between the shortest and longest cycle counts as regular. */
const val REGULAR_GAP_DAYS = 7

/** Years need this many complete cycles to anchor the trend. */
internal const val TREND_MIN_CYCLES = 3

/** A symptom is "recurring" from this many cycles on. */
internal const val RECURRING_MIN_CYCLES = 3
internal const val RECURRING_TOP = 3

/** One calendar year of complete cycles (grouped by the year of the cycle start). */
data class YearStats(
    val year: Int,
    val medianCycle: Int,
    val shortest: Int,
    val longest: Int,
    val medianPeriod: Int?,
    /** longest − shortest; null below 2 cycles that year. */
    val gap: Int?,
    val cycles: Int,
) {
    val regular: Boolean? get() = gap?.let { it <= REGULAR_GAP_DAYS }
}

enum class Trend { SHORTER, LONGER, STABLE }

/** Median of the last year with ≥ 3 cycles minus that of the first one; |diff| ≤ 1 is stable. */
data class HistoryTrend(val fromYear: Int, val toYear: Int, val diff: Int) {
    val direction: Trend get() = when {
        abs(diff) <= 1 -> Trend.STABLE
        diff < 0 -> Trend.SHORTER
        else -> Trend.LONGER
    }
}

/** A symptom seen in [phase] in [cycles] cycles out of the [outOf] cycles with any log in that phase. */
data class RecurringSymptom(val tag: String, val value: String, val phase: Phase, val cycles: Int, val outOf: Int) {
    val frequency: Double get() = cycles.toDouble() / outOf

    /** "n out of m": exact below 10 cycles, else rounded to tenths ("8 out of 10", never 0). */
    fun display(): Pair<Int, Int> =
        if (outOf < 10) cycles to outOf else (frequency * 10).roundToInt().coerceIn(1, 10) to 10
}

data class HistoryStats(
    /** First logged period start and last cycle start (the ongoing cycle included). */
    val firstStart: LocalDate?,
    val lastStart: LocalDate?,
    val cycleCount: Int,
    val medianCycle: Int?,
    val medianPeriod: Int?,
    /** Chronological; years without a complete cycle are left out. */
    val years: List<YearStats>,
    val trend: HistoryTrend?,
    val recurring: List<RecurringSymptom>,
)

private fun roundedMedian(values: List<Int>): Int? =
    if (values.isEmpty()) null else median(values.map { it.toDouble() }).roundToInt()

/**
 * The whole history, from the same complete OK/CONFIRMED cycles as [cycleStats]. Period lengths are those of
 * the periods that start these cycles.
 */
@Suppress("UNUSED_PARAMETER") // `today` kept for the public contract, as in symptomsByPhase
fun historyStats(entries: Collection<DayEntry>, today: LocalDate, confirmed: Set<LocalDate> = emptySet()): HistoryStats {
    val starts = cycleStarts(entries)
    val complete = statCycles(entries, confirmed)
    val periodByStart = periods(entries).associate { it.start to it.length }
    val years = complete.groupBy { it.start.year }.toSortedMap().map { (year, cs) ->
        val lengths = cs.map { it.length!! }
        YearStats(
            year = year,
            medianCycle = roundedMedian(lengths)!!,
            shortest = lengths.min(),
            longest = lengths.max(),
            medianPeriod = roundedMedian(cs.mapNotNull { periodByStart[it.start] }),
            gap = if (lengths.size < 2) null else lengths.max() - lengths.min(),
            cycles = lengths.size,
        )
    }
    val full = years.filter { it.cycles >= TREND_MIN_CYCLES }
    val trend = if (full.size < 2) null else HistoryTrend(full.first().year, full.last().year, full.last().medianCycle - full.first().medianCycle)
    return HistoryStats(
        firstStart = starts.firstOrNull(),
        lastStart = starts.lastOrNull(),
        cycleCount = complete.size,
        medianCycle = roundedMedian(complete.map { it.length!! }),
        medianPeriod = roundedMedian(complete.mapNotNull { periodByStart[it.start] }),
        years = years,
        trend = trend,
        recurring = recurring(entries, complete),
    )
}

/** Top symptoms by share of cycles, one phase each (its most frequent), seen in at least 3 cycles. */
private fun recurring(entries: Collection<DayEntry>, complete: List<io.github.syns369.opencycle.core.predict.Cycle>): List<RecurringSymptom> {
    val byDay = entries.associateBy { it.date }
    val logged = mutableMapOf<Phase, Int>()
    val seen = mutableMapOf<Triple<Phase, String, String>, Int>()
    for (c in complete) {
        val len = c.length!!
        val phases = HashSet<Phase>()
        val keys = HashSet<Triple<Phase, String, String>>()
        for (i in 0 until len) {
            val e = byDay[c.start.plusDays(i.toLong()).toEpochDay()] ?: continue
            val phase = phaseOf(i, len)
            phases += phase
            for ((tag, values) in e.tags) for (v in values) keys += Triple(phase, tag, v)
        }
        phases.forEach { logged.merge(it, 1, Int::plus) }
        keys.forEach { seen.merge(it, 1, Int::plus) }
    }
    val order = compareByDescending<RecurringSymptom> { it.frequency }.thenByDescending { it.cycles }
    return seen.filterValues { it >= RECURRING_MIN_CYCLES }
        .map { (k, n) -> RecurringSymptom(k.second, k.third, k.first, n, logged.getValue(k.first)) }
        .groupBy { it.tag to it.value }
        .map { (_, v) -> v.sortedWith(order.thenBy { it.phase }).first() }
        .sortedWith(order.thenBy { it.tag }.thenBy { it.value })
        .take(RECURRING_TOP)
}
