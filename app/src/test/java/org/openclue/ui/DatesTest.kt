// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui

import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class DatesTest {
    private fun d(s: String) = LocalDate.parse(s)

    @Test fun historyLabelsWithoutYearInOneYear() {
        val starts = listOf(d("2026-03-01"), d("2026-11-20"))
        assertEquals(listOf("1 March", "20 November"), historyLabels(starts, Locale.ENGLISH))
    }

    @Test fun historyLabelsWithYearAcrossYears() {
        val starts = listOf(d("2025-12-05"), d("2026-01-03"))
        assertEquals(listOf("5 Dec 2025", "3 Jan 2026"), historyLabels(starts, Locale.ENGLISH))
    }

    @Test fun emptyHistory() = assertEquals(emptyList<String>(), historyLabels(emptyList(), Locale.ENGLISH))
}

class ShortDateTest {
    private val date = LocalDate.parse("2026-12-13")

    @Test fun frenchNumericDate() = assertEquals("13/12/2026", formatShortNumeric(date, Locale.FRANCE))

    @Test fun englishNumericDate() = assertEquals("12/13/2026", formatShortNumeric(date, Locale.US))

    @Test fun yearIsAlwaysFourDigits() {
        assertEquals("05/03/2026", formatShortNumeric(LocalDate.parse("2026-03-05"), Locale.FRANCE))
    }
}

class RangeEndsTest {
    @Test fun sameMonthDropsFirstMonth() = assertEquals(
        "23" to "27 décembre",
        rangeEnds(LocalDate.parse("2026-12-23"), LocalDate.parse("2026-12-27"), Locale.FRANCE),
    )

    @Test fun acrossMonthsKeepsBoth() = assertEquals(
        "28 December" to "2 January",
        rangeEnds(LocalDate.parse("2026-12-28"), LocalDate.parse("2027-01-02"), Locale.ENGLISH),
    )
}
