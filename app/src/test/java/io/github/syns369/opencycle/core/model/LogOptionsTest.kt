// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import io.github.syns369.opencycle.data.Settings
import io.github.syns369.opencycle.data.clueOptionsOf
import io.github.syns369.opencycle.data.withImportedClue
import io.github.syns369.opencycle.data.settingsFromBytes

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

    @Test fun legacyImportRecognisedOnlyWhenAllOptionsAreClue() {
        val old = Settings(customCategories = mapOf("mind" to listOf("calm", "brain fog"), "Hair" to listOf("shiny"), "Hydration" to listOf("ok")))
        assertEquals(setOf("calm", "brain fog"), clueOptionsOf("mind", old))
        assertEquals(emptySet<String>(), clueOptionsOf("Hair", old))
        assertEquals(emptySet<String>(), clueOptionsOf("Hydration", old))
    }

    @Test fun userCategoryBeforeImportNeverHidden() {
        val s = Settings(customCategories = mapOf("Hair" to listOf("shiny")))
        val after = withImportedClue(s, mapOf("digestion" to listOf("bloated")), emptyMap(), showClueOptions = false)
        assertEquals(emptySet<String>(), clueOptionsOf("Hair", after))
        assertEquals(setOf("bloated"), clueOptionsOf("digestion", after))
    }

    @Test fun clueMergedIntoUserCategoryHidesOnlyClueOptions() {
        val s = Settings(customCategories = mapOf("Mind" to listOf("calm", "yoga time")))
        val after = withImportedClue(s, mapOf("Mind" to listOf("calm", "brain fog")), emptyMap(), showClueOptions = false)
        assertEquals(listOf("calm", "yoga time", "brain fog"), after.customCategories["Mind"])
        assertEquals(setOf("brain fog"), clueOptionsOf("Mind", after))
    }

    @Test fun legacyRecordKeptByNextImport() {
        val old = Settings(customCategories = mapOf("mind" to listOf("calm", "brain fog")))
        val after = withImportedClue(old, mapOf("digestion" to listOf("bloated")), emptyMap(), showClueOptions = true)
        assertEquals(setOf("calm", "brain fog"), clueOptionsOf("mind", after))
    }

    @Test fun reimportDoesNotTurnClueOptionsIntoUserOptions() {
        val first = withImportedClue(Settings(), mapOf("digestion" to listOf("bloated")), emptyMap(), showClueOptions = false)
        val second = withImportedClue(first, mapOf("digestion" to listOf("bloated", "gassy")), emptyMap(), showClueOptions = false)
        assertEquals(setOf("bloated", "gassy"), clueOptionsOf("digestion", second))
    }

    @Test fun importWithoutQuestionKeepsTheSwitch() {
        val hidden = Settings(clueOptionsShown = false)
        assertEquals(false, withImportedClue(hidden, emptyMap(), emptyMap(), showClueOptions = null).clueOptionsShown)
        assertEquals(true, withImportedClue(hidden, emptyMap(), emptyMap(), showClueOptions = true).clueOptionsShown)
    }

    @Test fun oldSettingsShowClueOptions() {
        assertEquals(true, Settings().clueOptionsShown)
        assertEquals(true, settingsFromBytes("""{"phraseSaved":true}""".toByteArray()).clueOptionsShown)
    }
}
