// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.report

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.core.stats.historyStats

class FullReportTest {
    /** Adds [opt] of [cat] on cycle day [day] (1-based) of every start, creating the entry if needed. */
    private fun withTag(entries: List<DayEntry>, starts: List<LocalDate>, day: Int, cat: String, opt: String): List<DayEntry> {
        val map = entries.associateBy { it.date }.toMutableMap()
        for (s in starts) {
            val d = s.plusDays(day - 1L)
            if (d > TODAY) continue
            val e = map[d.toEpochDay()] ?: DayEntry(d.toEpochDay())
            map[d.toEpochDay()] = e.copy(tags = e.tags + (cat to ((e.tags[cat] ?: emptyList()) + opt)))
        }
        return map.values.sortedBy { it.date }
    }

    @Test fun rollingMedianOverSixCycles() {
        val s = starts(LocalDate.parse("2025-06-01"), listOf(26, 28, 30, 28, 26, 34, 28))
        val r = fullReport(history(s), TODAY, emptySet())
        assertEquals(listOf(26, 28, 30, 28, 26, 34, 28), r.cycles.map { it.length })
        assertEquals(26.0, r.cycles.first().rollingMedian, 0.0)
        assertEquals(28.0, r.cycles.last().rollingMedian, 0.0)
    }

    @Test fun heatmapBlocksAndOverflow() {
        val s = starts(LocalDate.parse("2026-06-01"), List(4) { 36 })
        var e = history(s, cramps = { false })
        e = withTag(e, s, 1, "pain", "headache")
        e = withTag(e, s, 33, "skin", "acne")
        val h = fullReport(e, TODAY, emptySet()).heatmap
        val headache = h.rows.indexOf("pain" to "headache")
        val acne = h.rows.indexOf("skin" to "acne")
        assertTrue(headache >= 0 && acne >= 0)
        assertEquals(11, h.shares[headache].size)
        assertEquals(1.0 / 3, h.shares[headache][0]!!, 1e-9) // days 1–3 logged, headache on day 1
        assertTrue(h.shares[acne][10]!! > 0.0)              // "31+" column holds cycle days past 30
        assertTrue((0..9).all { h.shares[acne][it] == 0.0 })
        assertTrue(h.rows.size <= 10)
        assertEquals(h.rowTotals.sortedDescending(), h.rowTotals)
    }

    @Test fun heatmapNullWhenNothingLogged() {
        // Flow days only: days 16–18 of each cycle have no log at all.
        val e = starts(LocalDate.parse("2026-09-01"), List(3) { 28 }).flatMap { st ->
            (0..1).map { DayEntry(st.plusDays(it.toLong()).toEpochDay(), Flow.MEDIUM, mapOf("pain" to listOf("period_cramps"))) }
        }
        val h = fullReport(e, TODAY, emptySet()).heatmap
        assertEquals(listOf("pain" to "period_cramps"), h.rows)
        assertEquals(1.0, h.shares[0][0]!!, 1e-9)
        assertNull(h.shares[0][5])
    }

    @Test fun categoriesTopSixExcludeNeutral() {
        val s = starts(LocalDate.parse("2026-06-01"), List(4) { 28 })
        var e = history(s)
        for ((i, opt) in listOf("a", "b", "c", "d", "e", "f", "g", "h", "ok").withIndex()) {
            for (k in 0..i) e = withTag(e, s, 6 + k, "digestion", opt)
        }
        val r = fullReport(e, TODAY, emptySet())
        val digestion = r.categories.first { it.tag == "digestion" }
        assertEquals(6, digestion.top.size)
        assertEquals(listOf("h", "g", "f", "e", "d", "c"), digestion.top.map { it.option })
        assertTrue(r.categories.none { it.tag == "sleep" })
        assertEquals("pain", r.categories.first().tag)
    }

    @Test fun figuresWholeHistory() {
        val (_, entries) = regular18Months()
        val r = fullReport(entries, TODAY, emptySet())
        assertEquals(historyStats(entries, TODAY).cycleCount, r.figures.cycles)
        assertEquals(28, r.figures.shortest)
        assertEquals(28, r.figures.longest)
        assertEquals(5, r.figures.medianPeriod)
        assertEquals(entries.size, r.daysLogged)
        assertEquals(entries.count { (it.flow ?: Flow.NONE) >= Flow.LIGHT }, r.periodDays)
        assertEquals(entries.size, r.daysPerYear.sumOf { it.second })
        assertEquals(entries.first().let { LocalDate.ofEpochDay(it.date) }, r.from)
    }

    @Test fun calendarHasEveryYear() {
        val (s, entries) = regular18Months()
        val r = fullReport(entries, TODAY, emptySet())
        assertEquals((s.first().year..TODAY.year).toList(), r.calendar.map { it.year })
        val second = s.first().plusDays(1)
        assertEquals(Flow.HEAVY, r.calendar.first { it.year == second.year }.flow[second.dayOfYear])
    }

    @Test fun sleepAndMoodPerYear() {
        val (_, entries) = regular18Months()
        val r = fullReport(entries, TODAY, emptySet())
        val sleepTotal = r.sleep.sumOf { it.second.values.sum() }
        assertEquals(entries.count { "sleep" in it.tags }, sleepTotal)
        assertTrue(r.mood.all { it.second.keys == setOf("irritable") })
    }

    @Test fun emptyEntries() {
        val r = fullReport(emptyList(), TODAY, emptySet())
        assertEquals(0, r.daysLogged)
        assertTrue(r.cycles.isEmpty() && r.categories.isEmpty() && r.calendar.isEmpty() && r.heatmap.rows.isEmpty())
        assertNull(r.figures.medianCycle)
        assertEquals(TODAY, r.to)
    }

    @Test fun keepTopMergesTheRestIntoOther() {
        val data = listOf(
            2025 to mapOf("a" to 5, "b" to 4, "c" to 1),
            2026 to mapOf("a" to 1, "b" to 1, "d" to 9, "e" to 2),
        )
        // Totals: d 9, a 6, b 5, e 2, c 1 -> keep d, a; b, e, c go to OTHER_OPTION.
        val kept = keepTop(data, 2)
        assertEquals(mapOf("a" to 5, OTHER_OPTION to 5), kept[0].second)
        assertEquals(mapOf("a" to 1, "d" to 9, OTHER_OPTION to 3), kept[1].second)
        assertEquals(data, keepTop(data, 5))
    }
}
