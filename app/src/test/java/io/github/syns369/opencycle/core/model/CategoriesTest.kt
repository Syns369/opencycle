// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.model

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
    fun defaultOptionsMatchTheDesign() {
        val expected = mapOf(
            "pain" to listOf("period_cramps", "headache", "lower_back", "breast_tenderness", "belly"),
            "mood" to listOf("happy", "calm", "sensitive", "irritable", "sad", "anxious"),
            "energy" to listOf("low", "normal", "high"),
            "sleep" to listOf("bad", "ok", "good"),
            "skin" to listOf("clear", "acne", "dry", "oily"),
            "libido" to listOf("low", "normal", "high"),
            "discharge" to listOf("dry", "sticky", "creamy", "egg_white"),
        )
        assertEquals(expected, defaultCategories.associate { it.id to it.options })
    }

    @Test
    fun noUnusedOptionStrings() {
        val used = defaultCategories.flatMap { c -> c.options.map { optionStringKey(c.id, it) } }.toSet()
        for (set in listOf(en, fr)) {
            val stray = set.filter { it.startsWith("opt_") && it !in used }
            assertTrue("unused option strings: $stray", stray.isEmpty())
        }
    }

    @Test
    fun staticLabelTableCoversEveryCategoryAndOption() {
        for (c in defaultCategories) {
            assertTrue("no label for ${c.id}", c.id in io.github.syns369.opencycle.ui.log.categoryLabels)
            for (o in c.options) assertTrue("no label for ${c.id}/$o", (c.id to o) in io.github.syns369.opencycle.ui.log.optionLabels)
        }
    }
}
