// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.core.stats

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt
import org.openclue.core.model.DayEntry
import org.openclue.core.model.Flow
import org.openclue.core.predict.Cycle
import org.openclue.core.predict.CycleStatus
import org.openclue.core.predict.cycleStarts
import org.openclue.core.predict.cycles
import org.openclue.core.predict.median

data class CycleStats(
    val medianCycle: Int?,
    val minCycle: Int?,
    val maxCycle: Int?,
    val medianPeriod: Int?,
    val spread6m: Int?,
    val spread12m: Int?,
    val medianCld: Int?,
    val veryVariable: Boolean,
    val outside24to38: Int,
    val cycleCount: Int,
)

data class PhaseSymptom(
    val tag: String,
    val value: String,
    val dayOffset: Int,
    val fromNext: Boolean,
    val frequency: Double,
)

internal const val SIX_MONTHS_DAYS = 182L
internal const val TWELVE_MONTHS_DAYS = 365L

/** A period: first flow day and its length (consecutive flow days, 1-day gaps allowed). */
internal data class Period(val start: LocalDate, val length: Int)

internal fun periods(entries: Collection<DayEntry>): List<Period> {
    val flowDays = entries.filter { (it.flow ?: Flow.NONE) >= Flow.SPOTTING }
        .map { LocalDate.ofEpochDay(it.date) }.distinct().sorted()
    val starts = cycleStarts(entries)
    return starts.mapIndexed { i, start ->
        val next = starts.getOrNull(i + 1)
        var end = start
        for (day in flowDays.filter { it > start && (next == null || it < next) }) {
            if (ChronoUnit.DAYS.between(end, day) <= 2) end = day else break
        }
        Period(start, ChronoUnit.DAYS.between(start, end).toInt() + 1)
    }
}

/** Complete cycles usable for statistics (status OK or CONFIRMED). */
internal fun statCycles(entries: Collection<DayEntry>, confirmed: Set<LocalDate> = emptySet()): List<Cycle> =
    cycles(cycleStarts(entries), confirmed).filter {
        it.length != null && (it.status == CycleStatus.OK || it.status == CycleStatus.CONFIRMED)
    }

internal fun spread(cycles: List<Cycle>, from: LocalDate, to: LocalDate): Int? {
    val lengths = cycles.filter { it.start in from..to }.mapNotNull { it.length }
    return if (lengths.size < 2) null else lengths.max() - lengths.min()
}

private fun roundedMedian(values: List<Int>): Int? =
    if (values.isEmpty()) null else median(values.map { it.toDouble() }).roundToInt()

fun cycleStats(
    entries: Collection<DayEntry>,
    today: LocalDate,
    confirmed: Set<LocalDate> = emptySet(),
): CycleStats {
    val complete = statCycles(entries, confirmed)
    val lengths = complete.mapNotNull { it.length }
    val clds = lengths.zipWithNext { a, b -> abs(b - a) }
    val medianCld = roundedMedian(clds)
    return CycleStats(
        medianCycle = roundedMedian(lengths),
        minCycle = lengths.minOrNull(),
        maxCycle = lengths.maxOrNull(),
        medianPeriod = roundedMedian(periods(entries).map { it.length }),
        spread6m = spread(complete, today.minusDays(SIX_MONTHS_DAYS), today),
        spread12m = spread(complete, today.minusDays(TWELVE_MONTHS_DAYS), today),
        medianCld = medianCld,
        veryVariable = medianCld != null && medianCld > 9,
        outside24to38 = lengths.count { it < 24 || it > 38 },
        cycleCount = lengths.size,
    )
}

/**
 * Symptom frequency by cycle phase, over complete cycles (known length).
 * Empty below 3 complete cycles. frequency = days with the symptom / days with any log at that offset.
 */
@Suppress("UNUSED_PARAMETER") // `today` kept for the public contract
fun symptomsByPhase(
    entries: Collection<DayEntry>,
    today: LocalDate,
    confirmed: Set<LocalDate> = emptySet(),
): List<PhaseSymptom> {
    val complete = cycles(cycleStarts(entries), confirmed).filter { it.length != null }
    if (complete.size < 3) return emptyList()
    val byDay = entries.associateBy { it.date }
    // key: (fromNext, offset) -> logged day count / symptom counts
    val logged = mutableMapOf<Pair<Boolean, Int>, Int>()
    val hits = mutableMapOf<Triple<Boolean, Int, Pair<String, String>>, Int>()
    for (c in complete) {
        val len = c.length!!
        for (i in 0 until len) {
            val e = byDay[c.start.plusDays(i.toLong()).toEpochDay()] ?: continue
            for (key in listOf(false to i, true to (len - i))) {
                logged.merge(key, 1, Int::plus)
                for ((tag, values) in e.tags) for (v in values.distinct()) {
                    hits.merge(Triple(key.first, key.second, tag to v), 1, Int::plus)
                }
            }
        }
    }
    return hits.map { (k, n) ->
        PhaseSymptom(k.third.first, k.third.second, k.second, k.first, n.toDouble() / logged.getValue(k.first to k.second))
    }.filter { it.frequency > 0 }
        .sortedWith(compareBy({ it.fromNext }, { it.dayOffset }, { it.tag }, { it.value }))
}
