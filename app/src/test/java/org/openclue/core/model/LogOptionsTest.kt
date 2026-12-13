// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import org.openclue.data.Settings
import org.openclue.data.isClueCategory
import org.openclue.data.legacyClueCategories
import org.openclue.data.settingsFromBytes

class LogOptionsTest {
    private val all = listOf("period_cramps", "headache", "leg", "joint")
    private val clue = setOf("leg", "joint")

    @Test fun shownKeepsAll() = assertEquals(all, visibleOptions(all, clue, emptyList(), showClue = true))

    @Test fun hiddenDropsClueOptions() =
        assertEquals(listOf("period_cramps", "headache"), visibleOptions(all, clue, emptyList(), showClue = false))

    @Test fun hiddenButSelectedStaysInPlace() =
        assertEquals(listOf("period_cramps", "headache", "joint"), visibleOptions(all, clue, listOf("joint", "headache"), showClue = false))

    @Test fun wholeClueCategoryHiddenIsEmpty() =
        assertEquals(emptyList<String>(), visibleOptions(listOf("bloated", "gassy"), setOf("bloated", "gassy"), emptyList(), showClue = false))

    @Test fun clueCategoryRecognition() {
        val s = Settings(clueCategories = setOf("digestion"), customCategories = mapOf("digestion" to listOf("bloated"), "Hydration" to listOf("ok")))
        assertEquals(true, isClueCategory("digestion", s))
        assertEquals(false, isClueCategory("Hydration", s))
        // Imports made before clueCategories existed: known Clue keys count.
        assertEquals(true, isClueCategory("digestion", Settings()))
        assertEquals(true, isClueCategory("mind", Settings()))
        // Once recorded, only recorded keys count: a user's own "Hair" stays visible.
        assertEquals(false, isClueCategory("Hair", s))
    }

    @Test fun legacyClueCategoriesOnlyBeforeFirstRecord() {
        val old = Settings(customCategories = mapOf("digestion" to listOf("bloated"), "Hydration" to listOf("ok")))
        assertEquals(setOf("digestion"), legacyClueCategories(old))
        assertEquals(emptySet<String>(), legacyClueCategories(old.copy(clueCategories = setOf("mind"))))
    }

    @Test fun oldSettingsShowClueOptions() {
        assertEquals(true, Settings().clueOptionsShown)
        assertEquals(true, settingsFromBytes("""{"phraseSaved":true}""".toByteArray()).clueOptionsShown)
    }
}
