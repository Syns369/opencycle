// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.core.stats.CycleStats
import io.github.syns369.opencycle.ui.AppViewModel
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette
import io.github.syns369.opencycle.ui.theme.TitleFont

/** FIGO reference: cycles within 7 days of each other over 12 months count as regular. */
internal const val REGULAR_SPREAD_DAYS = 7

@Composable
fun StatsScreen(vm: AppViewModel, onHistory: () -> Unit) {
    val entries by vm.entries.collectAsState()
    val settings by vm.settings.collectAsState()
    val stats by vm.stats.collectAsState()
    val alerts by vm.alerts.collectAsState()
    val today by vm.today.collectAsState()
    val confirmed = remember(settings.confirmedCycles) { settings.confirmedCycles.mapTo(HashSet()) { LocalDate.ofEpochDay(it) } }
    val data = remember(entries, confirmed, today) { statsData(entries.values, today, confirmed) }

    // Stats.dc.html: padding 24/20/24, 16 dp between blocks.
    Column(
        Modifier.fillMaxWidth().statusBarsPadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text(stringResource(R.string.stats_title), color = Palette.Ink, fontFamily = TitleFont, fontWeight = FontWeight.Bold, fontSize = 26.sp)
            if (stats.cycleCount > 0) {
                Text(
                    pluralStringResource(R.plurals.stats_subtitle, stats.cycleCount, stats.cycleCount),
                    color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 14.sp,
                )
            }
        }
        if (stats.cycleCount == 0 && data.history.isEmpty()) {
            Text(stringResource(R.string.stats_empty), color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 16.sp, lineHeight = 24.sp)
        } else {
            Tiles(stats)
            Durations(data.history, stats.medianCycle)
            Regularity(stats)
            Symptoms(data)
            HistoryCard(onHistory)
        }
        AlertCard(alerts)
    }
}

@Composable
private fun short(n: Int?): String = if (n == null) "–" else stringResource(R.string.stats_days_short, n)

@Composable
private fun Tiles(s: CycleStats) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Tile(Modifier.weight(1f), R.string.stats_tile_cycle, short(s.medianCycle))
        Tile(Modifier.weight(1f), R.string.stats_tile_period, short(s.medianPeriod))
        val range = if (s.minCycle == null || s.maxCycle == null) "–" else "${s.minCycle}–${s.maxCycle}"
        Tile(Modifier.weight(1f), R.string.stats_tile_range, range)
    }
}
