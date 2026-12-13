// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import org.openclue.R
import org.openclue.core.model.DayEntry
import org.openclue.core.predict.Cycle
import org.openclue.core.predict.CycleStatus
import org.openclue.core.predict.cycleStarts
import org.openclue.core.predict.cycles
import org.openclue.core.stats.Alert
import org.openclue.core.stats.Phase
import org.openclue.core.stats.PhaseSymptom
import org.openclue.core.stats.symptomsByPhase
import org.openclue.ui.historyLabels
import org.openclue.ui.log.categoryLabel
import org.openclue.ui.log.optionLabel
import org.openclue.ui.theme.BodyFont
import org.openclue.ui.theme.Palette
import org.openclue.ui.theme.TitleFont

private fun Cycle.isExcluded() = status == CycleStatus.EXCLUDED || status == CycleStatus.FLAGGED

private const val HISTORY_CYCLES = 12
private const val TOP_SYMPTOMS = 8

internal class StatsData(val history: List<Cycle>, val completeCycles: Int, val symptoms: List<PhaseSymptom>)

internal fun statsData(entries: Collection<DayEntry>, today: LocalDate, confirmed: Set<LocalDate>): StatsData {
    val complete = cycles(cycleStarts(entries), confirmed).filter { it.length != null }
    val usable = complete.count { it.status == CycleStatus.OK || it.status == CycleStatus.CONFIRMED }
    // One line per symptom: its most frequent phase; then the 8 most frequent overall.
    val top = symptomsByPhase(entries, today, confirmed)
        .groupBy { it.tag to it.value }
        .map { (_, v) -> v.maxBy { it.frequency } }
        .sortedWith(compareByDescending<PhaseSymptom> { it.frequency }.thenByDescending { it.hits })
        .take(TOP_SYMPTOMS)
    return StatsData(complete.takeLast(HISTORY_CYCLES), usable, top)
}

@Composable
internal fun ScreenTitle(res: Int) =
    Text(stringResource(res), color = Palette.Ink, fontFamily = TitleFont, fontWeight = FontWeight.Bold, fontSize = 26.sp)

@Composable
internal fun SectionTitle(res: Int) =
    Text(stringResource(res), color = Palette.Ink, fontFamily = TitleFont, fontWeight = FontWeight.Bold, fontSize = 18.sp)

@Composable
internal fun Tile(modifier: Modifier, label: Int, value: String, sub: String? = null, small: String? = null) {
    Column(
        modifier.fillMaxHeight().background(Palette.Card, RoundedCornerShape(16.dp)).border(1.dp, Palette.Line, RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Text(stringResource(label), color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 12.sp, textAlign = TextAlign.Center)
        Text(value, color = Palette.Ink, fontFamily = TitleFont, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center)
        for (t in listOfNotNull(sub, small)) {
            Text(t, color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
internal fun History(history: List<Cycle>) {
    if (history.isEmpty()) return
    // Scale from included cycles only; excluded bars are clamped to the full width.
    val longest = history.filter { !it.isExcluded() }.maxOfOrNull { it.length ?: 0 }
        ?: history.maxOf { it.length ?: 0 }.coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(R.string.stats_history)
        val labels = historyLabels(history.map { it.start })
        val withYear = history.map { it.start.year }.distinct().size > 1
        for ((i, c) in history.withIndex()) {
            val excluded = c.isExcluded()
            val len = c.length ?: continue
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(labels[i], Modifier.width(if (withYear) 84.dp else 64.dp), color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 12.sp)
                Box(Modifier.weight(1f)) {
                    Bar(len.toFloat() / longest, excluded)
                }
                Text(
                    if (excluded) "$len · ${stringResource(if (c.status == CycleStatus.FLAGGED) R.string.stats_to_confirm else R.string.stats_excluded)}" else len.toString(),
                    color = if (excluded) Palette.InkMuted else Palette.Ink,
                    fontFamily = BodyFont,
                    fontSize = 12.sp,
                )
            }
        }
        Text(stringResource(R.string.stats_history_note), color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 12.sp)
    }
}

@Composable
private fun Bar(fraction: Float, hatched: Boolean) {
    val base = Modifier.fillMaxWidth(fraction.coerceIn(0.02f, 1f)).height(14.dp).clip(RoundedCornerShape(4.dp))
    if (!hatched) {
        Box(base.background(Palette.Accent))
    } else {
        Box(
            base.background(Palette.Outline).drawWithContent {
                drawContent()
                val step = 6.dp.toPx()
                var x = -size.height
                while (x < size.width) {
                    drawLine(Palette.Background, Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 2.dp.toPx())
                    x += step
                }
            },
        )
    }
}

@Composable
internal fun Symptoms(data: StatsData) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(R.string.stats_symptoms)
        when {
            data.completeCycles < 3 -> Note(R.string.stats_symptoms_need)
            data.symptoms.isEmpty() -> Note(R.string.stats_symptoms_none)
            else -> {
                for (s in data.symptoms) SymptomRow(s)
                Note(R.string.stats_symptoms_note)
            }
        }
    }
}

@Composable
private fun Note(res: Int) = Text(stringResource(res), color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 14.sp)

@Composable
private fun SymptomRow(s: PhaseSymptom) {
    val phase = stringResource(
        when (s.phase) {
            Phase.PERIOD -> R.string.stats_phase_period
            Phase.MID -> R.string.stats_phase_mid
            Phase.PREMENSTRUAL -> R.string.stats_phase_premenstrual
        },
    )
    val counts = pluralStringResource(R.plurals.stats_logged_days, s.loggedDays, s.hits, s.loggedDays)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(optionLabel(s.tag, s.value), color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 15.sp)
            Text("${categoryLabel(s.tag)} · $phase · $counts", color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 12.sp)
        }
    }
}

@Composable
internal fun AlertCards(alerts: Set<Alert>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(R.string.stats_alerts)
        for (a in Alert.entries.filter { it in alerts }) {
            Column(
                Modifier.fillMaxWidth().background(Palette.AccentTint, RoundedCornerShape(16.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    stringResource(
                        when (a) {
                            Alert.IRREGULAR -> R.string.stats_alert_irregular
                            Alert.FEW_PERIODS -> R.string.stats_alert_few_periods
                            Alert.PROLONGED -> R.string.stats_alert_prolonged
                            Alert.SPOTTING -> R.string.stats_alert_spotting
                        },
                    ),
                    color = Palette.AccentDeep, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                )
                Text(stringResource(R.string.stats_alert_hint), color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 14.sp)
            }
        }
    }
}
