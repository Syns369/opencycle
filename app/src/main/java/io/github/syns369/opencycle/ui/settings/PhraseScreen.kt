// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.ui.setup.PhraseReveal
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette

/**
 * Shows a NEW phrase once (hidden until tapped, Print / Copy, "I have saved it"). The phrase is never stored,
 * so leaving without confirming keeps phraseSaved = false and Home offers to generate another one.
 */
@Composable
fun PhraseScreen(sv: SettingsViewModel, onBack: () -> Unit, onSaved: () -> Unit) {
    val state by sv.phrase.collectAsState()
    var ack by rememberSaveable { mutableStateOf(false) }
    // The words live in the ViewModel (they survive rotation) and are dropped only on an explicit leave.
    val leave = { sv.forgetPhrase(); onBack() }
    BackHandler(onBack = leave)
    Column(
        Modifier.fillMaxSize().background(Palette.Background).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        ScreenTitle(stringResource(R.string.phrase_title))
        Column(
            Modifier.fillMaxWidth().background(Palette.Card, RoundedCornerShape(18.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (val s = state) {
                is PhraseUi.Shown -> PhraseReveal(s.words, ack, { ack = it }, stringResource(R.string.phrase_changed_note))
                PhraseUi.Failed -> Text(stringResource(R.string.phrase_error), color = Palette.Error, style = MaterialTheme.typography.bodyMedium)
                PhraseUi.Hidden -> {
                    Text(stringResource(R.string.phrase_gone), style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = { sv.changePhrase() }) { Text(stringResource(R.string.phrase_generate)) }
                }
                PhraseUi.Loading -> Row(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                    Text(stringResource(R.string.phrase_loading), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Button(
            onClick = {
                sv.markPhraseSaved()
                sv.forgetPhrase()
                onSaved()
            },
            enabled = state is PhraseUi.Shown && ack,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Palette.Accent, contentColor = Color.White),
        ) { Text(stringResource(R.string.common_done), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, fontFamily = BodyFont) }
        OutlinedButton(onClick = leave, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(24.dp)) {
            Text(stringResource(R.string.log_back), color = Palette.Ink, fontFamily = BodyFont)
        }
    }
}

/** Confirmation before a new phrase is generated (from Settings, and from the Home banner). */
@Composable
fun ChangePhraseDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.phrase_change_title)) },
        text = { Text(stringResource(R.string.phrase_change_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.phrase_change_confirm), color = Palette.AccentText) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = Palette.InkSoft) } },
    )
}
