// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.log

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.LogEdit
import io.github.syns369.opencycle.core.model.defaultCategories
import io.github.syns369.opencycle.core.model.visibleOptions
import io.github.syns369.opencycle.data.clueOptionsOf
import io.github.syns369.opencycle.core.predict.cycleStarts
import io.github.syns369.opencycle.ui.AppIcons
import io.github.syns369.opencycle.ui.AppViewModel
import io.github.syns369.opencycle.ui.NoPersonalizedLearning
import io.github.syns369.opencycle.ui.formatWeekdayDayMonth
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette
import io.github.syns369.opencycle.ui.theme.TitleFont

private const val NOTE_DEBOUNCE_MS = 500L

/**
 * Day log as a full-height modal bottom sheet, hosted by the caller while it is shown. Every way of closing
 * (swipe down, tap outside, back) plays the hide animation, then calls [onDismissed]. [onCategories] is
 * called once the sheet has slid away.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(vm: AppViewModel, epochDay: Long, onDismissed: () -> Unit, onCategories: () -> Unit) {
    var day by rememberSaveable { mutableLongStateOf(epochDay) }
    val today by vm.today.collectAsState()
    val entries by vm.entries.collectAsState()
    val tick by vm.saveTick.collectAsState()
    val failed by vm.saveFailed.collectAsState()
    val loaded by vm.loaded.collectAsState()
    val initialTick = remember { tick }
    var showSaved by remember { mutableStateOf(false) }
    LaunchedEffect(tick) {
        if (tick > initialTick) {
            showSaved = true
            delay(1500)
            showSaved = false
        }
    }
    val date = LocalDate.ofEpochDay(day)
    val isFuture = date.isAfter(today)
    val cycleDay = remember(entries, date) {
        cycleStarts(entries.values).lastOrNull { !it.isAfter(date) }
            ?.let { java.time.temporal.ChronoUnit.DAYS.between(it, date).toInt() + 1 }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    // Always slide the sheet away first (a no-op when a swipe already hid it), then drop it from the host:
    // the form is disposed afterwards, which flushes a pending note.
    val close: (() -> Unit) -> Unit = { after -> scope.launch { sheetState.hide() }.invokeOnCompletion { onDismissed(); after() } }
    ModalBottomSheet(
        onDismissRequest = { close {} },
        sheetState = sheetState,
        containerColor = Palette.Background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(16.dp))
            val rel = when (date) {
                today -> stringResource(R.string.log_today)
                today.minusDays(1) -> stringResource(R.string.log_yesterday)
                else -> null
            }
            val cycle = cycleDay?.let { stringResource(R.string.log_day_number, it) }
            DayHeader(
                title = formatWeekdayDayMonth(date),
                subtitle = listOfNotNull(rel, cycle).joinToString(" \u00B7 "),
                canNext = !date.plusDays(1).isAfter(today),
                onPrev = { day -= 1 },
                onNext = { day += 1 },
            )
            Box(Modifier.fillMaxWidth().height(30.dp), contentAlignment = Alignment.Center) {
                when {
                    failed -> Text(stringResource(R.string.log_save_failed), color = Palette.Error, fontFamily = BodyFont, fontSize = 13.sp)
                    showSaved -> Row(
                        Modifier.background(Palette.SavedBg, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(AppIcons.Check, null, Modifier.size(14.dp), tint = Palette.SavedText)
                        Text(stringResource(R.string.log_saved), color = Palette.SavedText, fontFamily = BodyFont, fontSize = 13.sp)
                    }
                }
            }
            if (isFuture) {
                Text(
                    stringResource(R.string.log_future),
                    color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 16.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                )
            } else {
                // key(day): stepping to another day disposes the form, which flushes a pending note.
                key(day) {
                    if (loaded) {
                        LogForm(vm, day) { close(onCategories) }
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Palette.Accent) }
                    }
                }
            }
        }
    }
}

/**
 * Fixed layout: the arrows sit at the two ends of a fixed-height row and the date text lives in a slot of
 * fixed width (row width minus both 48 dp arrows), so nothing moves with the length of the date.
 */
@Composable
private fun DayHeader(title: String, subtitle: String, canNext: Boolean, onPrev: () -> Unit, onNext: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp)) {
        IconTap(AppIcons.Back, stringResource(R.string.log_prev_day), true, onPrev, Modifier.align(Alignment.CenterStart))
        Column(
            Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Fixed 26 dp slot; a shrunk title stays vertically centred in it.
            Box(Modifier.fillMaxWidth().height(26.dp), contentAlignment = Alignment.Center) {
                BasicText(
                    title,
                    Modifier.fillMaxWidth(),
                    style = TextStyle(
                        color = Palette.Ink, fontFamily = TitleFont, fontWeight = FontWeight.Bold,
                        fontSize = 20.sp, textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 20.sp, stepSize = 0.5.sp),
                )
            }
            // Fixed-height line: the row never changes height whether or not a label applies.
            Text(
                subtitle, Modifier.fillMaxWidth().height(18.dp), color = Palette.InkMuted, fontFamily = BodyFont,
                fontSize = 13.sp, maxLines = 1, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis,
            )
        }
        IconTap(AppIcons.Forward, stringResource(R.string.log_next_day), canNext, onNext, Modifier.align(Alignment.CenterEnd))
    }
}

@Composable
private fun IconTap(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(48.dp).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, Modifier.size(22.dp), tint = if (enabled) Palette.Ink else Palette.Outline)
    }
}

@Composable
private fun LogForm(vm: AppViewModel, day: Long, onCategories: () -> Unit) {
    val settings by vm.settings.collectAsState()
    val entries by vm.entries.collectAsState()
    // The form mirrors the stored entry; only the note being typed is local. It is kept in memory only
    // (never in the saved instance state, which Android may write to disk in clear): a rotation disposes
    // the form, which flushes a pending note to the encrypted store first.
    val stored = entries[day] ?: DayEntry(day)
    var note by remember(day) { mutableStateOf(stored.note) }
    // Only user typing makes the note dirty; a clean note follows the stored one.
    var dirty by remember(day) { mutableStateOf(false) }
    LaunchedEffect(stored.note) { if (!dirty) note = stored.note }

    LaunchedEffect(note, dirty) {
        if (dirty) {
            delay(NOTE_DEBOUNCE_MS)
            vm.edit(day, LogEdit.SetNote(note))
            dirty = false
        }
    }
    DisposableEffect(day) {
        onDispose { if (dirty) vm.edit(day, LogEdit.SetNote(note)) }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
            Card(spacing = 12.dp) {
                Section(stringResource(R.string.log_flow), spacing = 12.dp) {
                    FlowButtons(stored.flow) { vm.edit(day, LogEdit.SetFlow(it)) }
                }
            }
            Card(spacing = 18.dp) {
                // Options from Clue show only if the user chose so at import (or in Categories), or if this day already has them.
                val showClue = settings.clueOptionsShown
                for (c in defaultCategories.filter { it.id !in settings.hiddenCategories }) {
                    val extra = settings.customOptions[c.id].orEmpty()
                    val selected = stored.tags[c.id].orEmpty()
                    Section(categoryLabel(c.id)) {
                        TagChips(visibleOptions(c.options + extra, extra.toSet(), selected, showClue), { optionLabel(c.id, it) }, selected) { vm.edit(day, LogEdit.ToggleTag(c.id, it)) }
                    }
                }
                // Custom categories: the stored label is the category id; labels resolve through categoryLabel / optionLabel.
                for ((label, options) in settings.customCategories) {
                    val selected = stored.tags[label].orEmpty()
                    val shown = visibleOptions(options, clueOptionsOf(label, settings), selected, showClue)
                    if (shown.isEmpty()) continue
                    Section(categoryLabel(label)) {
                        TagChips(shown, { optionLabel(label, it) }, selected) { vm.edit(day, LogEdit.ToggleTag(label, it)) }
                    }
                }
            }
            Card(spacing = 10.dp) {
                Section(stringResource(R.string.log_note)) {
                    NoPersonalizedLearning {
                        val noteShape = RoundedCornerShape(12.dp)
                        BasicTextField(
                            value = note,
                            onValueChange = { note = it; dirty = true },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            textStyle = TextStyle(color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.Normal, fontSize = 15.sp),
                            cursorBrush = SolidColor(Palette.Accent),
                            decorationBox = { inner ->
                                Box(Modifier.fillMaxWidth().background(Palette.Background, noteShape).border(1.dp, Palette.Outline, noteShape).padding(12.dp)) {
                                    if (note.isEmpty()) Text(stringResource(R.string.log_note_hint), color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 15.sp)
                                    inner()
                                }
                            },
                        )
                    }
                }
            }
        }
        // Mockup: 22 dp gap, -14 dp margin, 12 dp link padding = 20 dp from the card to the link text.
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onCategories), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.log_categories_link), color = Palette.AccentText, fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 14.sp)
        }
    }
}

@Composable
private fun Card(spacing: androidx.compose.ui.unit.Dp, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Palette.Card, RoundedCornerShape(18.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) { content() }
}

@Composable
private fun Section(title: String, spacing: androidx.compose.ui.unit.Dp = 10.dp, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
        Text(title, color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        content()
    }
}
