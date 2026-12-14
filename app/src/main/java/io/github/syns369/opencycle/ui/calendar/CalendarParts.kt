// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.calendar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.ui.formatFull
import io.github.syns369.opencycle.ui.formatWeekdayDayMonth
import io.github.syns369.opencycle.ui.log.categoryLabel
import io.github.syns369.opencycle.ui.log.optionLabel
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette

/** Calendrier.dc.html: 44 dp rows 6 dp apart, a 40 dp disc in each cell. */
internal val CellHeight = 44.dp
internal val RowGap = 6.dp
internal fun gridHeight(rows: Int): Dp = CellHeight * rows + RowGap * (rows - 1)

private val Disc = 40.dp
private val LoggedDot = 4.dp

/** How a day of the neighbouring months is drawn: greyed, period days as a faded disc. */
private const val OUTSIDE_PERIOD_ALPHA = 0.45f

@Composable
internal fun DayCell(
    day: LocalDate?,
    state: DayState?,
    outside: Boolean,
    selected: Boolean,
    modifier: Modifier,
    onClick: (() -> Unit)?,
) {
    // The whole cell (full column width, 44 dp) is the touch target and carries the fertile band.
    var cell = modifier.height(CellHeight)
    if (day == null || state == null) return Box(cell)
    if (state.fertile && !outside) {
        cell = cell.background(if (state.provisional) Palette.FertileBandProvisional else Palette.FertileBand)
    }
    val description = describe(day, state)
    // The full cell is the touch target, but the press ripple is a circle on the disc (the cell carries the square fertile band).
    val press = remember { MutableInteractionSource() }
    if (onClick != null) cell = cell.clickable(interactionSource = press, indication = null, role = Role.Button, onClick = onClick)
    // Colours read here, not inside drawBehind, so the disc follows a light/dark switch (see CycleRing).
    val accent = Palette.Accent
    val ink = Palette.Ink
    Box(cell.semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(Disc).drawBehind {
                val r = size.minDimension / 2
                if (state.period) drawCircle(accent, r, alpha = if (outside) OUTSIDE_PERIOD_ALPHA else 1f)
                if (outside) return@drawBehind
                // Always dashed with equal dashes; a provisional forecast is lighter with shorter dashes.
                if (state.predictedPeriod) {
                    val color = if (state.provisional) accent.copy(alpha = 0.6f) else accent
                    drawDashedRing(color, 2.dp.toPx(), r, GRID_DASHES, if (state.provisional) 0.45f else 0.6f)
                }
                // Selected day (today by default): 2 dp solid ring on the disc edge, inset when the day is
                // also predicted so the dashed outline stays visible.
                if (selected) {
                    val w = 2.dp.toPx()
                    val inset = if (state.predictedPeriod) 3.dp.toPx() else 0f
                    drawCircle(ink, r - w / 2 - inset, style = Stroke(w))
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                day.dayOfMonth.toString(),
                color = when {
                    state.period -> Color.White
                    outside -> Palette.DotEmpty
                    state.predictedPeriod -> Palette.AccentDeep
                    onClick == null -> Palette.InkMuted
                    else -> Palette.Ink
                },
                fontFamily = BodyFont,
                fontWeight = if (state.today && !outside) FontWeight.Bold else FontWeight.Medium,
                fontSize = 14.sp,
            )
            if (!outside && !state.period && (state.logged || state.spotting)) {
                Box(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = if (selected) 5.dp else 4.dp)
                        .size(LoggedDot).background(if (state.spotting) Palette.Accent else Palette.InkMuted, CircleShape),
                )
            }
            if (onClick != null) Box(Modifier.size(Disc).clip(CircleShape).indication(press, ripple()))
        }
    }
}

@Composable
private fun describe(day: LocalDate, s: DayState): String {
    val parts = buildList {
        if (s.period) add(stringResource(R.string.cal_legend_period))
        if (s.spotting) add(stringResource(R.string.cal_legend_spotting))
        if (s.predictedPeriod) add(stringResource(R.string.cal_legend_predicted))
        if (s.fertile) add(stringResource(R.string.cal_legend_fertile))
        if (s.logged) add(stringResource(R.string.cal_legend_logged))
        if (s.today) add(stringResource(R.string.cal_legend_today))
    }
    return (listOf(formatFull(day)) + parts).joinToString(", ")
}

private const val GRID_DASHES = 10
private const val LEGEND_DASHES = 8

/**
 * Dashed ring just inside [outerRadius]. The circumference is split into exactly [count] equal segments of
 * dash + gap (dash = [dashFraction] of a segment), phase 0, so every dash has the same length.
 * Used by the grid cells and the legend swatch.
 */
private fun DrawScope.drawDashedRing(color: Color, strokeWidth: Float, outerRadius: Float, count: Int, dashFraction: Float) {
    val r = outerRadius - strokeWidth / 2
    val segment = (2 * Math.PI * r).toFloat() / count
    val dash = PathEffect.dashPathEffect(floatArrayOf(segment * dashFraction, segment * (1 - dashFraction)), 0f)
    drawCircle(color, r, style = Stroke(strokeWidth, pathEffect = dash))
}

/** Legend swatches as in the mockup: 14 dp disc, 12 dp dashed ring, 14 dp rounded square, 5 dp dots. */
private class Swatch(val label: Int, val size: Dp, val draw: DrawScope.(LegendColors) -> Unit)

private class LegendColors(val accent: Color, val band: Color, val muted: Color)

private val Swatches = listOf(
    Swatch(R.string.cal_legend_period, 14.dp) { drawCircle(it.accent, size.minDimension / 2) },
    Swatch(R.string.cal_legend_predicted, 12.dp) {
        drawDashedRing(it.accent, 1.5.dp.toPx(), size.minDimension / 2, LEGEND_DASHES, 0.6f)
    },
    Swatch(R.string.cal_legend_fertile, 14.dp) {
        drawRoundRect(it.band, cornerRadius = CornerRadius(4.dp.toPx()))
    },
    Swatch(R.string.cal_legend_logged, 5.dp) { drawCircle(it.muted, size.minDimension / 2) },
    Swatch(R.string.cal_legend_spotting, 5.dp) { drawCircle(it.accent, size.minDimension / 2) },
)

/** Wrapping legend (10 dp between lines, 16 dp between keys), 12 sp labels, 6 dp swatch gap. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Legend(provisional: Boolean) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val colors = LegendColors(Palette.Accent, Palette.FertileBand, Palette.InkMuted)
        for (s in Swatches) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Canvas(Modifier.size(s.size)) { s.draw(this, colors) }
                Text(stringResource(s.label), color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 12.sp)
            }
        }
    }
    if (provisional) {
        Text(stringResource(R.string.cal_provisional), color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 12.sp)
    }
}

/** "Pain: cramps, back · Mood: calm", flow first; options lower-cased as in the mockup. */
@Composable
private fun summary(entry: DayEntry?): String {
    if (entry == null) return ""
    val parts = mutableListOf<String>()
    val flowLabel = when (entry.flow) {
        Flow.NONE -> R.string.log_flow_none
        Flow.SPOTTING -> R.string.log_flow_spotting
        Flow.LIGHT -> R.string.log_flow_light
        Flow.MEDIUM -> R.string.log_flow_medium
        Flow.HEAVY -> R.string.log_flow_heavy
        null -> null
    }
    if (flowLabel != null) {
        parts += stringResource(R.string.cal_summary_item, stringResource(R.string.log_flow), stringResource(flowLabel).lowercase())
    }
    for ((cat, options) in entry.tags) {
        if (options.isEmpty()) continue
        // Lower-case the first letter ("Happy" -> "happy") but keep acronyms like "OK" whole.
        val values = options.map { optionLabel(cat, it).let { l -> if (l.getOrNull(1)?.isUpperCase() == true) l else l.replaceFirstChar { c -> c.lowercase() } } }
        parts += stringResource(R.string.cal_summary_item, categoryLabel(cat), values.joinToString(", "))
    }
    if (entry.note.isNotBlank()) parts += stringResource(R.string.log_note)
    return parts.joinToString(" · ")
}

/** Card for the selected day: date and cycle day, what was logged, "Edit this day". */
@Composable
internal fun DayCard(day: LocalDate, cycleDay: Int?, entry: DayEntry?, onEdit: (() -> Unit)?) {
    Column(
        Modifier.fillMaxWidth().background(Palette.Card, RoundedCornerShape(18.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(
                formatWeekdayDayMonth(day), Modifier.weight(1f).alignByBaseline(),
                color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
            )
            if (cycleDay != null) {
                Text(
                    stringResource(R.string.log_day_number, cycleDay), Modifier.alignByBaseline(),
                    color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 13.sp,
                )
            }
        }
        val text = summary(entry).ifEmpty { stringResource(R.string.cal_nothing_logged) }
        Text(text, color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 14.sp, lineHeight = 21.sp)
        if (onEdit != null) {
            Box(Modifier.heightIn(min = 36.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onEdit), contentAlignment = Alignment.CenterStart) {
                Text(
                    stringResource(R.string.cal_edit_day), Modifier.padding(vertical = 8.dp),
                    color = Palette.AccentText, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                )
            }
        }
    }
}
