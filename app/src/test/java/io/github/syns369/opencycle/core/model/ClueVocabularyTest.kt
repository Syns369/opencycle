// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.model

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.syns369.opencycle.ui.log.clueCategoryLabels
import io.github.syns369.opencycle.ui.log.clueOptionLabels

class ClueVocabularyTest {
    private fun names(path: String): Set<String> =
        Regex("""<string name="([^"]+)"""").findAll(File(path).readText()).map { it.groupValues[1] }.toSet()

    @Test
    fun everyClueIdHasALabel() {
        for ((cat, opts) in clueVocabulary) for (o in opts) assertTrue("no label for $cat/$o", (cat to o) in clueOptionLabels)
        for (cat in clueCategoryIds) assertTrue("no label for $cat", cat in clueCategoryLabels)
    }

    @Test
    fun clueCategoryIdsExcludeDefaults() {
        val defaults = defaultCategories.map { it.id }.toSet()
        assertTrue((clueCategoryIds intersect defaults).isEmpty())
        assertEquals(clueVocabulary.keys - defaults, clueCategoryIds)
    }

    @Test
    fun clueStringsExistInBothLanguages() {
        val en = names("src/main/res/values/strings_clue.xml")
        val fr = names("src/main/res/values-fr/strings_clue.xml")
        assertEquals(en, fr)
        for ((cat, opts) in clueVocabulary) for (o in opts) assertTrue("clue_opt_${cat}_$o", "clue_opt_${cat}_$o" in en)
        for (cat in clueCategoryIds) assertTrue("clue_cat_$cat", "clue_cat_$cat" in en)
    }

    @Test
    fun normIdOfStoredLabels() {
        assertEquals("brain_fog", normId("brain fog"))
        assertEquals("mind", normId(" Mind "))
        assertEquals("egg_white", normId("egg_white"))
    }
}
