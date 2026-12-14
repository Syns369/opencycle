// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.report

import org.junit.Assert.assertEquals
import org.junit.Test

class ChartScaleTest {
    @Test fun ticksCoverMaxWithRoundSteps() {
        assertEquals(listOf(0, 10, 20, 30, 40), axisTicks(36))
        assertEquals(listOf(0, 2, 4, 6, 8), axisTicks(7))
        assertEquals(listOf(0, 200, 400, 600, 800), axisTicks(797))
        assertEquals(listOf(0, 1), axisTicks(1))
    }

    @Test fun zeroOrNegativeMaxGivesOneStep() {
        assertEquals(listOf(0, 1), axisTicks(0))
        assertEquals(listOf(0, 1), axisTicks(-3))
    }

    @Test fun rangeTicksAroundValues() {
        assertEquals(listOf(20, 25, 30, 35, 40), rangeTicks(21, 38))
        assertEquals(listOf(25, 30), rangeTicks(28, 28))
    }

    @Test fun legendWrapsBeforeTheEdge() {
        // Item widths 100 each, 10 between items, 320 available: 3 per row (100+10+100+10+100 = 320).
        assertEquals(listOf(listOf(0, 1, 2), listOf(3, 4, 5), listOf(6)), legendRows(List(7) { 100f }, 320f, 10f))
        assertEquals(listOf(listOf(0)), legendRows(listOf(500f), 320f, 10f)) // too wide alone: its own row
        assertEquals(emptyList<List<Int>>(), legendRows(emptyList(), 320f, 10f))
    }
}
