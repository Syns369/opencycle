// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.predict

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import io.github.syns369.opencycle.core.model.Flow

class CyclesTest {
    @Test fun spottingDoesNotStartPeriod() {
        val e = listOf(flowOn("2026-01-01", Flow.SPOTTING), flowOn("2026-01-02", Flow.LIGHT))
        assertEquals(listOf(d("2026-01-02")), cycleStarts(e))
    }

    @Test fun flowWithin10DaysIsSamePeriod() {
        val e = entriesFromStarts("2026-01-01", "2026-01-11", "2026-01-22")
        assertEquals(listOf(d("2026-01-01"), d("2026-01-22")), cycleStarts(e))
        // 11 days after the last flow day starts a new period
        assertEquals(2, cycleStarts(entriesFromStarts("2026-01-01", "2026-01-12")).size)
    }

    @Test fun editingPastDayRecomputes() {
        val base = entriesFromStarts("2026-01-01", "2026-01-29")
        val before = cycleStarts(base)
        assertEquals(before, cycleStarts(base + flowOn("2026-01-06", Flow.LIGHT)))
        val shifted = listOf(flowOn("2026-01-02"), flowOn("2026-01-03"), flowOn("2026-01-29"))
        assertEquals(listOf(d("2026-01-02"), d("2026-01-29")), cycleStarts(shifted))
        val removedFirst = shifted.drop(1)
        assertEquals(listOf(d("2026-01-03"), d("2026-01-29")), cycleStarts(removedFirst))
    }

    @Test fun lastStartHasNoLength() {
        val c = cycles(startsFrom("2026-01-01", 28, 28), emptySet())
        assertEquals(listOf<Int?>(28, 28, null), c.map { it.length })
    }

    @Test fun missedPeriodIsFlagged() {
        val starts = startsFrom("2026-01-01", 28, 29, 28, 57, 28)
        val c = cycles(starts, emptySet())
        assertEquals(CycleStatus.FLAGGED, c[3].status)
        assertEquals(CycleStatus.OK, c[4].status)
        val confirmed = cycles(starts, setOf(starts[3]))
        assertEquals(CycleStatus.CONFIRMED, confirmed[3].status)
    }

    @Test fun over90Excluded() {
        val c = cycles(startsFrom("2026-01-01", 28, 91, 28), emptySet())
        assertEquals(CycleStatus.EXCLUDED, c[1].status)
        assertNull(c.last().length)
    }

    @Test fun under15Excluded() {
        val c = cycles(startsFrom("2026-01-01", 28, 14, 28), emptySet())
        assertEquals(CycleStatus.EXCLUDED, c[1].status)
    }
}
