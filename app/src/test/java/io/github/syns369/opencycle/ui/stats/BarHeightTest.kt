// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.stats

import org.junit.Assert.assertEquals
import org.junit.Test

class BarHeightTest {
    @Test fun mockupScaleWhenItFits() = assertEquals(81f, barHeight(29, 31, 106f), 0.01f)

    @Test fun scaledDownForLongCycles() = assertEquals(106f, barHeight(40, 40, 106f), 0.01f)

    @Test fun shortCycleStaysVisible() = assertEquals(6f, barHeight(19, 31, 106f), 0.01f)
}
