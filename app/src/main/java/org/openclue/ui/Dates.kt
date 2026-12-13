// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui

import java.time.LocalDate
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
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

/**
 * Labels for the history bars: "23 December" while every start is in one year,
 * "23 Dec 2025" for all of them once the cycles span more than one year.
 */
fun historyLabels(starts: List<LocalDate>, locale: Locale = Locale.getDefault()): List<String> {
    if (starts.map { it.year }.distinct().size <= 1) return starts.map { formatDayMonth(it, locale) }
    val f = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
    return starts.map { it.format(f) }
}

/** "Saturday 12 December" / "Samedi 12 décembre", no year, first letter capitalised. */
fun formatWeekdayDayMonth(date: LocalDate, locale: Locale = Locale.getDefault()): String =
    date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale)).replaceFirstChar { it.titlecase(locale) }

/** Numeric short date with a 4-digit year, localized: "13/12/2026" (fr), "12/13/2026" (en-US). */
fun formatShortNumeric(date: LocalDate, locale: Locale = Locale.getDefault()): String {
    val pattern = DateTimeFormatterBuilder.getLocalizedDateTimePattern(FormatStyle.SHORT, null, IsoChronology.INSTANCE, locale)
    return date.format(DateTimeFormatter.ofPattern(pattern.replace(Regex("y+"), "yyyy"), locale))
}

/**
 * The two ends of a date range for a sentence like "between 23 and 27 December": the first end drops its
 * month when both ends fall in the same month and year ("23", "27 décembre"), otherwise both keep it.
 */
fun rangeEnds(start: LocalDate, end: LocalDate, locale: Locale = Locale.getDefault()): Pair<String, String> {
    val sameMonth = start.year == end.year && start.month == end.month
    val first = if (sameMonth) start.dayOfMonth.toString() else formatDayMonth(start, locale)
    return first to formatDayMonth(end, locale)
}
