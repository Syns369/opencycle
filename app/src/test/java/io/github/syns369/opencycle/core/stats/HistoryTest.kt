// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.stats

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.core.predict.d
import io.github.syns369.opencycle.core.predict.entriesFor
import io.github.syns369.opencycle.core.predict.startsFrom

class HistoryTest {
    private val today = d("2026-12-12")

    /** One flow day per start, plus [periodDays] − 1 more flow days after each start. */
    private fun withPeriods(starts: List<LocalDate>, periodDays: Int): List<DayEntry> =
        starts.flatMap { s -> (0 until periodDays).map { DayEntry(s.plusDays(it.toLong()).toEpochDay(), Flow.MEDIUM) } }

    @Test fun emptyHistory() {
        val h = historyStats(emptyList(), today)
        assertNull(h.firstStart)
        assertNull(h.lastStart)
        assertEquals(0, h.cycleCount)
        assertNull(h.medianCycle)
        assertNull(h.medianPeriod)
        assertTrue(h.years.isEmpty())
        assertNull(h.trend)
        assertTrue(h.recurring.isEmpty())
    }

    @Test fun rangeAndTotals() {
        // 2024: 30, 30, 30 ; 2025: 28, 28, 28 (the last start is the ongoing cycle)
        val starts = startsFrom("2024-10-01", 30, 30, 30, 28, 28, 28)
        val h = historyStats(withPeriods(starts, 5), today)
        assertEquals(d("2024-10-01"), h.firstStart)
        assertEquals(starts.last(), h.lastStart)
        assertEquals(6, h.cycleCount)
        assertEquals(29, h.medianCycle)
        assertEquals(5, h.medianPeriod)
    }

    @Test fun groupsByStartYear() {
        // starts 2024-11-01 (30), 2024-12-01 (31), 2025-01-01 (25), 2025-01-26 (35), 2025-03-02 (ongoing)
        val starts = startsFrom("2024-11-01", 30, 31, 25, 35)
        val h = historyStats(entriesFor(starts), today)
        assertEquals(listOf(2024, 2025), h.years.map { it.year })
        val y24 = h.years[0]
        assertEquals(2, y24.cycles)
        assertEquals(30, y24.shortest)
        assertEquals(31, y24.longest)
        assertEquals(31, y24.medianCycle) // 30.5 rounds up
        assertEquals(1, y24.gap)
        assertEquals(true, y24.regular)
        val y25 = h.years[1]
        assertEquals(10, y25.gap)
        assertEquals(false, y25.regular)
        assertEquals(1, y25.medianPeriod)
    }

    @Test fun gapNeedsTwoCyclesInTheYear() {
        // one complete cycle in 2024, two in 2025
        val starts = startsFrom("2024-12-10", 28, 28, 28)
        val h = historyStats(entriesFor(starts), today)
        val y24 = h.years.single { it.year == 2024 }
        assertEquals(1, y24.cycles)
        assertNull(y24.gap)
        assertNull(y24.regular)
    }

    @Test fun yearsWithoutCompleteCyclesAreSkipped() {
        // 2023 has cycles, then a 450-day gap (excluded): no cycle starts in 2024
        val starts = startsFrom("2023-09-01", 28, 28, 28, 450, 28, 28)
        val h = historyStats(entriesFor(starts), today)
        assertEquals(listOf(2023, 2025), h.years.map { it.year })
    }

    @Test fun trendFromFirstToLastFullYear() {
        // 2023: 31 x4 ; 2024: 30, 30, 28 (in between, ignored) ; 2025: 28 x3
        val starts = startsFrom("2023-01-02", 31, 31, 31, 31) + startsFrom("2024-11-01", 30, 30, 28, 28, 28, 28)
        val h = historyStats(entriesFor(starts), today)
        val t = h.trend!!
        assertEquals(2023, t.fromYear)
        assertEquals(2025, t.toYear)
        assertEquals(-3, t.diff)
        assertEquals(Trend.SHORTER, t.direction)
    }

    @Test fun trendStableWithinOneDay() {
        val starts = startsFrom("2024-01-01", 28, 28, 28, 28) + startsFrom("2025-01-01", 29, 29, 29, 29)
        val t = historyStats(entriesFor(starts), today).trend!!
        assertEquals(1, t.diff)
        assertEquals(Trend.STABLE, t.direction)
    }

    @Test fun trendLonger() {
        val starts = startsFrom("2024-01-01", 27, 27, 27, 27) + startsFrom("2025-01-01", 30, 30, 30, 30)
        assertEquals(Trend.LONGER, historyStats(entriesFor(starts), today).trend!!.direction)
    }

    @Test fun noTrendWithASingleFullYear() {
        val starts = startsFrom("2025-01-01", 28, 28, 28, 28)
        assertNull(historyStats(entriesFor(starts), today).trend)
    }

    // ---- recurring symptoms ----

    private fun tag(day: LocalDate, tag: String, v: String) = DayEntry(day.toEpochDay(), tags = mapOf(tag to listOf(v)))

    @Test fun recurringCountsCyclesNotDays() {
        // 5 complete cycles of 28 days; cramps on days 1 and 2 of cycles 0..3 (4 cycles)
        val starts = startsFrom("2026-01-01", 28, 28, 28, 28, 28)
        val e = entriesFor(starts) + starts.take(4).flatMap { s -> listOf(1L, 2L).map { tag(s.plusDays(it), "pain", "period_cramps") } }
        val r = historyStats(e, today).recurring.single()
        assertEquals("pain", r.tag)
        assertEquals("period_cramps", r.value)
        assertEquals(Phase.PERIOD, r.phase)
        assertEquals(4, r.cycles)
        assertEquals(5, r.outOf) // every cycle has a log (its flow day) in the period window
        assertEquals(4 to 5, r.display())
    }

    @Test fun recurringNeedsThreeCycles() {
        val starts = startsFrom("2026-01-01", 28, 28, 28, 28, 28)
        val e = entriesFor(starts) + starts.take(2).map { tag(it.plusDays(10), "mood", "sad") }
        assertTrue(historyStats(e, today).recurring.isEmpty())
    }

    @Test fun recurringDenominatorIsCyclesWithALogInTheWindow() {
        // mid-cycle: logs only in 3 of 5 cycles, all with "energy low"
        val starts = startsFrom("2026-01-01", 28, 28, 28, 28, 28)
        val e = entriesFor(starts) + starts.take(3).map { tag(it.plusDays(12), "energy", "low") }
        val r = historyStats(e, today).recurring.single()
        assertEquals(Phase.MID, r.phase)
        assertEquals(3, r.cycles)
        assertEquals(3, r.outOf)
    }

    @Test fun recurringKeepsTopThreeAndOnePhasePerSymptom() {
        val starts = startsFrom("2026-01-01", 28, 28, 28, 28, 28)
        val e = mutableListOf<DayEntry>()
        e += entriesFor(starts)
        starts.take(5).forEach { e += tag(it.plusDays(1), "pain", "period_cramps") } // 5/5 period
        starts.take(3).forEach { e += tag(it.plusDays(12), "pain", "period_cramps") } // also mid, less frequent overall
        starts.take(4).forEach { e += tag(it.plusDays(25), "mood", "irritable") } // 4/4 premenstrual
        starts.take(3).forEach { e += tag(it.plusDays(2), "skin", "acne") } // 3/5 period
        starts.take(4).forEach { e += tag(it.plusDays(3), "energy", "low") } // 4/5 period
        val r = historyStats(e, today).recurring
        assertEquals(3, r.size)
        assertEquals(listOf("period_cramps", "irritable", "low"), r.map { it.value })
        assertEquals(Phase.PERIOD, r[0].phase)
        assertFalse(r.any { it.value == "acne" })
    }

    @Test fun displayRoundsToTenFromTenCycles() {
        assertEquals(8 to 10, RecurringSymptom("pain", "x", Phase.PERIOD, 37, 46).display())
        assertEquals(3 to 9, RecurringSymptom("pain", "x", Phase.PERIOD, 3, 9).display())
        assertEquals(1 to 10, RecurringSymptom("pain", "x", Phase.PERIOD, 3, 100).display())
    }
}
