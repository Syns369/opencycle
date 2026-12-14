// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.calendar

import java.time.DayOfWeek
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.core.predict.DateRange
import io.github.syns369.opencycle.core.predict.Prediction
import io.github.syns369.opencycle.core.predict.d
import org.junit.Test

class DayStatesTest {
    private val dec = YearMonth.of(2026, 12)
    private val today = d("2026-12-10")

    private fun forecast() = Prediction.Forecast(
        cycleDay = 10,
        next = DateRange(d("2026-12-26"), d("2026-12-30")),
        nextCenter = d("2026-12-28"),
        provisional = false,
        lateDays = 0,
        ovulation = DateRange(d("2026-12-13"), d("2026-12-15")),
        fertile = DateRange(d("2026-12-08"), d("2026-12-16")),
        flagged = emptyList(),
        usedLength = 28,
    )

    private fun e(day: String, flow: Flow?) = DayEntry(d(day).toEpochDay(), flow)

    @Test fun periodDay() {
        val m = dayStates(dec, listOf(e("2026-12-02", Flow.MEDIUM)), Prediction.NoData, today)
        assertTrue(m.getValue(d("2026-12-02")).period)
        assertFalse(m.getValue(d("2026-12-02")).spotting)
    }

    @Test fun spottingOnlyIsNotPeriod() {
        val m = dayStates(dec, listOf(e("2026-12-03", Flow.SPOTTING)), Prediction.NoData, today)
        val s = m.getValue(d("2026-12-03"))
        assertTrue(s.spotting)
        assertFalse(s.period)
    }

    @Test fun predictedPeriodOnFutureDaysOnly() {
        val m = dayStates(dec, emptyList(), forecast(), today)
        assertTrue(m.getValue(d("2026-12-26")).predictedPeriod)
        assertTrue(m.getValue(d("2026-12-30")).predictedPeriod)
        assertFalse(m.getValue(d("2026-12-31")).predictedPeriod)
        val late = dayStates(dec, emptyList(), forecast(), d("2026-12-28"))
        assertFalse(late.getValue(d("2026-12-27")).predictedPeriod)
    }

    @Test fun loggedPeriodBeatsPrediction() {
        val m = dayStates(dec, listOf(e("2026-12-27", Flow.HEAVY)), forecast(), today)
        assertTrue(m.getValue(d("2026-12-27")).period)
        assertFalse(m.getValue(d("2026-12-27")).predictedPeriod)
    }

    @Test fun fertileAndOvulation() {
        val m = dayStates(dec, emptyList(), forecast(), today)
        assertTrue(m.getValue(d("2026-12-08")).fertile)
        assertTrue(m.getValue(d("2026-12-16")).fertile)
        assertFalse(m.getValue(d("2026-12-17")).fertile)
        assertTrue(m.getValue(d("2026-12-14")).ovulation)
        assertFalse(m.getValue(d("2026-12-12")).ovulation)
    }

    @Test fun todayFlag() {
        val m = dayStates(dec, emptyList(), Prediction.NoData, today)
        assertTrue(m.getValue(today).today)
        assertFalse(m.getValue(d("2026-12-11")).today)
    }

    @Test fun daysOutsideTheMonthAreAbsent() {
        val m = dayStates(dec, listOf(e("2026-11-30", Flow.MEDIUM), e("2027-01-01", Flow.MEDIUM)), forecast(), today)
        assertNull(m[d("2026-11-30")])
        assertNull(m[d("2027-01-01")])
        assertEquals(31, m.size)
    }

    @Test fun rangeCrossingMonthBoundary() {
        val f = (forecast()).copy(fertile = DateRange(d("2026-12-28"), d("2027-01-03")))
        val dec = dayStates(dec, emptyList(), f, today)
        val jan = dayStates(YearMonth.of(2027, 1), emptyList(), f, today)
        assertTrue(dec.getValue(d("2026-12-31")).fertile)
        assertFalse(dec.getValue(d("2026-12-27")).fertile)
        assertTrue(jan.getValue(d("2027-01-01")).fertile)
        assertTrue(jan.getValue(d("2027-01-03")).fertile)
        assertFalse(jan.getValue(d("2027-01-04")).fertile)
    }

    @Test fun february2028HasLeapDay() {
        val m = dayStates(YearMonth.of(2028, 2), emptyList(), Prediction.NoData, today)
        assertEquals(29, m.size)
        assertTrue(d("2028-02-29") in m)
    }

    @Test fun provisionalFollowsTheForecast() {
        assertTrue(dayStates(dec, emptyList(), forecast().copy(provisional = true), today).getValue(today).provisional)
        assertFalse(dayStates(dec, emptyList(), forecast(), today).getValue(today).provisional)
    }

    @Test fun weekStartOffset() {
        val first = DayOfWeek.TUESDAY // e.g. 1 Dec 2026
        assertEquals(1, leadingBlanks(first, DayOfWeek.MONDAY))
        assertEquals(2, leadingBlanks(first, DayOfWeek.SUNDAY))
        assertEquals(3, leadingBlanks(first, DayOfWeek.SATURDAY))
        assertEquals(0, leadingBlanks(first, DayOfWeek.TUESDAY))
    }
}

class CalendarGridTest {
    @Test fun december2026NeedsFiveMondayRows() = assertEquals(5, weekRows(YearMonth.of(2026, 12), DayOfWeek.MONDAY))

    @Test fun february2021NeedsFourRows() = assertEquals(4, weekRows(YearMonth.of(2021, 2), DayOfWeek.MONDAY))

    @Test fun august2026NeedsSixRows() = assertEquals(6, weekRows(YearMonth.of(2026, 8), DayOfWeek.MONDAY))

    @Test fun loggedWhenTagsOrNote() {
        val m = dayStates(
            YearMonth.of(2026, 12),
            listOf(
                DayEntry(d("2026-12-01").toEpochDay(), tags = mapOf("mood" to listOf("calm"))),
                DayEntry(d("2026-12-02").toEpochDay(), note = "x"),
                DayEntry(d("2026-12-03").toEpochDay(), tags = mapOf("mood" to emptyList())),
            ),
            Prediction.NoData, d("2026-12-10"),
        )
        assertTrue(m.getValue(d("2026-12-01")).logged)
        assertTrue(m.getValue(d("2026-12-02")).logged)
        assertFalse(m.getValue(d("2026-12-03")).logged)
    }
}
