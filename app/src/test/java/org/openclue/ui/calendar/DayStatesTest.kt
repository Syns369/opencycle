// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.calendar

import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.openclue.core.model.DayEntry
import org.openclue.core.model.Flow
import org.openclue.core.predict.DateRange
import org.openclue.core.predict.Prediction
import org.openclue.core.predict.d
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
}
