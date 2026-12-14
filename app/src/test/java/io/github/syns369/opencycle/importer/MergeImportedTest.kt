// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow

class MergeImportedTest {
    @Test
    fun noStoredEntryTakesImported() {
        val i = DayEntry(1, Flow.LIGHT, mapOf("pain" to listOf("leg")), "n")
        assertSame(i, mergeImported(null, i))
    }

    @Test
    fun storedFlowWinsElseImported() {
        assertEquals(Flow.HEAVY, mergeImported(DayEntry(1, Flow.HEAVY), DayEntry(1, Flow.LIGHT)).flow)
        assertEquals(Flow.LIGHT, mergeImported(DayEntry(1), DayEntry(1, Flow.LIGHT)).flow)
        assertEquals(Flow.NONE, mergeImported(DayEntry(1, Flow.NONE), DayEntry(1, Flow.LIGHT)).flow)
    }

    @Test
    fun tagsAreUnionedPerCategory() {
        val m = mergeImported(
            DayEntry(1, tags = mapOf("pain" to listOf("leg", "joint"), "skin" to listOf("ok"))),
            DayEntry(1, tags = mapOf("pain" to listOf("joint", "headache"), "mood" to listOf("sad"))),
        )
        assertEquals(
            mapOf("pain" to listOf("leg", "joint", "headache"), "skin" to listOf("ok"), "mood" to listOf("sad")),
            m.tags,
        )
    }

    @Test
    fun noteIsAppendedOnceOnNewLine() {
        val a = mergeImported(DayEntry(1, note = "mine"), DayEntry(1, note = "Weight: 60 kg"))
        assertEquals("mine\nWeight: 60 kg", a.note)
        assertEquals(a, mergeImported(a, DayEntry(1, note = "Weight: 60 kg")))
        assertEquals("x", mergeImported(DayEntry(1, note = "x"), DayEntry(1)).note)
        assertEquals("y", mergeImported(DayEntry(1), DayEntry(1, note = "y")).note)
        // partially present multi-line note: only the missing line is added
        assertEquals("a\nb", mergeImported(DayEntry(1, note = "a"), DayEntry(1, note = "a\nb")).note)
    }

    @Test
    fun optionMapsMergeWithoutDuplicates() {
        assertEquals(
            mapOf("mind" to listOf("calm", "focus"), "x" to listOf("y")),
            mergeOptionMaps(mapOf("mind" to listOf("calm")), mapOf("mind" to listOf("calm", "focus"), "x" to listOf("y"))),
        )
    }
}
