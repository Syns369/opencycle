// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.setup

import org.junit.Assert.assertEquals
import org.junit.Test

class SetupLayoutTest {
    @Test fun headerGeometryIsFixed() {
        assertEquals(56, SetupLayout.TOP_BAR_DP)
        assertEquals(72, SetupLayout.BADGE_DP)
        assertEquals(32, SetupLayout.PAGE_TOP_DP)
        assertEquals(24, SetupLayout.PAGE_SIDE_DP)
        assertEquals(20, SetupLayout.BADGE_TO_TITLE_DP)
        assertEquals(12, SetupLayout.TITLE_TO_BODY_DP)
    }

    @Test fun badgeTopIsTopBarPlusPageTop() = assertEquals(88, SetupLayout.BADGE_TOP_DP)

    @Test fun actionAreaHasRoomForBothButtonsOnEveryPage() =
        assertEquals(SetupLayout.PRIMARY_DP + SetupLayout.ACTION_GAP_DP + SetupLayout.SECONDARY_DP, SetupLayout.ACTIONS_DP)
}
