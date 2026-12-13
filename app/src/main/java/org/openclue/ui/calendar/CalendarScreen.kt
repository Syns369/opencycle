// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import kotlinx.coroutines.launch
import org.openclue.R
import org.openclue.core.model.DayEntry
import org.openclue.core.predict.Prediction
import org.openclue.ui.AppIcons
import org.openclue.ui.AppViewModel
import org.openclue.ui.theme.BodyFont
import org.openclue.ui.theme.Palette
import org.openclue.ui.theme.TitleFont

/** Months go back without limit (100 years) and 3 months ahead. */
private const val PAST_PAGES = 1200
private const val FUTURE_MONTHS = 3
private val MonthLabel = DateTimeFormatter.ofPattern("LLLL yyyy")

@Composable
fun CalendarScreen(vm: AppViewModel, onLog: (Long) -> Unit) {
    val entries by vm.entries.collectAsState()
    val prediction by vm.prediction.collectAsState()
    val today by vm.today.collectAsState()
    val locale = Locale.getDefault()
    val firstDay = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    // The pager is anchored on the month of first composition, so it does not jump at midnight.
    val anchor = remember { YearMonth.from(today) }
    val pager = rememberPagerState(initialPage = PAST_PAGES, pageCount = { PAST_PAGES + FUTURE_MONTHS + 1 })
    val scope = rememberCoroutineScope()
    val month = anchor.plusMonths((pager.currentPage - PAST_PAGES).toLong())

    Column(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                enabled = pager.currentPage > 0,
            ) { Icon(AppIcons.Back, stringResource(R.string.cal_prev_month), tint = Palette.Ink) }
            Text(
                month.atDay(1).format(MonthLabel.withLocale(locale)).replaceFirstChar { it.titlecase(locale) },
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                color = Palette.Ink,
                fontFamily = TitleFont,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
            )
            IconButton(
                onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                enabled = pager.currentPage < pager.pageCount - 1,
            ) { Icon(AppIcons.Forward, stringResource(R.string.cal_next_month), tint = Palette.Ink) }
        }
        WeekdayHeader(firstDay, locale)
        HorizontalPager(pager, Modifier.fillMaxWidth().height(MonthGridHeight)) { page ->
            MonthGrid(
                anchor.plusMonths((page - PAST_PAGES).toLong()), firstDay, entries.values, prediction, today, onLog,
            )
        }
        Legend((prediction as? Prediction.Forecast)?.provisional == true)
        Text(
            stringResource(R.string.home_disclaimer),
            color = Palette.InkMuted,
            fontFamily = BodyFont,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun WeekdayHeader(first: DayOfWeek, locale: Locale) {
    Row(Modifier.fillMaxWidth()) {
        for (i in 0 until 7) {
            Text(
                first.plus(i.toLong()).getDisplayName(TextStyle.NARROW, locale),
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                color = Palette.InkMuted,
                fontFamily = BodyFont,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    first: DayOfWeek,
    entries: Collection<DayEntry>,
    prediction: Prediction,
    today: LocalDate,
    onLog: (Long) -> Unit,
) {
    val states = remember(month, entries, prediction, today) { dayStates(month, entries, prediction, today) }
    val lead = leadingBlanks(month.atDay(1).dayOfWeek, first)
    Column(verticalArrangement = Arrangement.spacedBy(RowGap)) {
        for (row in 0 until 6) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val n = row * 7 + col - lead + 1
                    val day = if (n in 1..month.lengthOfMonth()) month.atDay(n) else null
                    DayCell(
                        day,
                        day?.let { states[it] },
                        Modifier.weight(1f),
                        onClick = if (day != null && day <= today) ({ onLog(day.toEpochDay()) }) else null,
                    )
                }
            }
        }
    }
}
