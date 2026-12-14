// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.home

import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.backup.backupBanner
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.core.predict.Cycle
import io.github.syns369.opencycle.core.predict.DateRange
import io.github.syns369.opencycle.core.predict.Prediction
import io.github.syns369.opencycle.ui.AppIcons
import io.github.syns369.opencycle.ui.AppViewModel
import io.github.syns369.opencycle.ui.formatLong
import io.github.syns369.opencycle.ui.formatWeekdayDayMonth
import io.github.syns369.opencycle.ui.rangeEnds
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette
import io.github.syns369.opencycle.ui.theme.TitleFont

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onLog: (Long) -> Unit,
    onSettings: () -> Unit,
    onPhrase: () -> Unit,
    onRestore: () -> Unit,
) {
    val unreadable by vm.dataUnreadable.collectAsState()
    val prediction by vm.prediction.collectAsState()
    val entries by vm.entries.collectAsState()
    val settings by vm.settings.collectAsState()
    val stats by vm.stats.collectAsState()
    val today by vm.today.collectAsState()
    val forecast = prediction as? Prediction.Forecast
    // While the encrypted history is being read, show the plain ring without the "log your first
    // period" hint, so a large history (e.g. a Clue import) never looks empty for a few seconds.
    val loaded by vm.loaded.collectAsState()
    val permissionOk = rememberTreePermission(settings.backupTreeUri)
    val banner = backupBanner(settings, permissionOk, System.currentTimeMillis())

    val snackbar = remember { SnackbarHostState() }
    val failedText = stringResource(R.string.log_save_failed)
    LaunchedEffect(Unit) {
        vm.saveFailedEvents.collect { snackbar.showSnackbar(failedText) }
    }

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxWidth().statusBarsPadding().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Header as in the mockup: app name left, backup status right, then today's date.
        // Header 24 dp below the status bar, then the date 8 dp under it (mockup: main padding-top 8).
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.app_name),
                    Modifier.weight(1f),
                    color = Palette.Ink, fontFamily = TitleFont, fontWeight = FontWeight.Bold, fontSize = 20.sp,
                    letterSpacing = (-0.3).sp,
                )
                if (banner == null) BackupLink(settings.lastBackupOk, onSettings)
            }
            Text(
                formatWeekdayDayMonth(today),
                color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 15.sp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        HomeBanners(settings, banner, unreadable, onPhrase, onSettings, onRestore)
        if (forecast == null) {
            CycleRing(null, "", null, Color.Unspecified, stringResource(R.string.home_no_data))
            if (loaded) Text(
                stringResource(R.string.home_no_data),
                color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 16.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        } else {
            val seg = ringSegments(forecast, entries.values)
            val todayFlow = entries[today.toEpochDay()]?.flow ?: Flow.NONE
            val inFertile = !today.isBefore(forecast.fertile.start) && !today.isAfter(forecast.fertile.end)
            val status = when {
                todayFlow >= Flow.LIGHT -> stringResource(R.string.home_status_period) to Palette.AccentText
                inFertile -> stringResource(R.string.home_status_fertile) to Palette.FertileDark
                else -> null
            }
            CycleRing(
                seg, stringResource(R.string.home_day), status?.first, status?.second ?: Color.Unspecified,
                stringResource(R.string.home_ring_description, seg.cycleDay, seg.length),
            )
            forecast.flagged.lastOrNull()?.let { cycle ->
                FlaggedCard(
                    cycle,
                    onFix = {
                        val len = stats.medianCycle ?: forecast.usedLength
                        onLog(cycle.start.plusDays(len.toLong()).toEpochDay())
                    },
                    onReal = { vm.confirmCycle(cycle.start.toEpochDay()) },
                )
            }
            ForecastCard(forecast, today) { onLog(today.toEpochDay()) }
        }
        Button(
            onClick = { onLog(today.toEpochDay()) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Palette.Accent, contentColor = Color.White),
        ) {
            Icon(AppIcons.Plus, null, Modifier.size(20.dp))
            Box(Modifier.size(10.dp))
            Text(stringResource(R.string.home_log_today), fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        }
    }
    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun Card(color: Color = Palette.Card, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(color, RoundedCornerShape(18.dp)).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}

@Composable
private fun ForecastCard(f: Prediction.Forecast, today: LocalDate, onLogToday: () -> Unit) {
    Card {
        if (f.lateDays > 0) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    pluralStringResource(R.plurals.home_late_days, f.lateDays, f.lateDays),
                    color = Palette.AccentText, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                )
                Text(stringResource(R.string.home_forgot_period), color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 15.sp)
                OutlinedButton(onClick = onLogToday, border = BorderStroke(1.dp, Palette.Accent)) {
                    Text(stringResource(R.string.home_log_period), color = Palette.AccentText, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        RangeRow(
            Palette.Accent,
            stringResource(if (f.provisional) R.string.home_next_period_provisional else R.string.home_next_period),
            f.next, R.string.home_range,
        )
        RangeRow(Palette.Fertile, stringResource(R.string.home_fertile), f.fertile, R.string.home_range_from)
        Text(
            stringResource(R.string.home_disclaimer),
            color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        )
    }
}

@Composable
private fun RangeRow(dot: Color, title: String, range: DateRange, sentence: Int) {
    val (from, to) = rangeEnds(range.start, range.end)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.padding(top = 6.dp).size(10.dp).background(dot, CircleShape))
        Column {
            Text(title, color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(
                stringResource(sentence, from, to),
                color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 15.sp,
            )
        }
    }
}

@Composable
private fun FlaggedCard(cycle: Cycle, onFix: () -> Unit, onReal: () -> Unit) {
    Card(Palette.AccentTint) {
        Text(
            stringResource(R.string.flagged_question, cycle.length ?: 0, formatLong(cycle.start)),
            color = Palette.Ink, fontFamily = BodyFont, fontSize = 15.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onFix,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Accent, contentColor = Color.White),
            ) { Text(stringResource(R.string.flagged_fix), fontFamily = BodyFont, fontWeight = FontWeight.SemiBold) }
            OutlinedButton(onClick = onReal, border = BorderStroke(1.dp, Palette.Accent)) {
                Text(stringResource(R.string.flagged_real), color = Palette.AccentText, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun BackupLink(lastOk: Long?, onClick: () -> Unit) {
    val text = if (lastOk == null) {
        stringResource(R.string.home_not_backed_up)
    } else {
        val rel = DateUtils.getRelativeTimeSpanString(lastOk, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
        stringResource(R.string.home_backed_up, rel.toString().replaceFirstChar { it.lowercase() })
    }
    Row(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AppIcons.Shield, null, Modifier.size(16.dp), tint = Palette.FertileDark)
        Text(text, color = Palette.FertileDark, fontFamily = BodyFont, fontSize = 13.sp)
    }
}
