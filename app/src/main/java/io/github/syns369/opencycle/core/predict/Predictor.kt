// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.predict

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import io.github.syns369.opencycle.core.model.DayEntry

data class DateRange(val start: LocalDate, val end: LocalDate)

sealed interface Prediction {
    data object NoData : Prediction

    data class Forecast(
        val cycleDay: Int,
        val next: DateRange,
        val nextCenter: LocalDate,
        val provisional: Boolean,
        val lateDays: Int,
        val ovulation: DateRange,
        val fertile: DateRange,
        val flagged: List<Cycle>,
        val usedLength: Int,
    ) : Prediction
}

private const val DEFAULT_LENGTH = 29

fun predict(
    entries: Collection<DayEntry>,
    today: LocalDate,
    confirmed: Set<LocalDate> = emptySet(),
): Prediction {
    val starts = cycleStarts(entries)
    if (starts.isEmpty()) return Prediction.NoData
    val all = cycles(starts, confirmed)
    val lastStart = starts.last()
    val used = all.filter { it.status == CycleStatus.OK || it.status == CycleStatus.CONFIRMED }
        .mapNotNull { it.length }.takeLast(6)
    val n = used.size
    val usedLength: Int
    val margin: Int
    if (n == 0) {
        usedLength = DEFAULT_LENGTH
        margin = 4
    } else {
        val values = used.map { it.toDouble() }
        val med = median(values)
        usedLength = ((n * med + 2 * DEFAULT_LENGTH) / (n + 2)).roundToInt()
        margin = when (n) {
            1 -> 4
            2 -> 3
            else -> max(2, (1.4826 * median(values.map { abs(it - med) })).roundToInt())
        }
    }
    val cycleDay = ChronoUnit.DAYS.between(lastStart, today).toInt() + 1
    var center = lastStart.plusDays(usedLength.toLong())
    var next = DateRange(center.minusDays(margin.toLong()), center.plusDays(margin.toLong()))
    var lateDays = 0
    if (today.isAfter(next.end)) {
        lateDays = ChronoUnit.DAYS.between(center, today).toInt()
        val longer = used.filter { it > cycleDay - 1 }
        if (longer.isNotEmpty()) {
            center = lastStart.plusDays(median(longer.map { it.toDouble() }).roundToInt().toLong())
            next = DateRange(center.minusDays(margin.toLong()), center.plusDays(margin.toLong()))
        }
    }
    val ov = center.minusDays(13)
    val ovulation = DateRange(ov.minusDays(margin.toLong()), ov.plusDays(margin.toLong()))
    val fertile = DateRange(ovulation.start.minusDays(5), ovulation.end.plusDays(1))
    return Prediction.Forecast(
        cycleDay = cycleDay,
        next = next,
        nextCenter = center,
        provisional = n < 3,
        lateDays = lateDays,
        ovulation = ovulation,
        fertile = fertile,
        flagged = all.filter { it.status == CycleStatus.FLAGGED },
        usedLength = usedLength,
    )
}
