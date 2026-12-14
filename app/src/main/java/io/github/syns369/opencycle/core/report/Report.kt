// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.report

import java.time.LocalDate
import kotlin.math.roundToInt
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.core.model.normId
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
private val NEUTRAL_OPTIONS = setOf("ok", "none", "good", "fine", "normal", "ok_hair", "good_hair")
private val NEUTRAL_PAIRS = setOf("pain" to "pain_free", "skin" to "clear", "energy" to "normal", "libido" to "normal", "sex_life" to "no_sex_today")

/** Whether [option] of [tag] counts in symptom rankings: not sleep, not a neutral answer. */
fun isSymptom(tag: String, option: String): Boolean {
    // Clue categories are stored under their display name ("Sex life"): compare normalised ids.
    val t = normId(tag)
    val o = normId(option)
    return t != "sleep" && o !in NEUTRAL_OPTIONS && (t to o) !in NEUTRAL_PAIRS
}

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

data class CyclePoint(val start: LocalDate, val length: Int, val rollingMedian: Double)
data class YearIntensity(val year: Int, val light: Int, val medium: Int, val heavy: Int, val spotting: Int)
data class OptionCount(val option: String, val days: Int)

/** One category's most logged options (at most [CATEGORY_TOP], most days first). */
data class CategoryCounts(val tag: String, val top: List<OptionCount>)

/**
 * The most logged symptoms (rows, tag to option) against cycle days in 3-day blocks: 1–3 … 28–30, then 31+.
 * A share is days with the symptom over logged days in that block, over complete cycles; null when nothing was logged.
 */
data class Heatmap(val rows: List<Pair<String, String>>, val rowTotals: List<Int>, val shares: List<List<Double?>>)

/** One calendar year: day of year to flow. */
data class YearDays(val year: Int, val flow: Map<Int, Flow>)

data class FullReport(
    /** First logged day (today when nothing is logged) and today. */
    val from: LocalDate,
    val to: LocalDate,
    val daysLogged: Int,
    /** Days with flow light or more. */
    val periodDays: Int,
    val daysPerYear: List<Pair<Int, Int>>,
    val figures: KeyFigures,
    val cycles: List<CyclePoint>,
    val years: List<io.github.syns369.opencycle.core.stats.YearStats>,
    val intensity: List<YearIntensity>,
    val periods: List<PeriodBar>,
    /** Pain first, then by total days. */
    val categories: List<CategoryCounts>,
    val heatmap: Heatmap,
    val calendar: List<YearDays>,
    /** Per year, days per option; years without a log of that category are left out. */
    val sleep: List<Pair<Int, Map<String, Int>>>,
    val mood: List<Pair<Int, Map<String, Int>>>,
    /** Cycle lengths per start year as a box plot. */
    val yearBoxes: List<YearBox> = emptyList(),
    /** Mood options per year, counted as positive, neutral or negative. */
    val moodValence: List<Valence> = emptyList(),
)

/** Shortest, quartiles (Tukey hinges), median and longest cycle of one year. */
data class YearBox(val year: Int, val min: Int, val q1: Double, val median: Double, val q3: Double, val max: Int)

data class Valence(val year: Int, val positive: Int, val neutral: Int, val negative: Int)

private val POSITIVE_MOODS = setOf("happy", "calm", "grateful", "excited", "confident")
private val NEUTRAL_MOODS = setOf("indifferent", "fine", "ok")
private val NEGATIVE_MOODS = setOf("sad", "irritable", "anxious", "sensitive", "mood_swings", "angry", "insecure", "not_in_control")

/** Sleep buckets bad → good first, then any other option. */
private val SLEEP_ORDER = listOf("bad", "ok", "good")

internal fun yearBox(year: Int, lengths: List<Int>): YearBox {
    val v = lengths.sorted().map { it.toDouble() }
    // Tukey hinges: halves include the median when the count is odd.
    val lower = v.subList(0, (v.size + 1) / 2)
    val upper = v.subList(v.size / 2, v.size)
    return YearBox(year, lengths.min(), median(lower), median(v), median(upper), lengths.max())
}

internal const val ROLLING_CYCLES = 6
internal const val CATEGORY_TOP = 6
internal const val HEATMAP_ROWS = 10
internal const val HEATMAP_BLOCKS = 11 // 10 blocks of 3 days, then 31+

private fun block(dayOffset: Int): Int = minOf(dayOffset / 3, HEATMAP_BLOCKS - 1)

internal fun heatmap(cycles: List<Cycle>, byDay: Map<Long, DayEntry>): Heatmap {
    val logged = IntArray(HEATMAP_BLOCKS)
    val hits = mutableMapOf<Pair<String, String>, IntArray>()
    for (c in cycles) for (i in 0 until c.length!!) {
        val e = byDay[c.start.plusDays(i.toLong()).toEpochDay()] ?: continue
        val b = block(i)
        logged[b]++
        for ((tag, values) in e.tags) for (v in values.distinct()) {
            if (isSymptom(tag, v)) hits.getOrPut(tag to v) { IntArray(HEATMAP_BLOCKS) }[b]++
        }
    }
    val rows = hits.entries.sortedWith(compareByDescending<Map.Entry<Pair<String, String>, IntArray>> { it.value.sum() }
        .thenBy { it.key.first }.thenBy { it.key.second }).take(HEATMAP_ROWS)
    return Heatmap(
        rows = rows.map { it.key },
        rowTotals = rows.map { it.value.sum() },
        shares = rows.map { r -> List(HEATMAP_BLOCKS) { b -> if (logged[b] == 0) null else r.value[b].toDouble() / logged[b] } },
    )
}

private fun perYear(entries: Collection<DayEntry>, tag: String): List<Pair<Int, Map<String, Int>>> =
    entries.filter { !it.tags[tag].isNullOrEmpty() }
        .groupBy { LocalDate.ofEpochDay(it.date).year }.toSortedMap()
        .map { (year, es) -> year to es.flatMap { it.tags.getValue(tag).distinct() }.groupingBy { it }.eachCount() }

/** The whole history. */
fun fullReport(entries: Collection<DayEntry>, today: LocalDate, confirmed: Set<LocalDate>): FullReport {
    val sorted = entries.sortedBy { it.date }
    val byDay = entries.associateBy { it.date }
    val complete = statCycles(entries, confirmed)
    val allPeriods = periods(entries)
    val periodByStart = allPeriods.associate { it.start to it.length }
    val lengths = complete.map { it.length!! }
    val bars = allPeriods.map { periodBar(it, byDay) }
    val dayCounts = mutableMapOf<Pair<String, String>, Int>()
    for (e in entries) for ((tag, values) in e.tags) for (v in values.distinct()) {
        if (isSymptom(tag, v)) dayCounts.merge(tag to v, 1, Int::plus)
    }
    val categories = dayCounts.entries.groupBy { it.key.first }.map { (tag, list) ->
        CategoryCounts(tag, list.sortedWith(compareByDescending<Map.Entry<Pair<String, String>, Int>> { it.value }.thenBy { it.key.second })
            .take(CATEGORY_TOP).map { OptionCount(it.key.second, it.value) })
    }.sortedWith(compareBy<CategoryCounts> { it.tag != "pain" }.thenByDescending { c -> c.top.sumOf { it.days } }.thenBy { it.tag })
    val yearsSpan = if (sorted.isEmpty()) IntRange.EMPTY else LocalDate.ofEpochDay(sorted.first().date).year..LocalDate.ofEpochDay(sorted.last().date).year
    return FullReport(
        from = sorted.firstOrNull()?.let { LocalDate.ofEpochDay(it.date) } ?: today,
        to = today,
        daysLogged = entries.size,
        periodDays = entries.count { (it.flow ?: Flow.NONE) >= Flow.LIGHT },
        daysPerYear = entries.groupingBy { LocalDate.ofEpochDay(it.date).year }.eachCount().toSortedMap().toList(),
        figures = keyFigures(complete, periodByStart),
        cycles = complete.mapIndexed { i, c ->
            CyclePoint(c.start, c.length!!, median(lengths.subList(maxOf(0, i - ROLLING_CYCLES + 1), i + 1).map { it.toDouble() }))
        },
        years = io.github.syns369.opencycle.core.stats.historyStats(entries, today, confirmed).years,
        intensity = bars.groupBy { it.start.year }.toSortedMap().map { (y, ps) ->
            YearIntensity(y, ps.sumOf { it.light }, ps.sumOf { it.medium }, ps.sumOf { it.heavy }, ps.sumOf { it.spotting })
        },
        periods = bars,
        categories = categories,
        heatmap = heatmap(complete, byDay),
        calendar = yearsSpan.map { y ->
            YearDays(y, sorted.filter { LocalDate.ofEpochDay(it.date).year == y && it.flow != null && it.flow != Flow.NONE }
                .associate { LocalDate.ofEpochDay(it.date).dayOfYear to it.flow!! })
        },
        sleep = perYear(entries, "sleep").map { (y, m) ->
            y to m.entries.sortedBy { SLEEP_ORDER.indexOf(it.key).let { i -> if (i < 0) SLEEP_ORDER.size else i } }.associate { it.key to it.value }
        },
        mood = perYear(entries, "mood"),
        yearBoxes = complete.groupBy { it.start.year }.toSortedMap().map { (y, cs) -> yearBox(y, cs.map { it.length!! }) },
        moodValence = perYear(entries, "mood").map { (y, m) ->
            Valence(
                y,
                positive = m.filterKeys { it in POSITIVE_MOODS }.values.sum(),
                neutral = m.filterKeys { it in NEUTRAL_MOODS }.values.sum(), // custom moods: valence unknown, left out
                negative = m.filterKeys { it in NEGATIVE_MOODS }.values.sum(),
            )
        },
    )
}
