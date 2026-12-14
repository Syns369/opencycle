// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.data

import org.junit.Assert.assertEquals
import org.junit.Test
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow

class SettingsTest {
    @Test
    fun settingsJsonRoundTrip() {
        val s = Settings(
            hiddenCategories = setOf("mood"),
            customCategories = mapOf("pain" to listOf("back", "head")),
            confirmedCycles = setOf(19000L, 19028L),
            alertsDisabled = true,
            autoBackup = true,
            backupTreeUri = "content://tree/x",
            lastBackupOk = 1_700_000_000_000L,
            setupDone = true,
        )
        assertEquals(s, settingsFromBytes(settingsToBytes(s)))
    }

    @Test
    fun defaultsRoundTripAndUnknownKeysIgnored() {
        assertEquals(Settings(), settingsFromBytes(settingsToBytes(Settings())))
        assertEquals(Settings(alertsDisabled = true), settingsFromBytes("""{"alertsDisabled":true,"future":1}""".toByteArray()))
    }

    @Test
    fun setupDoneDefaultsToFalseWhenAbsent() {
        assertEquals(false, Settings().setupDone)
        assertEquals(false, settingsFromBytes("""{"phraseSaved":true}""".toByteArray()).setupDone)
        assertEquals(true, settingsFromBytes(settingsToBytes(Settings(setupDone = true))).setupDone)
    }

    @Test
    fun csvHeaderAndRows() {
        val csv = entriesToCsv(
            listOf(
                DayEntry(19000, Flow.HEAVY, mapOf("mood" to listOf("calm", "tired"), "pain" to listOf("head")), "ok"),
                DayEntry(19001, null, emptyMap(), "a,\"b\"\nc"),
            ),
        )
        val lines = csv.split("\r\n")
        assertEquals("date,flow,tags,note", lines[0])
        assertEquals("2022-01-08,HEAVY,mood:calm;mood:tired;pain:head,ok", lines[1])
        assertEquals("2022-01-09,,,\"a,\"\"b\"\"\nc\"", lines[2])
        assertEquals("", lines[3])
    }
}
