// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import io.github.syns369.opencycle.ui.AppIcons
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.predict.Cycle
import io.github.syns369.opencycle.core.predict.CycleStatus
import io.github.syns369.opencycle.core.stats.Alert
import io.github.syns369.opencycle.core.stats.CycleStats
import io.github.syns369.opencycle.core.stats.Phase
import io.github.syns369.opencycle.core.stats.PhaseSymptom
import io.github.syns369.opencycle.core.stats.RECENT_CYCLES
import io.github.syns369.opencycle.core.stats.statCycles
import io.github.syns369.opencycle.core.stats.symptomsByPhase
import io.github.syns369.opencycle.ui.log.categoryLabel
import io.github.syns369.opencycle.ui.log.optionLabel
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette
import io.github.syns369.opencycle.ui.theme.TitleFont

private fun Cycle.isExcluded() = status == CycleStatus.EXCLUDED || status == CycleStatus.FLAGGED

private const val TOP_SYMPTOMS = 5

internal class StatsData(val history: List<Cycle>, val completeCycles: Int, val symptoms: List<PhaseSymptom>)

internal fun statsData(entries: Collection<DayEntry>, today: LocalDate, confirmed: Set<LocalDate>): StatsData {
    val usable = statCycles(entries, confirmed)
    // One line per symptom: its most frequent phase; then the most frequent overall.
    val top = symptomsByPhase(entries, today, confirmed)
        .groupBy { it.tag to it.value }
        .map { (_, v) -> v.maxBy { it.frequency } }
        .sortedWith(compareByDescending<PhaseSymptom> { it.frequency }.thenByDescending { it.hits })
        .take(TOP_SYMPTOMS)
    // The bar chart shows the cycles behind the tiles (Stats.dc.html: the last 6).
    return StatsData(usable.takeLast(RECENT_CYCLES), usable.size, top)
}

/**
 * Bar height in dp for a cycle of [length] days: the mockup's (length − 20) × 9, scaled down when the
 * longest bar would not fit in [maxHeight]; never below 6 dp so a bar is always visible.
 */
internal fun barHeight(length: Int, longest: Int, maxHeight: Float): Float {
    val perDay = minOf(9f, maxHeight / (longest - 20).coerceAtLeast(1))
    return ((length - 20) * perDay).coerceIn(6f, maxHeight)
}

@Composable
internal fun Card(spacing: Dp, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Palette.Card, RoundedCornerShape(18.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) { content() }
}

@Composable
internal fun CardTitle(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)

@Composable
internal fun Small(text: String) = Text(text, color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 12.sp)

@Composable
internal fun Body(text: String) = Text(text, color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 14.sp, lineHeight = 21.sp)

/** White tile, 16 dp corners, 14/8 padding: 12 sp label over a 28 sp Bricolage value. */
@Composable
internal fun Tile(modifier: Modifier, label: Int, value: String) {
    Column(
        modifier.fillMaxHeight().background(Palette.Card, RoundedCornerShape(16.dp)).padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Text(stringResource(label), color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 12.sp, textAlign = TextAlign.Center)
        Text(value, color = Palette.Ink, fontFamily = TitleFont, fontWeight = FontWeight.Bold, fontSize = 28.sp, textAlign = TextAlign.Center, maxLines = 1)
    }
}

private val ChartHeight = 150.dp
/** Value line + month line + two 4 dp gaps above and below each bar. */
private val BarMax = 106f
private val MonthShort = DateTimeFormatter.ofPattern("MMM")

/** "Cycle length": one column per cycle, value on top, short month under it; median cycles solid, others at 75 %. */
@Composable
internal fun Durations(history: List<Cycle>, median: Int?) {
    if (history.isEmpty()) return
    val locale = Locale.getDefault()
    val included = history.filter { !it.isExcluded() }.mapNotNull { it.length }
    val longest = (included.maxOrNull() ?: history.maxOf { it.length ?: 0 })
    val description = history.joinToString(", ") { "${it.start.format(MonthShort.withLocale(locale))} ${it.length}" }
    Card(12.dp) {
        CardTitle(stringResource(R.string.stats_durations))
        Row(
            Modifier.fillMaxWidth().height(ChartHeight).semantics { contentDescription = description },
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            for (c in history) {
                val len = c.length ?: continue
                val excluded = c.isExcluded()
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(len.toString(), color = if (excluded) Palette.InkMuted else Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Bar(barHeight(len, longest, BarMax).dp, excluded, solid = len == median)
                    Text(
                        c.start.format(MonthShort.withLocale(locale)),
                        color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 11.sp, maxLines = 1,
                    )
                }
            }
        }
        if (median != null) Small(stringResource(R.string.stats_median_note, median))
        if (history.any { it.isExcluded() }) Small(stringResource(R.string.stats_history_note))
    }
}

@Composable
private fun Bar(height: Dp, hatched: Boolean, solid: Boolean) {
    val base = Modifier.fillMaxWidth().height(height)
        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
    if (!hatched) {
        Box(base.alpha(if (solid) 1f else 0.75f).background(Palette.Accent))
    } else {
        Box(
            base.background(Palette.Outline).drawWithContent {
                drawContent()
                val step = 6.dp.toPx()
                var y = -size.width
                while (y < size.height) {
                    drawLine(Palette.Card, Offset(0f, y + size.width), Offset(size.width, y), strokeWidth = 2.dp.toPx())
                    y += step
                }
            },
        )
    }
}

/** "Regularity" card with a Regular / Variable pill and two sentences. */
@Composable
internal fun Regularity(s: CycleStats) {
    // Needs at least 3 cycles to say anything about regularity.
    val spread = if (s.regularityCount < 3) null else s.spread12m
    Card(10.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CardTitle(stringResource(R.string.stats_tile_regularity), Modifier.weight(1f))
            if (spread != null) {
                val regular = spread <= REGULAR_SPREAD_DAYS
                Text(
                    stringResource(if (regular) R.string.stats_regular else R.string.stats_variable),
                    Modifier.background(if (regular) Palette.SavedBg else Palette.AccentTint, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    color = if (regular) Palette.RegularText else Palette.AccentDeep,
                    fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                )
            }
        }
        if (spread == null) {
            Body(stringResource(R.string.stats_symptoms_need))
        } else {
            Body(pluralStringResource(R.plurals.stats_spread_text, spread, spread))
            s.medianCld?.let { Body(pluralStringResource(R.plurals.stats_cld_text, it, it)) }
            Small(stringResource(R.string.stats_regularity_window))
        }
    }
}

/** "Symptoms by phase": a three-column table (40 / 40 / 20 %), 1 dp lines between rows. */
@Composable
internal fun Symptoms(data: StatsData) {
    Card(8.dp) {
        CardTitle(stringResource(R.string.stats_symptoms))
        when {
            data.completeCycles < 3 -> Body(stringResource(R.string.stats_symptoms_need))
            data.symptoms.isEmpty() -> Body(stringResource(R.string.stats_symptoms_none))
            else -> {
                Column {
                    TableRow(
                        { HeaderCell(stringResource(R.string.stats_col_symptom)) },
                        { HeaderCell(stringResource(R.string.stats_col_when)) },
                        { HeaderCell(stringResource(R.string.stats_col_frequency), TextAlign.End) },
                    )
                    for (s in data.symptoms) {
                        HorizontalDivider(thickness = 1.dp, color = Palette.Line)
                        SymptomRow(s)
                    }
                }
                Small(stringResource(R.string.stats_symptoms_note))
            }
        }
    }
}

@Composable
private fun TableRow(a: @Composable () -> Unit, b: @Composable () -> Unit, c: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        Box(Modifier.weight(0.34f).padding(horizontal = 4.dp, vertical = 10.dp)) { a() }
        Box(Modifier.weight(0.43f).padding(horizontal = 4.dp, vertical = 10.dp)) { b() }
        Box(Modifier.weight(0.23f).padding(horizontal = 4.dp, vertical = 10.dp), contentAlignment = Alignment.TopEnd) { c() }
    }
}

@Composable
private fun HeaderCell(text: String, align: TextAlign = TextAlign.Start) =
    Text(text, color = Palette.InkMuted, fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 12.sp, textAlign = align, maxLines = 1, softWrap = false)

@Composable
private fun SymptomRow(s: PhaseSymptom) {
    val phase = stringResource(
        when (s.phase) {
            Phase.PERIOD -> R.string.stats_phase_period
            Phase.MID -> R.string.stats_phase_mid
            Phase.PREMENSTRUAL -> R.string.stats_phase_premenstrual
        },
    )
    TableRow(
        {
            Column {
                Text(optionLabel(s.tag, s.value), color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Text(categoryLabel(s.tag), color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 12.sp)
            }
        },
        { Text(phase, color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 14.sp) },
        {
            Text(
                stringResource(R.string.stats_frequency, s.hits, s.loggedDays),
                color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, textAlign = TextAlign.End,
            )
        },
    )
}

/** Last card: "No alerts" with what was checked, or the list of things to look at. */
@Composable
internal fun AlertCard(alerts: Set<Alert>) {
    Card(4.dp) {
        if (alerts.isEmpty()) {
            // Mockup: 22 dp stroke-2 check circle (#4E6B5E), 12 dp before the text, nudged 1 dp down.
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Icon(AppIcons.CheckCircle, null, Modifier.padding(top = 1.dp).size(22.dp), tint = Palette.FertileDark)
                // Mockup: title and body are stacked blocks with no gap between them.
                Column {
                    Text(stringResource(R.string.stats_no_alert), color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(stringResource(R.string.stats_no_alert_body), color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 13.sp, lineHeight = 19.5.sp)
                }
            }
        } else {
            Text(stringResource(R.string.stats_alerts), color = Palette.AccentDeep, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            for (a in Alert.entries.filter { it in alerts }) {
                Text(
                    stringResource(
                        when (a) {
                            Alert.IRREGULAR -> R.string.stats_alert_irregular
                            Alert.FEW_PERIODS -> R.string.stats_alert_few_periods
                            Alert.PROLONGED -> R.string.stats_alert_prolonged
                            Alert.SPOTTING -> R.string.stats_alert_spotting
                        },
                    ),
                    color = Palette.Ink, fontFamily = BodyFont, fontSize = 13.sp, lineHeight = 19.5.sp,
                )
            }
            Text(stringResource(R.string.stats_alert_hint), color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 13.sp, lineHeight = 19.5.sp)
        }
    }
}
