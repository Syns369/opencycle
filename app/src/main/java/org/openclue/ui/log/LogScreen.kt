// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.log

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlinx.coroutines.delay
import org.openclue.R
import org.openclue.core.model.DayEntry
import org.openclue.core.model.defaultCategories
import org.openclue.core.model.categoryStringKey
import org.openclue.core.model.optionStringKey
import org.openclue.core.predict.cycleStarts
import org.openclue.ui.AppIcons
import org.openclue.ui.AppViewModel
import org.openclue.ui.formatFull
import org.openclue.ui.theme.BodyFont
import org.openclue.ui.theme.Palette

private const val NOTE_DEBOUNCE_MS = 500L

@Composable
fun LogScreen(vm: AppViewModel, epochDay: Long, onBack: () -> Unit, onSettings: () -> Unit) {
    var day by rememberSaveable { mutableLongStateOf(epochDay) }
    val today by vm.today.collectAsState()
    val entries by vm.entries.collectAsState()
    val tick by vm.saveTick.collectAsState()
    val failed by vm.saveFailed.collectAsState()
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
    val cycleDay = cycleStarts(entries.values).lastOrNull { !it.isAfter(date) }
        ?.let { java.time.temporal.ChronoUnit.DAYS.between(it, date).toInt() + 1 }

    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        DayHeader(
            title = formatFull(date),
            subtitle = cycleDay?.let { stringResource(R.string.log_day_number, it) },
            canNext = !date.plusDays(1).isAfter(today),
            onBack = onBack,
            onPrev = { day -= 1 },
            onNext = { day += 1 },
        )
        Box(Modifier.fillMaxWidth().heightIn(min = 24.dp).padding(horizontal = 20.dp)) {
            when {
                failed -> Text(stringResource(R.string.log_save_failed), color = Palette.Error, fontFamily = BodyFont, fontSize = 13.sp)
                showSaved -> Text(stringResource(R.string.log_saved), color = Palette.FertileDark, fontFamily = BodyFont, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
            key(day) { LogForm(vm, day, entries[day] ?: DayEntry(day), onSettings) }
        }
    }
}

@Composable
private fun DayHeader(title: String, subtitle: String?, canNext: Boolean, onBack: () -> Unit, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTap(AppIcons.Back, stringResource(R.string.log_back), true, onBack)
        Column(Modifier.weight(1f).padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, textAlign = TextAlign.Center)
            if (subtitle != null) Text(subtitle, color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 13.sp)
        }
        IconTap(AppIcons.Back, stringResource(R.string.log_prev_day), true, onPrev)
        IconTap(AppIcons.Forward, stringResource(R.string.log_next_day), canNext, onNext)
    }
}

@Composable
private fun IconTap(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, Modifier.size(24.dp), tint = if (enabled) Palette.Ink else Palette.Outline)
    }
}

@Composable
private fun LogForm(vm: AppViewModel, day: Long, initial: DayEntry, onSettings: () -> Unit) {
    val settings by vm.settings.collectAsState()
    var draft by remember { mutableStateOf(initial) }
    var note by remember { mutableStateOf(initial.note) }

    fun commit(next: DayEntry) {
        draft = next
        vm.saveEntry(next)
    }

    LaunchedEffect(note) {
        if (note != draft.note) {
            delay(NOTE_DEBOUNCE_MS)
            commit(draft.copy(note = note))
        }
    }
    DisposableEffect(Unit) {
        onDispose { if (note != draft.note) vm.saveEntry(draft.copy(note = note)) }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Section(stringResource(R.string.log_flow)) {
            FlowButtons(draft.flow) { commit(draft.copy(flow = it, note = note)) }
        }
        val shown = defaultCategories.filter { it.id !in settings.hiddenCategories }
        for (c in shown) {
            Section(stringByKey(categoryStringKey(c.id))) {
                CategoryChips(c.id, c.options, { stringByKey(optionStringKey(c.id, it)) }, draft) { commit(it.copy(note = note)) }
            }
        }
        // Custom categories: the stored label is the category id and each option shows as stored.
        for ((label, options) in settings.customCategories) {
            Section(label) { CategoryChips(label, options, { it }, draft) { commit(it.copy(note = note)) } }
        }
        Section(stringResource(R.string.log_note)) {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                placeholder = { Text(stringResource(R.string.log_note_hint), fontFamily = BodyFont) },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Palette.Accent,
                    unfocusedBorderColor = Palette.Outline,
                    focusedContainerColor = Palette.Card,
                    unfocusedContainerColor = Palette.Card,
                ),
            )
        }
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onSettings), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.log_categories_link), color = Palette.AccentText, fontFamily = BodyFont, fontSize = 14.sp)
        }
    }
}

@Composable
private fun CategoryChips(id: String, options: List<String>, label: @Composable (String) -> String, draft: DayEntry, onChange: (DayEntry) -> Unit) {
    TagChips(options, label, draft.tags[id].orEmpty()) { option ->
        val cur = draft.tags[id].orEmpty()
        val next = if (option in cur) cur - option else cur + option
        onChange(draft.copy(tags = if (next.isEmpty()) draft.tags - id else draft.tags + (id to next)))
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        content()
    }
}
