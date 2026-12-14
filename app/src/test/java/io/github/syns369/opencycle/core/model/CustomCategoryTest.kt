// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CustomCategoryTest {
    private fun check(name: String, opts: String, existing: Set<String> = emptySet()) =
        validateCustomCategory(name, opts, existing)

    @Test fun okTrimsAndSplits() =
        assertEquals(CategoryCheck.Ok("Hydration", listOf("low", "high")), check("  Hydration ", " low , high ,, "))

    @Test fun duplicateOptionsRemovedCaseInsensitive() =
        assertEquals(CategoryCheck.Ok("X", listOf("a", "b")), check("X", "a, A, b"))

    @Test fun displayNameOfIds() {
        assertEquals("Sex life", displayName("sex_life"))
        assertEquals("Unknown ache", displayName("unknown_ache"))
        assertEquals("Hydration", displayName("Hydration"))
        assertEquals("École", displayName("école"))
        assertEquals("", displayName(""))
    }

    @Test fun blankName() = assertEquals(CategoryCheck.Error.BLANK_NAME, check("   ", "a"))

    @Test fun noOptions() = assertEquals(CategoryCheck.Error.NO_OPTIONS, check("X", " , "))

    @Test fun defaultIdRefusedCaseInsensitive() {
        assertEquals(CategoryCheck.Error.NAME_TAKEN, check("pain", "a"))
        assertEquals(CategoryCheck.Error.NAME_TAKEN, check("MOOD", "a"))
    }

    @Test fun existingCustomRefusedCaseInsensitive() =
        assertEquals(CategoryCheck.Error.NAME_TAKEN, check("hydration", "a", setOf("Hydration")))
}
