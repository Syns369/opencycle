// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.core.stats.HistoryStats
import io.github.syns369.opencycle.core.stats.historyStats
import io.github.syns369.opencycle.ui.AppIcons
import io.github.syns369.opencycle.ui.AppViewModel
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette
import io.github.syns369.opencycle.ui.theme.TitleFont

/** "Your whole history" (Historique.dc.html), opened from the Statistics card; the Statistics tab stays selected. */
@Composable
fun HistoryScreen(vm: AppViewModel, onBack: () -> Unit) {
    val entries by vm.entries.collectAsState()
    val settings by vm.settings.collectAsState()
    val today by vm.today.collectAsState()
    val confirmed = remember(settings.confirmedCycles) { settings.confirmedCycles.mapTo(HashSet()) { LocalDate.ofEpochDay(it) } }
    val h = remember(entries, confirmed, today) { historyStats(entries.values, today, confirmed) }

    // Historique.dc.html: padding 16/20/24, 16 dp between blocks.
    Column(
        Modifier.fillMaxWidth().statusBarsPadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BackLink(onBack)
        Header(h)
        HistoryTiles(h)
        if (h.years.size < 2) {
            Body(stringResource(R.string.history_not_enough))
        } else {
            CycleChart(h)
            PeriodChart(h.years)
            YearRegularity(h.years)
        }
        Recurring(h)
    }
}

/** "‹ Statistics": 22 dp arrow, 4 dp gap, 14 sp, at least 44 dp tall; press feedback clipped to a pill. */
@Composable
private fun BackLink(onBack: () -> Unit) {
    Row(
        Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp)).clickable(role = Role.Button, onClick = onBack).padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(AppIcons.Back, null, Modifier.size(22.dp), tint = Palette.InkSoft)
        Text(stringResource(R.string.nav_stats), color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 14.sp)
    }
}

private val MonthYear = DateTimeFormatter.ofPattern("MMMM yyyy")

@Composable
private fun Header(h: HistoryStats) {
    Column {
        Text(stringResource(R.string.history_title), color = Palette.Ink, fontFamily = TitleFont, fontWeight = FontWeight.Bold, fontSize = 26.sp)
        if (h.firstStart != null && h.lastStart != null) {
            val f = MonthYear.withLocale(Locale.getDefault())
            Text(
                stringResource(R.string.history_range, h.firstStart.format(f), h.lastStart.format(f)),
                color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 14.sp,
            )
        }
    }
}

@Composable
private fun HistoryTiles(h: HistoryStats) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Tile(Modifier.weight(1f), R.string.history_tile_cycles, h.cycleCount.toString())
        Tile(Modifier.weight(1f), R.string.stats_tile_cycle, daysShort(h.medianCycle))
        Tile(Modifier.weight(1f), R.string.stats_tile_period, daysShort(h.medianPeriod))
    }
}

@Composable
internal fun daysShort(n: Int?): String = if (n == null) "–" else stringResource(R.string.stats_days_short, n)

/** Stats.dc.html: white card, 18 dp corners, title over a 13 sp sub-line, chevron at the right; opens the history. */
@Composable
internal fun HistoryCard(onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(shape).background(Palette.Card, shape)
            .clickable(role = Role.Button, onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.history_card), color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(stringResource(R.string.history_card_sub), color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 13.sp)
        }
        Icon(AppIcons.Forward, null, Modifier.size(20.dp), tint = Palette.InkMuted)
    }
}
