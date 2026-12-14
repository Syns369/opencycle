// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.report

import java.time.LocalDate
import kotlin.math.roundToInt
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.core.predict.Cycle
import io.github.syns369.opencycle.core.predict.median
import io.github.syns369.opencycle.core.stats.Alert
import io.github.syns369.opencycle.core.stats.Period
import io.github.syns369.opencycle.core.stats.Phase
import io.github.syns369.opencycle.core.stats.RECURRING_MIN_CYCLES
import io.github.syns369.opencycle.core.stats.RecurringSymptom
import io.github.syns369.opencycle.core.stats.TWELVE_MONTHS_DAYS
import io.github.syns369.opencycle.core.stats.alerts
import io.github.syns369.opencycle.core.stats.periods
import io.github.syns369.opencycle.core.stats.phaseOf
import io.github.syns369.opencycle.core.stats.statCycles

/*
 * Data behind the PDF report (spec docs/superpowers/specs/2026-12-14-pdf-report-design.md).
 * Same cycles and periods as the Statistics and History screens: complete OK/CONFIRMED cycles from statCycles().
 */

data class CycleBar(val start: LocalDate, val length: Int)

/** Days of each flow level in one period. */
data class PeriodBar(val start: LocalDate, val light: Int, val medium: Int, val heavy: Int, val spotting: Int) {
    val length: Int get() = light + medium + heavy + spotting
}

data class KeyFigures(
    val medianCycle: Int?,
    val shortest: Int?,
    val longest: Int?,
    val medianPeriod: Int?,
    val cycles: Int,
    /** longest − shortest; null below 2 cycles. */
    val spread: Int?,
    val outside24to38: Int,
)

data class MedicalReport(
    val from: LocalDate,
    val to: LocalDate,
    val figures: KeyFigures,
    val cycles: List<CycleBar>,
    val periods: List<PeriodBar>,
    val alerts: Set<Alert>,
    /** Pain first, then by share of cycles; one phase per symptom (its most frequent). */
    val symptoms: List<RecurringSymptom>,
)

internal const val MEDICAL_SYMPTOMS_TOP = 8

/** Options that say "nothing to report" rather than a symptom. */
private val NEUTRAL_OPTIONS = setOf("ok", "none", "good", "fine")
private val NEUTRAL_PAIRS = setOf("pain" to "pain_free", "skin" to "clear", "energy" to "normal", "libido" to "normal")

/** Whether [option] of [tag] counts in symptom rankings: not sleep, not a neutral answer. */
fun isSymptom(tag: String, option: String): Boolean =
    tag != "sleep" && option !in NEUTRAL_OPTIONS && (tag to option) !in NEUTRAL_PAIRS

private fun roundedMedian(values: List<Int>): Int? =
    if (values.isEmpty()) null else median(values.map { it.toDouble() }).roundToInt()

internal fun keyFigures(cycles: List<Cycle>, periodByStart: Map<LocalDate, Int>): KeyFigures {
    val lengths = cycles.map { it.length!! }
    return KeyFigures(
        medianCycle = roundedMedian(lengths),
        shortest = lengths.minOrNull(),
        longest = lengths.maxOrNull(),
        medianPeriod = roundedMedian(cycles.mapNotNull { periodByStart[it.start] }),
        cycles = lengths.size,
        spread = if (lengths.size < 2) null else lengths.max() - lengths.min(),
        outside24to38 = lengths.count { it < 24 || it > 38 },
    )
}

internal fun periodBar(p: Period, byDay: Map<Long, DayEntry>): PeriodBar {
    val flows = (0 until p.length).mapNotNull { byDay[p.start.plusDays(it.toLong()).toEpochDay()]?.flow }
    return PeriodBar(
        start = p.start,
        light = flows.count { it == Flow.LIGHT },
        medium = flows.count { it == Flow.MEDIUM },
        heavy = flows.count { it == Flow.HEAVY },
        spotting = flows.count { it == Flow.SPOTTING },
    )
}

/** Symptoms seen in at least 3 of [cycles], each with its most frequent phase; pain first. */
internal fun phaseSymptoms(cycles: List<Cycle>, byDay: Map<Long, DayEntry>, top: Int): List<RecurringSymptom> {
    val logged = mutableMapOf<Phase, Int>()
    val seen = mutableMapOf<Triple<Phase, String, String>, Int>()
    for (c in cycles) {
        val len = c.length!!
        val phases = HashSet<Phase>()
        val keys = HashSet<Triple<Phase, String, String>>()
        for (i in 0 until len) {
            val e = byDay[c.start.plusDays(i.toLong()).toEpochDay()] ?: continue
            val phase = phaseOf(i, len)
            phases += phase
            for ((tag, values) in e.tags) for (v in values) if (isSymptom(tag, v)) keys += Triple(phase, tag, v)
        }
        phases.forEach { logged.merge(it, 1, Int::plus) }
        keys.forEach { seen.merge(it, 1, Int::plus) }
    }
    val order = compareByDescending<RecurringSymptom> { it.frequency }.thenByDescending { it.cycles }
    return seen.filterValues { it >= RECURRING_MIN_CYCLES }
        .map { (k, n) -> RecurringSymptom(k.second, k.third, k.first, n, logged.getValue(k.first)) }
        .groupBy { it.tag to it.value }
        .map { (_, v) -> v.sortedWith(order.thenBy { it.phase }).first() }
        .sortedWith(compareBy<RecurringSymptom> { it.tag != "pain" }.then(order).thenBy { it.tag }.thenBy { it.value })
        .take(top)
}

/** The last 12 months: cycles started from today − 365 days, their periods, alerts and symptoms. */
fun medicalReport(
    entries: Collection<DayEntry>,
    today: LocalDate,
    confirmed: Set<LocalDate>,
    alertsDisabled: Boolean,
): MedicalReport {
    val from = today.minusDays(TWELVE_MONTHS_DAYS)
    val window = statCycles(entries, confirmed).filter { it.start in from..today }
    val allPeriods = periods(entries)
    val periodByStart = allPeriods.associate { it.start to it.length }
    val byDay = entries.associateBy { it.date }
    return MedicalReport(
        from = from,
        to = today,
        figures = keyFigures(window, periodByStart),
        cycles = window.map { CycleBar(it.start, it.length!!) },
        periods = allPeriods.filter { it.start in from..today }.map { periodBar(it, byDay) },
        alerts = alerts(entries, today, alertsDisabled, confirmed),
        symptoms = phaseSymptoms(window, byDay, MEDICAL_SYMPTOMS_TOP),
    )
}
