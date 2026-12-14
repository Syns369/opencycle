// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.report

import java.time.LocalDate
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow

/** Made-up data only. */
internal val TODAY: LocalDate = LocalDate.parse("2026-12-14")

private val PERIOD_FLOWS = listOf(Flow.MEDIUM, Flow.HEAVY, Flow.MEDIUM, Flow.LIGHT, Flow.LIGHT)

/** Cycle starts: [first], then each of [lengths] added in turn (the last start begins the ongoing cycle). */
internal fun starts(first: LocalDate, lengths: List<Int>): List<LocalDate> =
    lengths.runningFold(first) { d, n -> d.plusDays(n.toLong()) }

/**
 * A 5-day period at each start (medium, heavy, medium, light, light), cramps on days 1–2 when [cramps] says so,
 * irritable on cycle day 26, sleep OK every third day. Days past [until] are left out.
 */
internal fun history(
    starts: List<LocalDate>,
    until: LocalDate = TODAY,
    cramps: (Int) -> Boolean = { true },
): List<DayEntry> {
    val days = sortedMapOf<LocalDate, DayEntry>()
    fun put(d: LocalDate, f: (DayEntry) -> DayEntry) {
        if (d > until) return
        days[d] = f(days[d] ?: DayEntry(d.toEpochDay()))
    }
    fun DayEntry.tag(cat: String, opt: String) = copy(tags = tags + (cat to ((tags[cat] ?: emptyList()) + opt)))
    starts.forEachIndexed { i, s ->
        PERIOD_FLOWS.forEachIndexed { k, flow -> put(s.plusDays(k.toLong())) { it.copy(flow = flow) } }
        if (cramps(i)) for (k in 0..1) put(s.plusDays(k.toLong())) { it.tag("pain", "period_cramps") }
        put(s.plusDays(25)) { it.tag("mood", "irritable") }
    }
    var d = starts.first()
    while (d <= until) { put(d) { it.tag("sleep", "ok") }; d = d.plusDays(3) }
    return days.values.toList()
}

/** Regular 28-day cycles over about 18 months before [TODAY]. */
internal fun regular18Months(): Pair<List<LocalDate>, List<DayEntry>> {
    val s = starts(TODAY.minusDays(28L * 19 + 10), List(19) { 28 })
    return s to history(s)
}
