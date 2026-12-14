// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.calendar

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import java.time.temporal.ChronoUnit
import io.github.syns369.opencycle.core.predict.cycleStarts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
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
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.predict.Prediction
import io.github.syns369.opencycle.ui.AppIcons
import io.github.syns369.opencycle.ui.AppViewModel
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette
import io.github.syns369.opencycle.ui.theme.TitleFont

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
    // The day shown in the card under the grid: today until another past day is tapped.
    var selectedEpoch by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val selected = LocalDate.ofEpochDay(selectedEpoch)
    val rows = weekRows(month, firstDay)
    val gridHeight by animateDpAsState(gridHeight(rows), label = "calendar-grid-height")

    Column(
        Modifier.fillMaxWidth().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MonthArrow(AppIcons.Back, stringResource(R.string.cal_prev_month), pager.currentPage > 0) {
                scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
            }
            Text(
                month.atDay(1).format(MonthLabel.withLocale(locale)).replaceFirstChar { it.titlecase(locale) },
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                color = Palette.Ink,
                fontFamily = TitleFont,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
            )
            MonthArrow(AppIcons.Forward, stringResource(R.string.cal_next_month), pager.currentPage < pager.pageCount - 1) {
                scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            }
        }
        WeekdayHeader(firstDay, locale)
        HorizontalPager(pager, Modifier.fillMaxWidth().height(gridHeight)) { page ->
            MonthGrid(
                anchor.plusMonths((page - PAST_PAGES).toLong()), firstDay, entries.values, prediction, today, selected,
            ) { selectedEpoch = it.toEpochDay() }
        }
        Legend((prediction as? Prediction.Forecast)?.provisional == true)
        val cycleDay = remember(entries, selected) {
            cycleStarts(entries.values).lastOrNull { !it.isAfter(selected) }
                ?.let { ChronoUnit.DAYS.between(it, selected).toInt() + 1 }
        }
        DayCard(
            selected, cycleDay, entries[selectedEpoch],
            onEdit = if (selected.isAfter(today)) null else ({ onLog(selectedEpoch) }),
        )
        Text(
            stringResource(R.string.home_disclaimer),
            color = Palette.InkMuted,
            fontFamily = BodyFont,
            fontSize = 12.sp,
        )
    }
}

/** 44 dp previous / next month button with a 20 dp chevron. */
@Composable
private fun MonthArrow(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, description, Modifier.size(20.dp), tint = if (enabled) Palette.Ink else Palette.Outline)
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
                fontSize = 12.sp,
            )
        }
    }
}

/** Only the weeks the month needs; the leading and trailing cells show the neighbouring months' days, greyed. */
@Composable
private fun MonthGrid(
    month: YearMonth,
    first: DayOfWeek,
    entries: Collection<DayEntry>,
    prediction: Prediction,
    today: LocalDate,
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
) {
    val states = remember(month, entries, prediction, today) {
        dayStates(month.minusMonths(1), entries, prediction, today) +
            dayStates(month, entries, prediction, today) +
            dayStates(month.plusMonths(1), entries, prediction, today)
    }
    val lead = leadingBlanks(month.atDay(1).dayOfWeek, first)
    val gridStart = month.atDay(1).minusDays(lead.toLong())
    Column(verticalArrangement = Arrangement.spacedBy(RowGap)) {
        for (row in 0 until weekRows(month, first)) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val day = gridStart.plusDays((row * 7 + col).toLong())
                    val outside = YearMonth.from(day) != month
                    DayCell(
                        day,
                        states[day],
                        outside,
                        selected = !outside && day == selected,
                        modifier = Modifier.weight(1f),
                        onClick = if (!outside && day <= today) ({ onSelect(day) }) else null,
                    )
                }
            }
        }
    }
}
