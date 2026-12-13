// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import org.openclue.R
import org.openclue.core.stats.CycleStats
import org.openclue.ui.AppViewModel
import org.openclue.ui.theme.Palette

/** FIGO reference: cycles within 7 days of each other over 12 months count as regular. */
internal const val REGULAR_SPREAD_DAYS = 7

@Composable
fun StatsScreen(vm: AppViewModel) {
    val entries by vm.entries.collectAsState()
    val settings by vm.settings.collectAsState()
    val stats by vm.stats.collectAsState()
    val alerts by vm.alerts.collectAsState()
    val today by vm.today.collectAsState()
    val confirmed = remember(settings.confirmedCycles) { settings.confirmedCycles.mapTo(HashSet()) { LocalDate.ofEpochDay(it) } }
    val data = remember(entries, confirmed, today) { statsData(entries.values, today, confirmed) }

    Column(
        Modifier.fillMaxWidth().statusBarsPadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        ScreenTitle(R.string.stats_title)
        if (stats.cycleCount == 0 && data.history.isEmpty()) {
            Text(stringResource(R.string.stats_empty), color = Palette.InkSoft, style = MaterialTheme.typography.bodyLarge)
        } else {
            Tiles(stats)
            History(data.history)
            Symptoms(data)
        }
        if (alerts.isNotEmpty()) AlertCards(alerts)
    }
}

@Composable
private fun daysText(n: Int?): String = if (n == null) "–" else pluralStringResource(R.plurals.stats_days, n, n)

@Composable
private fun Tiles(s: CycleStats) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Tile(Modifier.weight(1f), R.string.stats_tile_cycle, daysText(s.medianCycle))
        Tile(Modifier.weight(1f), R.string.stats_tile_period, daysText(s.medianPeriod))
        // Needs at least 3 cycles to say anything about regularity.
        val spread = if (s.cycleCount < 3) null else s.spread12m
        Tile(
            Modifier.weight(1f),
            R.string.stats_tile_regularity,
            when {
                spread == null -> "–"
                spread <= REGULAR_SPREAD_DAYS -> stringResource(R.string.stats_regular)
                else -> stringResource(R.string.stats_variable)
            },
            spread?.let { pluralStringResource(R.plurals.stats_spread, it, it) },
            stringResource(R.string.stats_reference),
        )
    }
}
