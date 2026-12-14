// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.core.predict.DateRange
import io.github.syns369.opencycle.core.predict.Prediction
import io.github.syns369.opencycle.core.predict.d
import io.github.syns369.opencycle.core.predict.entriesFor
import io.github.syns369.opencycle.core.predict.flowOn
import io.github.syns369.opencycle.core.predict.predict
import io.github.syns369.opencycle.core.predict.startsFrom

class CycleRingTest {
    private val entries = entriesFor(startsFrom("2026-01-01", 28, 28, 28)) +
        listOf(flowOn("2026-03-30"), flowOn("2026-03-31", Flow.LIGHT))

    private fun forecast(today: String) = predict(entries, d(today)) as Prediction.Forecast

    @Test
    fun periodRunsAndMarkerFromEntries() {
        // Last start 2026-03-26 (3 x 28 days after 01-01), flow on day 0, day 4 and day 5.
        val f = forecast("2026-04-05")
        val seg = ringSegments(f, entries)
        assertEquals(listOf(0..0, 4..5), seg.period)
        assertEquals(11, seg.cycleDay)
        assertEquals(f.usedLength, seg.length)
        assertNotNull(seg.fertile)
    }

    @Test
    fun lateCycleFillsTheRing() {
        val f = forecast("2026-05-20")
        val seg = ringSegments(f, entries)
        assertEquals(f.cycleDay, seg.length)
        assertNull(seg.predicted)
    }

    @Test
    fun rangesEntirelyOutsideTheRingAreDropped() {
        val f = forecast("2026-04-05")
        val before = DateRange(d("2026-01-01"), d("2026-01-05"))
        val after = DateRange(d("2026-06-01"), d("2026-06-05"))
        val seg = ringSegments(f.copy(fertile = before, next = after), entries)
        assertNull(seg.fertile)
        assertNull(seg.predicted)
        val seg2 = ringSegments(f.copy(fertile = after, next = before), entries)
        assertNull(seg2.fertile)
        assertNull(seg2.predicted)
    }
}
