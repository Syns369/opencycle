// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.core.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.openclue.core.model.DayEntry
import org.openclue.core.model.Flow
import org.openclue.core.predict.d
import org.openclue.core.predict.entriesFor
import org.openclue.core.predict.entriesFromStarts
import org.openclue.core.predict.startsFrom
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
        val e = entriesFromStarts("2026-10-01") +
            listOf("2026-10-02", "2026-10-04").map { DayEntry(d(it).toEpochDay(), Flow.LIGHT) }
        assertEquals(4, cycleStats(e, today).medianPeriod)
    }

    // ---- symptomsByPhase ----

    @Test fun symptomsNeed3Cycles() {
        val e = entriesFor(startsFrom("2026-09-01", 28, 28)).map {
            it.copy(tags = mapOf("symptoms" to listOf("cramps")))
        }
        assertTrue(symptomsByPhase(e, today).isEmpty())
    }

    @Test fun crampsOnDay1In3Of3Cycles() {
        val e = entriesFor(startsFrom("2026-07-01", 28, 28, 28)).map {
            it.copy(tags = mapOf("symptoms" to listOf("cramps")))
        }
        val r = symptomsByPhase(e, today)
        val hit = r.single { it.tag == "symptoms" && it.value == "cramps" && it.dayOffset == 0 && !it.fromNext }
        assertEquals(1.0, hit.frequency, 1e-9)
    }

    @Test fun frequencyIsDaysWithSymptomOverDaysLogged() {
        val starts = startsFrom("2026-06-01", 28, 28, 28, 28)
        // day offset 2 logged in every complete cycle, cramps in 2 of 4
        val e = starts.dropLast(1).mapIndexed { i, s ->
            DayEntry(s.plusDays(2).toEpochDay(), tags = if (i < 2) mapOf("symptoms" to listOf("cramps")) else mapOf("mood" to listOf("calm")))
        } + entriesFor(starts)
        val r = symptomsByPhase(e, today)
        assertEquals(0.5, r.single { it.value == "cramps" && it.dayOffset == 2 && !it.fromNext }.frequency, 1e-9)
    }

    @Test fun fromNextCountsDaysBeforeNextStart() {
        val starts = startsFrom("2026-06-01", 28, 28, 28, 28)
        val e = entriesFor(starts) + starts.dropLast(1).drop(1).plus(starts.last()).map {
            DayEntry(it.minusDays(1).toEpochDay(), tags = mapOf("mood" to listOf("irritable")))
        }
        val r = symptomsByPhase(e, today)
        val hit = r.single { it.value == "irritable" && it.fromNext && it.dayOffset == 1 }
        assertEquals(1.0, hit.frequency, 1e-9)
    }

    @Test fun twoDayGapEndsThePeriod() {
        val e = entriesFromStarts("2026-10-01") +
            listOf("2026-10-02", "2026-10-05").map { DayEntry(d(it).toEpochDay(), Flow.LIGHT) }
        assertEquals(2, cycleStats(e, today).medianPeriod)
    }

    @Test fun confirmedLongCycleCountsInStats() {
        val e = entriesFor(startsFrom("2026-07-01", 28, 28, 28, 45))
        assertEquals(28, cycleStats(e, today).maxCycle)
        assertEquals(45, cycleStats(e, today, setOf(d("2026-09-23"))).maxCycle)
    }
}
