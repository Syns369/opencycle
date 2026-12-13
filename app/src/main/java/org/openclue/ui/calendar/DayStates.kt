// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.openclue.core.model.DayEntry
import org.openclue.core.model.Flow
import org.openclue.core.predict.Prediction

/** What to draw on one calendar day. Several can hold at once (e.g. spotting inside the fertile window). */
data class DayState(
    val period: Boolean = false,
    val spotting: Boolean = false,
    val predictedPeriod: Boolean = false,
    val fertile: Boolean = false,
    val ovulation: Boolean = false,
    val today: Boolean = false,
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
    val flows = entries.associate { it.date to (it.flow ?: Flow.NONE) }
    val forecast = prediction as? Prediction.Forecast
    val out = LinkedHashMap<LocalDate, DayState>()
    for (n in 1..month.lengthOfMonth()) {
        val day = month.atDay(n)
        val flow = flows[day.toEpochDay()] ?: Flow.NONE
        val period = flow >= Flow.LIGHT
        out[day] = DayState(
            period = period,
            spotting = flow == Flow.SPOTTING,
            predictedPeriod = !period && forecast != null && day >= today &&
                day in forecast.next.start..forecast.next.end,
            fertile = forecast != null && day in forecast.fertile.start..forecast.fertile.end,
            ovulation = forecast != null && day in forecast.ovulation.start..forecast.ovulation.end,
            today = day == today,
            provisional = forecast?.provisional == true,
        )
    }
    return out
}

/** Blank cells before the 1st of a month in a grid whose weeks start on [weekStart]. */
fun leadingBlanks(firstOfMonth: DayOfWeek, weekStart: DayOfWeek): Int = (firstOfMonth.value - weekStart.value + 7) % 7
