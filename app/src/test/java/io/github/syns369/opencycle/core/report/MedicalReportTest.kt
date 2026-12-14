// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.syns369.opencycle.core.stats.Alert

class MedicalReportTest {
    @Test fun figuresCoverLast12MonthsOnly() {
        val (s, entries) = regular18Months()
        val r = medicalReport(entries, TODAY, emptySet(), alertsDisabled = false)
        val expected = s.zipWithNext().count { (a, _) -> a >= TODAY.minusDays(365) }
        assertTrue(expected in 12..14)
        assertEquals(expected, r.figures.cycles)
        assertEquals(expected, r.cycles.size)
        assertEquals(28, r.figures.medianCycle)
        assertEquals(28, r.figures.shortest)
        assertEquals(28, r.figures.longest)
        assertEquals(5, r.figures.medianPeriod)
        assertEquals(TODAY, r.to)
        assertEquals(TODAY.minusDays(365), r.from)
    }

    @Test fun periodBarsCountDaysPerIntensity() {
        val (_, entries) = regular18Months()
        val r = medicalReport(entries, TODAY, emptySet(), alertsDisabled = false)
        assertTrue(r.periods.isNotEmpty())
        assertTrue(r.periods.all { it.start >= r.from })
        for (p in r.periods) {
            assertEquals(2, p.medium)
            assertEquals(1, p.heavy)
            assertEquals(2, p.light)
            assertEquals(0, p.spotting)
            assertEquals(5, p.length)
        }
    }

    @Test fun alertsRespectSetting() {
        val s = starts(TODAY.minusDays(400), List(12) { if (it % 2 == 0) 21 else 40 })
        val entries = history(s)
        assertTrue(Alert.IRREGULAR in medicalReport(entries, TODAY, emptySet(), alertsDisabled = false).alerts)
        assertTrue(medicalReport(entries, TODAY, emptySet(), alertsDisabled = true).alerts.isEmpty())
    }

    @Test fun symptomsExcludeSleepAndNeutral() {
        val (_, entries) = regular18Months()
        val r = medicalReport(entries, TODAY, emptySet(), alertsDisabled = false)
        assertTrue(r.symptoms.isNotEmpty())
        assertTrue(r.symptoms.none { it.tag == "sleep" })
        assertFalse(isSymptom("pain", "pain_free"))
        assertFalse(isSymptom("skin", "clear"))
        assertFalse(isSymptom("energy", "normal"))
        assertFalse(isSymptom("digestion", "ok"))
        assertFalse(isSymptom("sleep", "bad"))
        assertTrue(isSymptom("pain", "period_cramps"))
        assertTrue(isSymptom("mood", "irritable"))
    }

    @Test fun painListedFirst() {
        // Cramps every other cycle, irritable every cycle: mood is more frequent, pain still comes first.
        val s = starts(TODAY.minusDays(28L * 14 + 10), List(14) { 28 })
        val r = medicalReport(history(s, cramps = { it % 2 == 0 }), TODAY, emptySet(), alertsDisabled = false)
        assertEquals("pain", r.symptoms.first().tag)
        assertTrue(r.symptoms.any { it.tag == "mood" })
        val mood = r.symptoms.first { it.tag == "mood" }
        assertTrue(mood.frequency > r.symptoms.first().frequency)
    }

    @Test fun tinyHistoryDoesNotCrash() {
        val r = medicalReport(history(listOf(TODAY.minusDays(3))), TODAY, emptySet(), alertsDisabled = false)
        assertTrue(r.cycles.isEmpty())
        assertEquals(0, r.figures.cycles)
        assertNull(r.figures.medianCycle)
        assertNull(r.figures.shortest)
        assertNull(r.figures.longest)
        assertNull(r.figures.medianPeriod)
        assertNull(r.figures.spread)
        assertTrue(r.symptoms.isEmpty())
    }
}
