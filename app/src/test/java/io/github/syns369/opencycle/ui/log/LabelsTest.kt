// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import io.github.syns369.opencycle.R

class LabelsTest {
    @Test fun categoryResFindsBuiltInAndClue() {
        assertEquals(R.string.cat_pain, categoryLabelRes("pain"))
        assertEquals(R.string.clue_cat_digestion, categoryLabelRes("Digestion"))
        assertNull(categoryLabelRes("my_own"))
    }

    @Test fun optionResFindsBuiltInAndClue() {
        assertEquals(R.string.opt_pain_period_cramps, optionLabelRes("pain", "period_cramps"))
        assertEquals(R.string.clue_opt_pain_leg, optionLabelRes("pain", "leg"))
        assertNull(optionLabelRes("my_own", "thing"))
    }
}
