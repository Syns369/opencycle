// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.core.stats.HistoryStats
import io.github.syns369.opencycle.core.stats.Phase
import io.github.syns369.opencycle.core.stats.Trend
import io.github.syns369.opencycle.core.stats.YearStats
import io.github.syns369.opencycle.ui.log.categoryLabel
import io.github.syns369.opencycle.ui.log.optionLabel
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette

/** Up to this many years share the card width (Historique.dc.html: a 9-column grid); more scroll sideways. */
private const val FIT_YEARS = 9
private val ScrollColumn = 30.dp
private val ColumnGap = 6.dp

/** Mockup scale: (days − 22) × 9 dp over a 126 dp column, so 22..36 days fill it. */
private const val SCALE_LOW = 22
private const val SCALE_HIGH = 36
private val CycleColumn = 126.dp

/** Mockup: bar height = days × 8 dp, within the 92 dp chart minus the value and year lines. */
private const val PERIOD_DP_PER_DAY = 8f
private const val PERIOD_MAX_DP = 52f

private fun yearLabel(year: Int) = "'" + (year % 100).toString().padStart(2, '0')

/**
 * One column per year, oldest first. Up to [FIT_YEARS] years share the width; beyond, fixed-width columns scroll
 * horizontally and start scrolled to the newest year at the right edge.
 */
@Composable
private fun YearColumns(years: List<YearStats>, height: Dp, description: String, column: @Composable (YearStats, Modifier) -> Unit) {
    val base = Modifier.fillMaxWidth().height(height).semantics { contentDescription = description }
    val content: @Composable RowScope.(Boolean) -> Unit = { fit ->
        for (y in years) column(y, if (fit) Modifier.weight(1f) else Modifier.width(ScrollColumn))
    }
    if (years.size <= FIT_YEARS) {
        Row(base, horizontalArrangement = Arrangement.spacedBy(ColumnGap), verticalAlignment = Alignment.Bottom) { content(true) }
    } else {
        val scroll = rememberScrollState()
        LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
        Row(base.horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(ColumnGap), verticalAlignment = Alignment.Bottom) { content(false) }
    }
}

@Composable
private fun ValueText(v: Int) = Text(v.toString(), color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)

@Composable
private fun YearText(year: Int) = Text(yearLabel(year), color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 11.sp, maxLines = 1)

@Composable
private fun yearValues(years: List<YearStats>, value: (YearStats) -> Int?): String =
    years.mapNotNull { y -> value(y)?.let { stringResource(R.string.history_year_value, y.year, it) } }.joinToString(", ")

/** "Cycle length, year by year": the median as a dot at its height over a thin shortest–longest bar. */
@Composable
internal fun CycleChart(h: HistoryStats) {
    val years = h.years
    val low = minOf(SCALE_LOW, years.minOf { it.shortest } - 1)
    val high = maxOf(SCALE_HIGH, years.maxOf { it.longest } + 1)
    val perDay = CycleColumn.value / (high - low)
    fun y(days: Int) = (days - low) * perDay
    Card(12.dp) {
        CardTitle(stringResource(R.string.history_cycle_chart))
        YearColumns(years, 170.dp, stringResource(R.string.history_cycle_desc, yearValues(years) { it.medianCycle })) { yr, mod ->
            Column(mod, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ValueText(yr.medianCycle)
                Box(Modifier.fillMaxWidth().height(CycleColumn)) {
                    Box(
                        Modifier.align(Alignment.BottomCenter).padding(bottom = y(yr.shortest).dp)
                            .size(width = 3.dp, height = (y(yr.longest) - y(yr.shortest)).dp)
                            .background(Palette.RangeBar, RoundedCornerShape(2.dp)),
                    )
                    Box(
                        Modifier.align(Alignment.BottomCenter).padding(bottom = (y(yr.medianCycle) - 6f).coerceAtLeast(0f).dp)
                            .size(12.dp).background(Palette.Accent, CircleShape),
                    )
                }
                YearText(yr.year)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendItem(stringResource(R.string.history_legend_median)) { Box(Modifier.size(10.dp).background(Palette.Accent, CircleShape)) }
            LegendItem(stringResource(R.string.history_legend_range)) {
                Box(Modifier.size(width = 3.dp, height = 12.dp).background(Palette.RangeBar, RoundedCornerShape(2.dp)))
            }
        }
        h.trend?.let { t ->
            val n = kotlin.math.abs(t.diff)
            Body(
                when (t.direction) {
                    Trend.SHORTER -> pluralStringResource(R.plurals.history_trend_shorter, n, n, t.fromYear)
                    Trend.LONGER -> pluralStringResource(R.plurals.history_trend_longer, n, n, t.fromYear)
                    Trend.STABLE -> stringResource(R.string.history_trend_stable, t.fromYear)
                },
            )
        }
    }
}

@Composable
private fun LegendItem(text: String, mark: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        mark()
        Small(text)
    }
}

/** "Period length, year by year": one bar per year (8 dp a day, scaled down if needed), 80 % opacity. */
@Composable
internal fun PeriodChart(years: List<YearStats>) {
    val longest = years.maxOf { it.medianPeriod ?: 0 }.coerceAtLeast(1)
    val perDay = minOf(PERIOD_DP_PER_DAY, PERIOD_MAX_DP / longest)
    Card(12.dp) {
        CardTitle(stringResource(R.string.history_period_chart))
        YearColumns(years, 92.dp, stringResource(R.string.history_period_desc, yearValues(years) { it.medianPeriod })) { yr, mod ->
            Column(mod, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val v = yr.medianPeriod
                if (v != null) {
                    ValueText(v)
                    Box(
                        Modifier.fillMaxWidth().height((v * perDay).dp).alpha(0.8f)
                            .background(Palette.PeriodBar, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp)),
                    )
                }
                YearText(yr.year)
            }
        }
    }
}

/** "Regularity, year by year": newest year first; years with a single cycle have no gap and are left out. */
@Composable
internal fun YearRegularity(years: List<YearStats>) {
    val rows = years.filter { it.gap != null }.reversed()
    if (rows.isEmpty()) return
    Card(10.dp) {
        CardTitle(stringResource(R.string.history_regularity))
        Column {
            for (yr in rows) {
                val gap = yr.gap!!
                val regular = yr.regular == true
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(yr.year.toString(), Modifier.weight(1f), color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    Text(pluralStringResource(R.plurals.history_gap, gap, gap), color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 14.sp)
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        Text(
                            stringResource(if (regular) R.string.stats_regular else R.string.stats_variable),
                            Modifier.background(if (regular) Palette.SavedBg else Palette.AccentTint, RoundedCornerShape(12.dp))
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                            color = if (regular) Palette.RegularText else Palette.AccentDeep,
                            fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
                        )
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = Palette.Line)
            }
        }
        Small(stringResource(R.string.history_regularity_note))
    }
}

/** "What comes back most": up to 3 lines "Cramps during your period, in 8 cycles out of 10." */
@Composable
internal fun Recurring(h: HistoryStats) {
    if (h.cycleCount < 3) return
    Card(8.dp) {
        CardTitle(stringResource(R.string.history_recurring))
        if (h.recurring.isEmpty()) {
            Body(stringResource(R.string.history_recurring_none))
        } else {
            val lines = h.recurring.map { r ->
                val (n, of) = r.display()
                val wh = stringResource(
                    when (r.phase) {
                        Phase.PERIOD -> R.string.history_when_period
                        Phase.MID -> R.string.history_when_mid
                        Phase.PREMENSTRUAL -> R.string.history_when_premenstrual
                    },
                )
                pluralStringResource(
                    R.plurals.history_recurring_line, n,
                    stringResource(R.string.history_symptom, categoryLabel(r.tag), optionLabel(r.tag, r.value).lowercase()),
                    wh, n, of,
                )
            }
            Text(lines.joinToString("\n"), color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 14.sp, lineHeight = 22.4.sp)
        }
        Small(stringResource(R.string.history_recurring_note))
    }
}
