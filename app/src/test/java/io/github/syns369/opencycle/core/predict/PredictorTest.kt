// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.predict

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PredictorTest {
    private fun forecast(p: Prediction) = p as Prediction.Forecast

    @Test fun mockupExample() {
        val e = entriesFromStarts("2026-08-03", "2026-09-01", "2026-09-30", "2026-10-29", "2026-11-26")
        val f = forecast(predict(e, d("2026-12-12")))
        assertEquals(17, f.cycleDay)
        assertEquals(DateRange(d("2026-12-23"), d("2026-12-27")), f.next)
        assertEquals(DateRange(d("2026-12-10"), d("2026-12-14")), f.ovulation)
        assertEquals(DateRange(d("2026-12-05"), d("2026-12-15")), f.fertile)
        assertFalse(f.provisional)
    }

    @Test fun noData() {
        assertEquals(Prediction.NoData, predict(emptyList(), d("2026-12-12")))
    }

    @Test fun startOnlyIsProvisional() {
        val f = forecast(predict(entriesFromStarts("2026-12-01"), d("2026-12-05")))
        assertTrue(f.provisional)
        assertEquals(29, f.usedLength)
        assertEquals(DateRange(d("2026-12-26"), d("2027-01-03")), f.next)
    }

    @Test fun oneCycleIsProvisionalPlusMinus4() {
        val starts = startsFrom("2026-10-01", 28)
        val f = forecast(predict(entriesFor(starts), d("2026-10-30")))
        assertTrue(f.provisional)
        assertEquals(f.nextCenter.minusDays(4), f.next.start)
        assertEquals(f.nextCenter.plusDays(4), f.next.end)
        assertEquals(29, f.usedLength) // round((28 + 58) / 3)
    }

    @Test fun twoCyclesPlusMinus3() {
        val starts = startsFrom("2026-09-01", 28, 28)
        val f = forecast(predict(entriesFor(starts), d("2026-10-30")))
        assertTrue(f.provisional)
        assertEquals(f.nextCenter.minusDays(3), f.next.start)
        assertEquals(f.nextCenter.plusDays(3), f.next.end)
    }

    @Test fun missedPeriodIsFlaggedAndNotUsed() {
        val starts = startsFrom("2026-01-01", 28, 30, 57, 28)
        val today = starts.last().plusDays(5)
        val f = forecast(predict(entriesFor(starts), today))
        assertEquals(listOf(starts[2]), f.flagged.map { it.start })
        // used = 28, 30, 28 -> median 28, n = 3 -> round(142 / 5) = 28
        assertEquals(28, f.usedLength)
        val c = forecast(predict(entriesFor(starts), today, setOf(starts[2])))
        assertTrue(c.flagged.isEmpty())
        // used = 28, 30, 57, 28 -> median 29, n = 4 -> round(174 / 6) = 29
        assertEquals(29, c.usedLength)
    }

    @Test fun lateReEstimatesFromLongerCycles() {
        val starts = startsFrom("2026-01-01", 25, 25, 25, 35, 35)
        val last = starts.last()
        val e = entriesFor(starts)
        // used median 25, n = 5 -> usedLength 26, margin 2 -> next.end = last + 28
        val onTime = forecast(predict(e, last.plusDays(10)))
        assertEquals(last.plusDays(26), onTime.nextCenter)
        val f = forecast(predict(e, last.plusDays(30)))
        assertEquals(4, f.lateDays) // from the original center (+26)
        assertEquals(last.plusDays(35), f.nextCenter) // median of used lengths > 30
        assertEquals(DateRange(last.plusDays(33), last.plusDays(37)), f.next)
        assertEquals(DateRange(last.plusDays(20), last.plusDays(24)), f.ovulation)
    }

    @Test fun lateState() {
        val starts = startsFrom("2026-01-01", 28, 28, 28, 28)
        val e = entriesFor(starts)
        val f0 = forecast(predict(e, starts.last().plusDays(10)))
        val today = f0.next.end.plusDays(3)
        val f = forecast(predict(e, today))
        assertEquals(5, f.lateDays)
        assertEquals(0, f0.lateDays)
    }
}
