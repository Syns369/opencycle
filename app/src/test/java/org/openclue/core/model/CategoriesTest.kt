// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.core.model

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoriesTest {
    private fun names(path: String): Set<String> =
        Regex("""<string name="([^"]+)"""").findAll(File(path).readText()).map { it.groupValues[1] }.toSet()

    private val en = names("src/main/res/values/strings.xml")
    private val fr = names("src/main/res/values-fr/strings.xml")

    @Test
    fun defaultCategoryIdsAreUniqueAndHaveStrings() {
        val ids = defaultCategories.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(listOf("pain", "mood", "energy", "sleep", "skin", "libido", "discharge"), ids)
        for (c in defaultCategories) {
            assertEquals("duplicate options in ${c.id}", c.options.size, c.options.toSet().size)
            for (key in listOf(categoryStringKey(c.id)) + c.options.map { optionStringKey(c.id, it) }) {
                assertTrue("$key missing in EN", key in en)
                assertTrue("$key missing in FR", key in fr)
            }
        }
    }

    @Test
    fun staticLabelTableCoversEveryCategoryAndOption() {
        for (c in defaultCategories) {
            assertTrue("no label for ${c.id}", c.id in org.openclue.ui.log.categoryLabels)
            for (o in c.options) assertTrue("no label for ${c.id}/$o", (c.id to o) in org.openclue.ui.log.optionLabels)
        }
    }
}
