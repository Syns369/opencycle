// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** "23 December" / "23 décembre", following the current locale. */
fun formatDayMonth(date: LocalDate, locale: Locale = Locale.getDefault()): String =
    date.format(DateTimeFormatter.ofPattern("d MMMM", locale))

/** "23 December 2026" style, localized. */
fun formatLong(date: LocalDate, locale: Locale = Locale.getDefault()): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))

/** "Saturday 12 December 2026" style, localized. */
fun formatFull(date: LocalDate, locale: Locale = Locale.getDefault()): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
