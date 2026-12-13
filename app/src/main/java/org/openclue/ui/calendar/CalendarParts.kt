// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.calendar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
import org.openclue.R
import org.openclue.ui.formatFull
import org.openclue.ui.theme.BodyFont
import org.openclue.ui.theme.Palette

internal val CellSize = 48.dp
internal val RowGap = 4.dp
internal val MonthGridHeight: Dp = CellSize * 6 + RowGap * 5

private val FertilePale = Palette.Fertile.copy(alpha = 0.28f)
private val FertileProvisional = Palette.Fertile.copy(alpha = 0.14f)
private val DotSize = 5.dp
private val Disc = 40.dp

@Composable
internal fun DayCell(day: LocalDate?, state: DayState?, modifier: Modifier, onClick: (() -> Unit)?) {
    // The whole 48 dp cell is the touch target; the 40 dp disc is only what is drawn.
    var cell = modifier.height(CellSize)
    if (day == null || state == null) return Box(cell)
    val description = describe(day, state)
    if (onClick != null) cell = cell.clickable(role = Role.Button, onClick = onClick)
    Box(cell.semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(Disc).drawBehind {
                val r = size.minDimension / 2
                val fill = when {
                    state.period -> Palette.Accent
                    state.fertile -> if (state.provisional) FertileProvisional else FertilePale
                    else -> Color.Transparent
                }
                drawCircle(fill, r)
                // Always dashed; a provisional forecast gets shorter dashes and a lighter colour.
                if (state.predictedPeriod) {
                    val color = if (state.provisional) Palette.Accent.copy(alpha = 0.6f) else Palette.Accent
                    drawDashedRing(color, 2.dp.toPx(), r, GRID_DASHES, if (state.provisional) 0.45f else 0.6f)
                }
                // Inset so the predicted outline stays visible when today is also predicted.
                if (state.today) drawCircle(Palette.Ink, r - 4.dp.toPx(), style = Stroke(1.5.dp.toPx()))
            },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                day.dayOfMonth.toString(),
                Modifier.padding(bottom = 3.dp),
                color = when {
                    state.period -> Color.White
                    onClick == null -> Palette.InkMuted
                    else -> Palette.Ink
                },
                fontFamily = BodyFont,
                fontWeight = if (state.today) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 15.sp,
            )
            if (state.spotting || state.ovulation) {
                Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (state.spotting) Dot(if (state.period) Color.White else Palette.Accent)
                    if (state.ovulation) Dot(Palette.FertileDark)
                }
            }
        }
    }
}

@Composable
private fun Dot(color: Color) = Box(Modifier.size(DotSize).clip(CircleShape).background(color))

@Composable
private fun describe(day: LocalDate, s: DayState): String {
    val parts = buildList {
        if (s.period) add(stringResource(R.string.cal_legend_period))
        if (s.spotting) add(stringResource(R.string.cal_legend_spotting))
        if (s.predictedPeriod) add(stringResource(R.string.cal_legend_predicted))
        if (s.fertile) add(stringResource(R.string.cal_legend_fertile))
        if (s.ovulation) add(stringResource(R.string.cal_legend_ovulation))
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

private val SwatchSize = 14.dp

/** Legend swatches, drawn with the same primitives as the grid cells. */
private fun DrawScope.swatch(kind: Int) {
    val r = size.minDimension / 2
    when (kind) {
        R.string.cal_legend_period -> drawCircle(Palette.Accent, r)
        R.string.cal_legend_spotting -> drawCircle(Palette.Accent, DotSize.toPx() / 2)
        R.string.cal_legend_predicted -> drawDashedRing(Palette.Accent, 1.5.dp.toPx(), r, LEGEND_DASHES, 0.6f)
        R.string.cal_legend_fertile -> drawCircle(FertilePale, r)
        R.string.cal_legend_ovulation -> drawCircle(Palette.FertileDark, DotSize.toPx() / 2)
        else -> drawCircle(Palette.Ink, r - 0.75.dp.toPx(), style = Stroke(1.5.dp.toPx()))
    }
}

private val LegendKeys = listOf(
    R.string.cal_legend_period, R.string.cal_legend_spotting,
    R.string.cal_legend_predicted, R.string.cal_legend_fertile,
    R.string.cal_legend_ovulation, R.string.cal_legend_today,
)

/** Two equal columns, 14 dp swatches, 13 sp labels, 12 dp between rows. */
@Composable
internal fun Legend(provisional: Boolean) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (pair in LegendKeys.chunked(2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                for (key in pair) Key(key, Modifier.weight(1f))
            }
        }
    }
    if (provisional) {
        Text(
            stringResource(R.string.cal_provisional),
            Modifier.padding(top = 8.dp),
            color = Palette.InkMuted,
            fontFamily = BodyFont,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun Key(label: Int, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.size(SwatchSize)) { swatch(label) }
        Text(stringResource(label), color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 13.sp)
    }
}
