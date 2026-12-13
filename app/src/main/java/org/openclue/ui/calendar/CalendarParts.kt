// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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

internal val CellSize = 44.dp
internal val RowGap = 4.dp
internal val MonthGridHeight: Dp = CellSize * 6 + RowGap * 5

private val FertilePale = Palette.Fertile.copy(alpha = 0.28f)
private val DotSize = 5.dp

@Composable
internal fun DayCell(day: LocalDate?, state: DayState?, modifier: Modifier, onClick: (() -> Unit)?) {
    Box(modifier.size(width = CellSize, height = CellSize), contentAlignment = Alignment.Center) {
        if (day == null || state == null) return@Box
        val description = describe(day, state)
        val fill = when {
            state.period -> Palette.Accent
            state.fertile -> FertilePale
            else -> Color.Transparent
        }
        var shape = Modifier.size(40.dp).clip(CircleShape).background(fill)
        if (state.predictedPeriod) shape = shape.border(2.dp, Palette.Accent, CircleShape)
        // The ring sits outside the cell content so the dots below stay centred under the number.
        if (state.today) shape = shape.border(1.5.dp, Palette.Ink, CircleShape)
        if (onClick != null) shape = shape.clickable(role = Role.Button, onClick = onClick)
        Box(shape.semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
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
                Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Legend() {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Key(Modifier.background(Palette.Accent, CircleShape), R.string.cal_legend_period)
        Key({ Dot(Palette.Accent) }, R.string.cal_legend_spotting)
        Key(Modifier.border(2.dp, Palette.Accent, CircleShape), R.string.cal_legend_predicted)
        Key(Modifier.background(FertilePale, CircleShape), R.string.cal_legend_fertile)
        Key({ Dot(Palette.FertileDark) }, R.string.cal_legend_ovulation)
        Key(Modifier.border(1.5.dp, Palette.Ink, CircleShape), R.string.cal_legend_today)
    }
}

@Composable
private fun Key(swatch: Modifier, label: Int) = Key({ Box(swatch.size(14.dp)) }, label)

@Composable
private fun Key(swatch: @Composable () -> Unit, label: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(14.dp), contentAlignment = Alignment.Center) { swatch() }
        Text(stringResource(label), color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 12.sp)
    }
}
