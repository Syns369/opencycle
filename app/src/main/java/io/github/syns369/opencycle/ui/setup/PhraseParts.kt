// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.setup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.ui.AppIcons
import io.github.syns369.opencycle.ui.onboarding.SensitiveClipboard
import io.github.syns369.opencycle.ui.onboarding.printPhrase
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette

/**
 * The recovery phrase, hidden until the user taps "Show my recovery phrase" (nobody looking at the screen sees
 * it by default). Once shown: the words, Print / Copy, [note] and the "I have saved it" checkbox.
 * The reveal state is deliberately not saved, so a recreated screen hides the words again.
 */
@Composable
fun PhraseReveal(words: List<String>, acknowledged: Boolean, onAcknowledged: (Boolean) -> Unit, note: String) {
    var shown by remember { mutableStateOf(false) }
    if (!shown) {
        Text(stringResource(R.string.phrase_once_note), style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft)
        Button(
            onClick = { shown = true },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Palette.AccentTint, contentColor = Palette.AccentDeep),
        ) { Text(stringResource(R.string.phrase_show), style = MaterialTheme.typography.labelLarge) }
        return
    }
    PhraseBlock(words)
    Text(note, style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
            .toggleable(value = acknowledged, role = Role.Checkbox, onValueChange = onAcknowledged),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Checkbox(
            checked = acknowledged, onCheckedChange = null,
            colors = CheckboxDefaults.colors(checkedColor = Palette.Accent),
        )
        Text(stringResource(R.string.phrase_ack), style = MaterialTheme.typography.bodyLarge)
    }
}

/** The 6-word grid plus the Print and Copy buttons. */
@Composable
internal fun PhraseBlock(words: List<String>) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    val title = stringResource(R.string.print_title)
    val job = stringResource(R.string.print_job_name)
    val label = stringResource(R.string.clip_label)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        words.chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEachIndexed { col, w ->
                    val n = row * 2 + col + 1
                    val desc = stringResource(R.string.welcome_word_description, n, w)
                    Row(
                        Modifier
                            .weight(1f)
                            .background(Palette.Chip, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                            .semantics(mergeDescendants = true) { contentDescription = desc },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("$n", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Palette.InkMuted, fontFamily = BodyFont)
                        Text(w, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, fontFamily = BodyFont, color = Palette.Ink)
                    }
                }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { printPhrase(context, job, title, words) },
            modifier = Modifier.weight(1f).height(44.dp),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Palette.AccentTint, contentColor = Palette.AccentDeep),
        ) {
            Icon(AppIcons.Print, null, Modifier.size(20.dp))
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.welcome_print), style = MaterialTheme.typography.labelLarge)
        }
        OutlinedButton(
            onClick = {
                SensitiveClipboard.copy(context, label, words.joinToString(" "))
                copied = true
            },
            modifier = Modifier.weight(1f).height(44.dp),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, Palette.Outline),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Palette.Ink),
        ) {
            Icon(AppIcons.Copy, null, Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(
                stringResource(if (copied) R.string.welcome_copied else R.string.welcome_copy),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
