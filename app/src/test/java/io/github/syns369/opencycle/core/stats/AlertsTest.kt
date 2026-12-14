// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.stats

import org.junit.Assert.assertEquals
import org.junit.Test
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.core.predict.d
import io.github.syns369.opencycle.core.predict.entriesFor
import io.github.syns369.opencycle.core.predict.entriesFromStarts
import io.github.syns369.opencycle.core.predict.startsFrom
import java.time.LocalDate

class AlertsTest {
    private val today = d("2026-12-12")
    private val regular = startsFrom("2026-07-01", 29, 29, 29, 29, 29)

    private fun flowDays(start: LocalDate, n: Int, flow: Flow = Flow.MEDIUM) =
        (0 until n).map { DayEntry(start.plusDays(it.toLong()).toEpochDay(), flow) }

    private fun spottingOn(day: LocalDate) = DayEntry(day.toEpochDay(), Flow.SPOTTING)

    @Test fun regularHistoryHasNoAlert() {
        assertEquals(emptySet<Alert>(), alerts(entriesFor(regular), today, false))
    }

    @Test fun irregular() {
        // lengths 30, 30, 47: spread 17
        val e = entriesFor(startsFrom("2026-06-20", 30, 30, 47))
        assertEquals(setOf(Alert.IRREGULAR), alerts(e, today, false))
    }

    @Test fun spread16IsNotIrregular() {
        val e = entriesFor(startsFrom("2026-06-20", 30, 30, 46))
        assertEquals(emptySet<Alert>(), alerts(e, today, false))
    }

    /** A non-period entry logged 6+ months ago: the history is long enough to judge. */
    private val oldNote = DayEntry(today.minusDays(182).toEpochDay(), null, emptyMap(), "note")

    @Test fun fewPeriodsWithTwoStarts() {
        assertEquals(setOf(Alert.FEW_PERIODS), alerts(entriesFromStarts("2026-09-01", "2026-10-01") + oldNote, today, false))
    }

    @Test fun fewPeriodsWithOneStart() {
        assertEquals(setOf(Alert.FEW_PERIODS), alerts(entriesFromStarts("2026-11-01") + oldNote, today, false))
    }

    @Test fun shortHistoryIsNotFewPeriods() {
        // New user: two months logged, two periods. Not enough history to flag anything.
        assertEquals(emptySet<Alert>(), alerts(entriesFromStarts("2026-10-12", "2026-11-10"), today, false))
        // One day short of 6 months is still too short.
        val almost = DayEntry(today.minusDays(181).toEpochDay(), null, emptyMap(), "note")
        assertEquals(emptySet<Alert>(), alerts(entriesFromStarts("2026-11-01") + almost, today, false))
    }

    @Test fun noPeriodsAtAllIsNotFewPeriods() {
        assertEquals(emptySet<Alert>(), alerts(emptyList(), today, false))
    }

    @Test fun oldStartsDoNotCount() {
        // one start in the window, the rest a year back
        val e = entriesFromStarts("2025-09-01", "2025-10-01", "2025-11-01", "2026-11-01")
        assertEquals(setOf(Alert.FEW_PERIODS), alerts(e, today, false))
    }

    @Test fun prolonged() {
        val e = entriesFor(regular).filter { it.date != regular[1].toEpochDay() && it.date != regular[2].toEpochDay() } +
            flowDays(regular[1], 10) + flowDays(regular[2], 11)
        assertEquals(setOf(Alert.PROLONGED), alerts(e, today, false))
    }

    @Test fun onlyOneProlongedPeriodIsNotAlert() {
        val e = entriesFor(regular).filter { it.date != regular[1].toEpochDay() } + flowDays(regular[1], 10)
        assertEquals(emptySet<Alert>(), alerts(e, today, false))
    }

    @Test fun spottingOutsidePeriodsInTwoCycles() {
        val e = entriesFor(regular) + spottingOn(regular[1].plusDays(12)) + spottingOn(regular[3].plusDays(14))
        assertEquals(setOf(Alert.SPOTTING), alerts(e, today, false))
    }

    @Test fun spottingInOneCycleIsNotAlert() {
        val e = entriesFor(regular) + spottingOn(regular[1].plusDays(12)) + spottingOn(regular[1].plusDays(14))
        assertEquals(emptySet<Alert>(), alerts(e, today, false))
    }

    @Test fun spottingInsidePeriodDoesNotCount() {
        val e = entriesFor(regular) + spottingOn(regular[1].plusDays(1)) + spottingOn(regular[3].plusDays(1))
        assertEquals(emptySet<Alert>(), alerts(e, today, false))
    }

    @Test fun alertsDisabledReturnsEmpty() {
        val e = entriesFromStarts("2026-11-01")
        assertEquals(emptySet<Alert>(), alerts(e, today, true))
    }

    @Test fun confirmedLongCycleRaisesIrregular() {
        val e = entriesFor(startsFrom("2026-07-01", 28, 28, 28, 45))
        assertEquals(emptySet<Alert>(), alerts(e, today, false))
        assertEquals(setOf(Alert.IRREGULAR), alerts(e, today, false, setOf(d("2026-09-23"))))
    }

    @Test fun threeStartsIsNotFewPeriods() {
        val e = entriesFromStarts("2026-09-01", "2026-09-30", "2026-10-29")
        assertEquals(emptySet<Alert>(), alerts(e, today, false))
    }

    @Test fun twoNineDayPeriodsAreNotProlonged() {
        val e = entriesFor(regular).filter { it.date != regular[1].toEpochDay() && it.date != regular[2].toEpochDay() } +
            flowDays(regular[1], 9) + flowDays(regular[2], 9)
        assertEquals(emptySet<Alert>(), alerts(e, today, false))
    }
}
