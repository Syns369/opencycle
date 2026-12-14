// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class LogEditTest {
    @Test
    fun editOnMissingEntryCreatesIt() {
        assertEquals(DayEntry(5, flow = Flow.LIGHT), applyEdit(null, 5, LogEdit.SetFlow(Flow.LIGHT)))
        assertEquals(DayEntry(5, note = "x"), applyEdit(null, 5, LogEdit.SetNote("x")))
        assertEquals(DayEntry(5, tags = mapOf("mood" to listOf("sad"))), applyEdit(null, 5, LogEdit.ToggleTag("mood", "sad")))
    }

    @Test
    fun tagToggleKeepsOtherFields() {
        val e = DayEntry(5, Flow.HEAVY, mapOf("mood" to listOf("sad"), "pain" to listOf("headache")), "note")
        val on = applyEdit(e, 5, LogEdit.ToggleTag("mood", "happy"))
        assertEquals(listOf("sad", "happy"), on.tags["mood"])
        assertEquals(Flow.HEAVY, on.flow)
        assertEquals("note", on.note)
        assertEquals(listOf("headache"), on.tags["pain"])
        val off = applyEdit(on, 5, LogEdit.ToggleTag("pain", "headache"))
        assertEquals(setOf("mood"), off.tags.keys)
    }

    @Test
    fun noteEditKeepsTagsAndFlow() {
        val e = DayEntry(5, Flow.LIGHT, mapOf("mood" to listOf("sad")), "old")
        assertEquals(e.copy(note = "new"), applyEdit(e, 5, LogEdit.SetNote("new")))
    }
}
