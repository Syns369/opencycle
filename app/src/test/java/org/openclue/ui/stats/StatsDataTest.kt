// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.stats

import org.junit.Assert.assertEquals
import org.junit.Test
import org.openclue.core.predict.CycleStatus
import org.openclue.core.predict.d
import org.openclue.core.predict.entriesFor
import org.openclue.core.predict.startsFrom

class StatsDataTest {
    @Test fun historyIsTheLastSixStatCycles() {
        // 2 old 34-day cycles, 6 recent 28-day ones, then a 60-day flagged cycle
        val starts = startsFrom("2025-09-01", 34, 34, 28, 28, 28, 28, 28, 28, 60)
        val h = statsData(entriesFor(starts), d("2026-12-12"), emptySet()).history
        assertEquals(List(6) { 28 }, h.map { it.length })
        assertEquals(true, h.all { it.status == CycleStatus.OK })
    }
}
