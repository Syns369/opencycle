// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.core.predict.Prediction

/** What to draw on one calendar day. Several can hold at once (e.g. spotting inside the fertile window). */
data class DayState(
    val period: Boolean = false,
    val spotting: Boolean = false,
    val predictedPeriod: Boolean = false,
    val fertile: Boolean = false,
    val ovulation: Boolean = false,
    val today: Boolean = false,
    /** Something is logged that day (flow, a tag or a note). */
    val logged: Boolean = false,
    /** The forecast rests on fewer than 3 cycles. */
    val provisional: Boolean = false,
)

/**
 * States for every day of [month] (days of neighbouring months are not in the map).
 * A logged period day replaces the predicted-period outline; the predicted period is only shown
 * from today on, so a late period does not leave an outline on days already gone.
 */
fun dayStates(
    month: YearMonth,
    entries: Collection<DayEntry>,
    prediction: Prediction,
    today: LocalDate,
): Map<LocalDate, DayState> {
    val byDay = entries.associateBy { it.date }
    val forecast = prediction as? Prediction.Forecast
    val out = LinkedHashMap<LocalDate, DayState>()
    for (n in 1..month.lengthOfMonth()) {
        val day = month.atDay(n)
        val entry = byDay[day.toEpochDay()]
        val flow = entry?.flow ?: Flow.NONE
        val period = flow >= Flow.LIGHT
        out[day] = DayState(
            period = period,
            spotting = flow == Flow.SPOTTING,
            predictedPeriod = !period && forecast != null && day >= today &&
                day in forecast.next.start..forecast.next.end,
            fertile = forecast != null && day in forecast.fertile.start..forecast.fertile.end,
            ovulation = forecast != null && day in forecast.ovulation.start..forecast.ovulation.end,
            today = day == today,
            logged = entry != null && (entry.flow != null || entry.tags.values.any { it.isNotEmpty() } || entry.note.isNotBlank()),
            provisional = forecast?.provisional == true,
        )
    }
    return out
}

/** Week rows needed to show [month] in a grid whose weeks start on [weekStart] (4 to 6). */
fun weekRows(month: YearMonth, weekStart: DayOfWeek): Int =
    (leadingBlanks(month.atDay(1).dayOfWeek, weekStart) + month.lengthOfMonth() + 6) / 7

/** Blank cells before the 1st of a month in a grid whose weeks start on [weekStart]. */
fun leadingBlanks(firstOfMonth: DayOfWeek, weekStart: DayOfWeek): Int = (firstOfMonth.value - weekStart.value + 7) % 7
