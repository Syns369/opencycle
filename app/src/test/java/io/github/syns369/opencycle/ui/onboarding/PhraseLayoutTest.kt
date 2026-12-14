// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhraseLayoutTest {
    @Test
    fun everyLineIsInsideThePage() {
        val pages = listOf("A4" to (595 to 842), "Letter" to (612 to 792), "A6" to (298 to 420))
        for ((name, size) in pages) {
            val ys = phraseLayout(size.first, size.second, 7)
            assertEquals(name, 7, ys.size)
            assertTrue(name, ys.zipWithNext().all { (a, b) -> b > a })
            assertTrue(name, ys.first() > 0f)
            assertTrue(name, ys.last() <= size.second * 0.9f + 0.01f)
        }
    }
}
