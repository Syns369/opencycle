// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {
    @Test fun systemFollowsThePhone() {
        assertEquals(true, isDark(ThemeMode.SYSTEM, systemDark = true))
        assertEquals(false, isDark(ThemeMode.SYSTEM, systemDark = false))
    }

    @Test fun lightAndDarkOverrideThePhone() {
        assertEquals(false, isDark(ThemeMode.LIGHT, systemDark = true))
        assertEquals(true, isDark(ThemeMode.DARK, systemDark = false))
    }

    @Test fun oldSettingsFollowThePhone() {
        assertEquals(ThemeMode.SYSTEM, settingsFromBytes("""{"phraseSaved":true}""".toByteArray()).themeMode)
        assertEquals(ThemeMode.DARK, settingsFromBytes(settingsToBytes(Settings(themeMode = ThemeMode.DARK))).themeMode)
    }
}
