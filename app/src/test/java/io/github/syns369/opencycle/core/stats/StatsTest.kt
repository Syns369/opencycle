// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.stats

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.core.predict.d
import io.github.syns369.opencycle.core.predict.entriesFor
import io.github.syns369.opencycle.core.predict.entriesFromStarts
import io.github.syns369.opencycle.core.predict.startsFrom
import org.junit.Test

class StatsTest {
    private val today = d("2026-12-12")

    @Test fun statsOfMockup() {
        val e = entriesFromStarts("2026-08-03", "2026-09-01", "2026-09-30", "2026-10-29", "2026-11-26")
        val s = cycleStats(e, today)
        assertEquals(29, s.medianCycle)
        assertEquals(28, s.minCycle)
        assertEquals(29, s.maxCycle)
        assertEquals(4, s.cycleCount)
        assertEquals(0, s.outside24to38)
        assertEquals(1, s.medianPeriod)
        assertFalse(s.veryVariable)
    }

    @Test fun emptyHistory() {
        val s = cycleStats(emptyList(), today)
        assertNull(s.medianCycle)
        assertNull(s.medianPeriod)
        assertNull(s.spread6m)
        assertNull(s.medianCld)
        assertEquals(0, s.cycleCount)
    }

    @Test fun veryVariableAbove9() {
        // lengths 28, 40, 27, 41: successive differences 12, 13, 14 -> median 13
        val e = entriesFor(startsFrom("2026-05-01", 28, 40, 27, 41))
        val s = cycleStats(e, today)
        assertEquals(13, s.medianCld)
        assertTrue(s.veryVariable)
        assertEquals(2, s.outside24to38)
    }

    @Test fun notVeryVariableAt9() {
        // lengths 28, 37, 28, 37: differences 9, 9, 9
        val s = cycleStats(entriesFor(startsFrom("2026-05-01", 28, 37, 28, 37)), today)
        assertEquals(9, s.medianCld)
        assertFalse(s.veryVariable)
    }

    @Test fun spreadWindows() {
        // the 40-day cycle starts 2025-12-31: outside 6 months, inside 12 months
        val starts = startsFrom("2025-12-01", 30, 40, 28, 29, 28, 29, 28, 29, 28, 29)
        val s = cycleStats(entriesFor(starts), today)
        assertEquals(1, s.spread6m)
        assertEquals(12, s.spread12m)
    }

    @Test fun spreadNullBelowTwoCycles() {
        val s = cycleStats(entriesFromStarts("2026-10-01", "2026-10-29"), today)
        assertNull(s.spread6m)
        assertNull(s.spread12m)
        assertEquals(28, s.medianCycle)
    }

    @Test fun periodLengthAllowsOneDayGap() {
        val e = entriesFromStarts("2026-10-01", "2026-10-29") +
            listOf("2026-10-02", "2026-10-04").map { DayEntry(d(it).toEpochDay(), Flow.LIGHT) }
        assertEquals(4, cycleStats(e, today).medianPeriod)
    }

    // ---- symptomsByPhase ----

    private fun tagged(day: LocalDate, tag: String = "symptoms", v: String = "cramps") =
        DayEntry(day.toEpochDay(), tags = mapOf(tag to listOf(v)))

    private fun cycles4() = startsFrom("2026-06-01", 28, 28, 28, 28)

    @Test fun symptomsNeed3Cycles() {
        val e = entriesFor(startsFrom("2026-09-01", 28, 28)).map { it.copy(tags = mapOf("symptoms" to listOf("cramps"))) }
        assertTrue(symptomsByPhase(e, today).isEmpty())
    }

    @Test fun excludedCyclesDoNotCountTowardTheGate() {
        // 2 usable cycles + one 100-day (excluded) cycle
        val e = entriesFor(startsFrom("2026-01-01", 28, 28, 100)).map { it.copy(tags = mapOf("symptoms" to listOf("cramps"))) }
        assertTrue(symptomsByPhase(e, today).isEmpty())
    }

    @Test fun singleSightingIsNotReturned() {
        val starts = cycles4()
        val e = entriesFor(starts) + tagged(starts[0].plusDays(1))
        assertTrue(symptomsByPhase(e, today).isEmpty())
    }

    @Test fun threeSightingsOutOfFiveDaysIsReturnedAt60Percent() {
        val starts = cycles4()
        // period phase: 5 logged days (the 4 start days + one more); cramps on 3 of them
        val e = starts.mapIndexed { i, s ->
            DayEntry(s.toEpochDay(), Flow.MEDIUM, if (i in 0..2) mapOf("symptoms" to listOf("cramps")) else emptyMap())
        } + DayEntry(starts[3].plusDays(1).toEpochDay())
        val r = symptomsByPhase(e, today).single { it.value == "cramps" }
        assertEquals(Phase.PERIOD, r.phase)
        assertEquals(3, r.hits)
        assertEquals(0.6, r.frequency, 1e-9)
    }

    @Test fun windowBoundaries() {
        assertEquals(Phase.PERIOD, phaseOf(0, 28))
        assertEquals(Phase.PERIOD, phaseOf(4, 28))
        assertEquals(Phase.MID, phaseOf(5, 28))
        assertEquals(Phase.MID, phaseOf(22, 28))
        assertEquals(Phase.PREMENSTRUAL, phaseOf(23, 28)) // 5 days before the next start
        assertEquals(Phase.PREMENSTRUAL, phaseOf(27, 28)) // 1 day before
    }

    @Test fun premenstrualSymptomsAreGrouped() {
        val starts = cycles4()
        // 2 days in the last 5 of each of 4 cycles: 8 sightings, 8 logged days (start days are in the period phase)
        val e = entriesFor(starts) + starts.drop(1).flatMap { s ->
            listOf(1L, 3L).map { tagged(s.minusDays(it), "mood", "irritable") }
        }
        val r = symptomsByPhase(e, today).single { it.value == "irritable" }
        assertEquals(Phase.PREMENSTRUAL, r.phase)
        assertEquals(8, r.hits)
        assertEquals(8, r.loggedDays)
    }

    @Test fun twoDayGapEndsThePeriod() {
        val e = entriesFromStarts("2026-10-01", "2026-10-29") +
            listOf("2026-10-02", "2026-10-05").map { DayEntry(d(it).toEpochDay(), Flow.LIGHT) }
        assertEquals(2, cycleStats(e, today).medianPeriod)
    }

    @Test fun confirmedLongCycleCountsInStats() {
        val e = entriesFor(startsFrom("2026-07-01", 28, 28, 28, 45))
        assertEquals(28, cycleStats(e, today).maxCycle)
        assertEquals(45, cycleStats(e, today, setOf(d("2026-09-23"))).maxCycle)
    }

    // ---- recent windows ----

    /** 6 old 34-day cycles with 7-day periods, then 6 recent 28-day cycles with 3-day periods. */
    private fun longHistory(): List<DayEntry> {
        val starts = startsFrom("2025-06-01", 34, 34, 34, 34, 34, 34, 28, 28, 28, 28, 28, 28)
        return entriesFor(starts) + starts.flatMapIndexed { i, s ->
            val extra = if (i < 6) 6L else 2L
            (1L..extra).map { DayEntry(s.plusDays(it).toEpochDay(), Flow.LIGHT) }
        }
    }

    @Test fun tilesUseTheLastSixCycles() {
        val s = cycleStats(longHistory(), today)
        assertEquals(28, s.medianCycle)
        assertEquals(28, s.minCycle)
        assertEquals(28, s.maxCycle)
        assertEquals(3, s.medianPeriod)
        assertEquals(6, s.cycleCount)
    }

    @Test fun recentWindowIsAParameter() {
        val s = cycleStats(longHistory(), today, recentCycles = 8)
        assertEquals(34, s.maxCycle)
        assertEquals(8, s.cycleCount)
    }

    @Test fun regularityKeepsTwelveMonths() {
        // starts since 2025-12-12: the 6 recent cycles only
        val s = cycleStats(longHistory(), today)
        assertEquals(0, s.spread12m)
        assertEquals(6, s.regularityCount)
    }

    @Test fun symptomsUseTheLastTwelveCycles() {
        val starts = startsFrom("2025-11-01", *IntArray(14) { 28 })
        // headache only in the 2 oldest cycles (mid-cycle); cramps on each of the 12 recent start days
        val e = starts.mapIndexed { i, s ->
            DayEntry(s.toEpochDay(), Flow.MEDIUM, if (i in 2..13) mapOf("symptoms" to listOf("cramps")) else emptyMap())
        } + starts.take(2).flatMap { s -> (10L..12L).map { tagged(s.plusDays(it), v = "headache") } }
        val r = symptomsByPhase(e, today)
        assertTrue(r.none { it.value == "headache" })
        val cramps = r.single { it.value == "cramps" }
        assertEquals(12, cramps.hits)
        assertEquals(12, cramps.loggedDays)
    }
}
