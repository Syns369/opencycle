// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {
    @Test fun emptyMeansThePhoneLanguage() = assertEquals(AppLanguage.SYSTEM, languageFromTags(""))

    @Test fun regionsMapToTheirLanguage() {
        assertEquals(AppLanguage.FR, languageFromTags("fr-FR"))
        assertEquals(AppLanguage.FR, languageFromTags("fr"))
        assertEquals(AppLanguage.EN, languageFromTags("en-GB,fr"))
    }

    @Test fun unsupportedFallsBackToThePhone() = assertEquals(AppLanguage.SYSTEM, languageFromTags("de-DE"))

    @Test fun tagsRoundTrip() {
        for (l in AppLanguage.entries) assertEquals(l, languageFromTags(l.tag))
    }
}
