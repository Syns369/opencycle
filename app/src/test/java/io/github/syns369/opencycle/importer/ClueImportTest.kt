// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.importer

import java.io.ByteArrayInputStream
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Test
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow

class ClueImportTest {
    private val json: String = javaClass.getResource("/clue/measurements.json")!!.readText()
    private val today: LocalDate = LocalDate.parse("2026-12-12")
    private val result by lazy { parseClueMeasurements(json, today) }

    private fun day(iso: String): DayEntry = result.days.single { it.date == LocalDate.parse(iso).toEpochDay() }

    @Test
    fun periodLevelsMap() {
        assertEquals(Flow.HEAVY, day("2026-03-01").flow)
        assertEquals(Flow.HEAVY, day("2026-03-02").flow) // very_heavy
        assertEquals(Flow.MEDIUM, day("2026-03-03").flow)
        assertEquals(Flow.LIGHT, day("2026-03-04").flow)
    }

    @Test
    fun spottingOnlyWithoutPeriod() {
        assertEquals(Flow.SPOTTING, day("2026-03-05").flow)
        assertEquals(Flow.SPOTTING, day("2026-03-06").flow)
        // 03-03 has period medium AND spotting: period wins
        assertEquals(Flow.MEDIUM, day("2026-03-03").flow)
    }

    @Test
    fun knownCategoriesMap() {
        val d = day("2026-03-07")
        assertEquals(listOf("headache", "period_cramps"), d.tags["pain"])
        assertEquals(listOf("happy", "grateful"), d.tags["mood"])
        assertEquals(listOf("low"), d.tags["energy"])
        assertEquals(listOf("clear"), d.tags["skin"])
        assertEquals(listOf("creamy"), d.tags["discharge"])
        assertNull(d.flow)
        assertEquals(listOf("high"), day("2026-03-12").tags["libido"])
        assertEquals(listOf("protected"), day("2026-03-12").tags["sex_life"])
        assertEquals(listOf("sex_life"), result.customCategories.keys.filter { it == "sex_life" })
        assertEquals(listOf("protected"), result.customCategories["sex_life"])
    }

    @Test
    fun unknownOptionOfKnownCategoryIsKeptAndRegistered() {
        assertEquals(listOf("grateful"), result.customOptions["mood"])
        assertEquals(listOf("unknown_ache"), result.customOptions["pain"])
        assertEquals(listOf("unknown_ache"), day("2026-03-16").tags["pain"])
        assertFalse(result.customCategories.containsKey("mood"))
    }

    @Test
    fun sleepBuckets() {
        assertEquals(listOf("bad"), day("2026-03-08").tags["sleep"])
        assertEquals(listOf("ok"), day("2026-03-09").tags["sleep"])
        assertEquals(listOf("good"), day("2026-03-10").tags["sleep"])
        assertEquals(listOf("good"), day("2026-03-11").tags["sleep"])
    }

    private fun one(type: String, option: String): ClueImportResult = parseClueMeasurements(
        """[{"date":"2026-03-01","type":"$type","value":[{"option":"$option"}]}]""", today,
    )

    @Test
    fun optionMappingTable() {
        val table = mapOf(
            "pain" to mapOf("period_cramps" to "period_cramps", "headache" to "headache", "migraine" to "headache", "lower_back" to "lower_back", "breast_tenderness" to "breast_tenderness"),
            "feelings" to mapOf("happy" to "happy", "fine" to "calm", "calm" to "calm", "sensitive" to "sensitive", "irritable" to "irritable", "angry" to "irritable", "sad" to "sad", "anxious" to "anxious"),
            "energy" to mapOf("exhausted" to "low", "tired" to "low", "ok" to "normal", "energetic" to "high"),
            "skin" to mapOf("good" to "clear", "ok" to "clear", "acne" to "acne", "dry" to "dry", "oily" to "oily"),
            "discharge" to mapOf("none" to "dry", "sticky" to "sticky", "creamy" to "creamy", "egg_white" to "egg_white"),
        )
        val cat = mapOf("feelings" to "mood")
        for ((type, m) in table) for ((clue, id) in m) {
            val r = one(type, clue)
            assertEquals("$type/$clue", listOf(id), r.days.single().tags[cat[type] ?: type])
            assertTrue("$type/$clue must not be custom", r.customOptions.isEmpty() && r.customCategories.isEmpty())
        }
    }

    @Test
    fun unmappedOptionsGoToCustomOptions() {
        for ((type, cat, opt) in listOf(
            Triple("pain", "pain", "leg"), Triple("pain", "pain", "joint"), Triple("pain", "pain", "ovulation"),
            Triple("pain", "pain", "pain_free"), Triple("feelings", "mood", "mood_swings"), Triple("skin", "skin", "itchy"),
        )) {
            val r = one(type, opt)
            assertEquals(listOf(opt), r.days.single().tags[cat])
            assertEquals(listOf(opt), r.customOptions[cat])
        }
    }

    @Test
    fun sleepMinutesMapToThreeBuckets() {
        assertEquals("bad", sleepBucket(0.0))
        assertEquals("bad", sleepBucket(359.0))
        assertEquals("ok", sleepBucket(360.0))
        assertEquals("ok", sleepBucket(419.0))
        assertEquals("good", sleepBucket(420.0))
    }

    @Test
    fun unknownTypeBecomesCustomCategory() {
        assertEquals(listOf("calm", "brain fog"), day("2026-03-13").tags["mind"])
        assertEquals(listOf("calm", "brain fog"), result.customCategories["mind"])
        assertEquals(listOf("bloating"), day("2026-03-13").tags["digestion"])
        assertEquals(listOf("full moon"), day("2026-03-15").tags["moon_phase"])
        assertEquals(listOf("yes"), day("2026-03-17").tags["pms"])
        assertEquals(listOf("thread checked"), day("2026-03-18").tags["iud"])
        // 4 custom categories + sex_life: mind, digestion, moon_phase, pms, iud, sex_life
        assertEquals(6, result.customCategories.size)
    }

    @Test
    fun tagsWeightBbtGoToNote() {
        assertEquals("Tag: Tried a new tea\nWeight: 61.5 kg\nBBT: 36.55 °C", day("2026-03-14").note)
    }

    @Test
    fun noteLabelsComeFromTheCaller() {
        val fr = parseClueMeasurements(json, today, ClueNoteLabels(weight = "Poids", bbt = "Température", tag = "Étiquette"))
        val note = fr.days.single { it.date == LocalDate.parse("2026-03-14").toEpochDay() }.note
        assertEquals("Étiquette: Tried a new tea\nPoids: 61.5 kg\nTempérature: 36.55 °C", note)
    }

    @Test
    fun futureRecordsAreSkipped() {
        // Same file, "today" before its last days: those records count as skipped, nothing after today is kept.
        val early = LocalDate.parse("2026-03-10")
        val r = parseClueMeasurements(json, early)
        assertTrue(r.days.all { it.date <= early.toEpochDay() })
        assertTrue(r.skippedRecords > result.skippedRecords)
        val futureRecords = parseClueMeasurements(
            """[{"date":"2026-12-13","type":"period","value":[{"option":"light"}]},{"date":"2026-12-12","type":"period","value":[{"option":"light"}]}]""",
            today,
        )
        assertEquals(1, futureRecords.skippedRecords)
        assertEquals(listOf(today.toEpochDay()), futureRecords.days.map { it.date })
    }

    @Test
    fun brokenRecordsAreSkippedAndCounted() {
        assertEquals(9, result.skippedRecords)
        assertEquals(18, result.days.size)
        assertEquals(result.days.sortedBy { it.date }, result.days)
    }

    @Test
    fun notAnArrayOrNotJsonThrows() {
        for (bad in listOf("{}", "hello", "")) {
            try { parseClueMeasurements(bad, today); fail("expected for '$bad'") } catch (_: NotAClueExportException) { }
        }
    }

    @Test
    fun zipCryptoRoundTrip() {
        val bytes = json.toByteArray()
        for (descriptor in listOf(false, true)) {
            val zip = ZipCryptoTestSupport.zip("measurements.json", bytes, "pässword 1", descriptorFlag = descriptor)
            assertEquals(json, openClueZip(ByteArrayInputStream(zip), "pässword 1".toCharArray()))
        }
    }

    @Test
    fun zipCryptoStoredMethod() {
        val zip = ZipCryptoTestSupport.zip("measurements.json", "[]".toByteArray(), "pw", method = 0)
        assertEquals("[]", openClueZip(ByteArrayInputStream(zip), "pw".toCharArray()))
    }

    @Test
    fun wrongPasswordThrows() {
        val zip = ZipCryptoTestSupport.zip("measurements.json", json.toByteArray(), "right")
        // Several wrong passwords: some pass the check byte (1 in 256) and must still be caught by the CRC.
        for (i in 0 until 600) {
            try {
                openClueZip(ByteArrayInputStream(zip), "wrong$i".toCharArray())
                fail("accepted wrong password $i")
            } catch (e: WrongPasswordException) {
                assertFalse(e.missing)
            }
        }
    }

    @Test
    fun missingPasswordIsFlagged() {
        val zip = ZipCryptoTestSupport.zip("measurements.json", json.toByteArray(), "right")
        for (pw in listOf(null, CharArray(0))) {
            try { openClueZip(ByteArrayInputStream(zip), pw); fail() } catch (e: WrongPasswordException) { assertTrue(e.missing) }
        }
    }

    @Test
    fun plainZipAndBareJsonAreAccepted() {
        val zip = ZipCryptoTestSupport.zip("measurements.json", json.toByteArray(), null)
        assertEquals(json, openClueZip(ByteArrayInputStream(zip), null))
        assertEquals(json, openClueZip(ByteArrayInputStream(("﻿" + json).toByteArray()), null))
        assertEquals(json, openClueZip(ByteArrayInputStream(json.toByteArray()), "ignored".toCharArray()))
    }

    @Test
    fun notAZipNorJsonThrows() {
        for (bytes in listOf("hello world".toByteArray(), ByteArray(0), ByteArray(100) { 7 })) {
            try { openClueZip(ByteArrayInputStream(bytes), null); fail() } catch (_: NotAClueExportException) { }
        }
        val other = ZipCryptoTestSupport.zip("other.json", "[]".toByteArray(), null)
        try { openClueZip(ByteArrayInputStream(other), null); fail() } catch (_: NotAClueExportException) { }
        // Truncated zip
        val zip = ZipCryptoTestSupport.zip("measurements.json", json.toByteArray(), "pw")
        try { openClueZip(ByteArrayInputStream(zip.copyOf(zip.size - 30)), "pw".toCharArray()); fail() } catch (_: NotAClueExportException) { }
    }

    @Test
    fun reimportingTwiceDoesNotDuplicate() {
        var store = mapOf<Long, DayEntry>()
        repeat(2) {
            store = store + result.days.associate { d -> d.date to mergeImported(store[d.date], d) }
        }
        assertEquals(result.days.associateBy { it.date }, store)
    }

    /** Runs only when OPENCYCLE_CLUE_SAMPLE points to a real extracted measurements.json; prints counts only. */
    @Test
    fun realSampleParsesWithoutSkips() {
        val path = System.getenv("OPENCYCLE_CLUE_SAMPLE")
        assumeTrue(!path.isNullOrBlank())
        val r = parseClueMeasurements(File(path!!).readText(), LocalDate.now())
        println("REAL-SAMPLE days=${r.days.size} skipped=${r.skippedRecords} customCategories=${r.customCategories.size}")
        assertEquals(0, r.skippedRecords)
        assertTrue(r.days.isNotEmpty())
    }
}
