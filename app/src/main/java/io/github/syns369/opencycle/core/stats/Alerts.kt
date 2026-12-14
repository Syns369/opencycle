// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.stats

import java.time.LocalDate
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.core.predict.cycleStarts

enum class Alert { IRREGULAR, FEW_PERIODS, PROLONGED, SPOTTING }

/** Gentle flags over the last 6 months. They never diagnose; `disabled` turns them all off. */
fun alerts(
    entries: Collection<DayEntry>,
    today: LocalDate,
    disabled: Boolean,
    confirmed: Set<LocalDate> = emptySet(),
): Set<Alert> {
    if (disabled) return emptySet()
    val from = today.minusDays(SIX_MONTHS_DAYS)
    val out = mutableSetOf<Alert>()

    val spread = spread(statCycles(entries, confirmed), from, today)
    if (spread != null && spread >= 17) out += Alert.IRREGULAR

    val allPeriods = periods(entries)
    val recent = allPeriods.filter { it.start in from..today }
    // Only judged once 6 months are logged: a new user with 2 months of data is not "few periods".
    val earliest = entries.minOfOrNull { it.date }
    val longEnough = earliest != null && earliest <= from.toEpochDay()
    if (longEnough && recent.size in 1..2) out += Alert.FEW_PERIODS
    if (recent.count { it.length >= 10 } >= 2) out += Alert.PROLONGED

    // Spotting outside periods, counted per cycle.
    val inPeriod = allPeriods.flatMap { p -> (0 until p.length).map { p.start.plusDays(it.toLong()) } }.toSet()
    val starts = cycleStarts(entries)
    val cyclesWithSpotting = entries.asSequence()
        .filter { it.flow == Flow.SPOTTING }
        .map { LocalDate.ofEpochDay(it.date) }
        .filter { it in from..today && it !in inPeriod }
        .mapNotNull { day -> starts.lastOrNull { it <= day } }
        .toSet()
    if (cyclesWithSpotting.size >= 2) out += Alert.SPOTTING
    return out
}
