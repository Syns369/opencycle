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

enum class Phase { PERIOD, MID, PREMENSTRUAL }

/** [hits] days with the symptom out of [loggedDays] logged days in that phase. */
data class PhaseSymptom(
    val tag: String,
    val value: String,
    val phase: Phase,
    val hits: Int,
    val loggedDays: Int,
) {
    val frequency: Double get() = hits.toDouble() / loggedDays
}

/** PERIOD = days 0..4 from the start; PREMENSTRUAL = the 5 days before the next start; MID = the rest. */
internal fun phaseOf(dayOffset: Int, cycleLength: Int): Phase = when {
    dayOffset in 0..4 -> Phase.PERIOD
    cycleLength - dayOffset in 1..5 -> Phase.PREMENSTRUAL
    else -> Phase.MID
}

internal const val MIN_SYMPTOM_HITS = 3
internal const val MIN_SYMPTOM_DAYS = 5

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
 * Symptom frequency by phase over complete cycles that count for statistics (OK or CONFIRMED;
 * excluded and flagged cycles are ignored). Empty below 3 such cycles; a symptom is returned only
 * with at least 3 sightings over at least 5 logged days in the phase.
 */
@Suppress("UNUSED_PARAMETER") // `today` kept for the public contract
fun symptomsByPhase(
    entries: Collection<DayEntry>,
    today: LocalDate,
    confirmed: Set<LocalDate> = emptySet(),
): List<PhaseSymptom> {
    val complete = statCycles(entries, confirmed)
    if (complete.size < 3) return emptyList()
    val byDay = entries.associateBy { it.date }
    val logged = mutableMapOf<Phase, Int>()
    val hits = mutableMapOf<Triple<Phase, String, String>, Int>()
    for (c in complete) {
        val len = c.length!!
        for (i in 0 until len) {
            val e = byDay[c.start.plusDays(i.toLong()).toEpochDay()] ?: continue
            val phase = phaseOf(i, len)
            logged.merge(phase, 1, Int::plus)
            for ((tag, values) in e.tags) for (v in values.distinct()) hits.merge(Triple(phase, tag, v), 1, Int::plus)
        }
    }
    return hits.map { (k, n) -> PhaseSymptom(k.second, k.third, k.first, n, logged.getValue(k.first)) }
        .filter { it.hits >= MIN_SYMPTOM_HITS && it.loggedDays >= MIN_SYMPTOM_DAYS }
        .sortedWith(compareBy({ it.phase }, { it.tag }, { it.value }))
}
