// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.settings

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.openclue.R
import org.openclue.ui.theme.BodyFont
import org.openclue.ui.theme.Palette
import org.openclue.ui.onboarding.PhraseBlock

/** Shows the 6 words (Print / Copy as on Welcome); after "Change phrase" it also explains old backups. */
@Composable
fun PhraseScreen(sv: SettingsViewModel, onBack: () -> Unit, onSaved: () -> Unit) {
    val state by sv.phrase.collectAsState()
    LaunchedEffect(Unit) { if (sv.phrase.value == PhraseUi.Hidden) sv.showPhrase() }
    DisposableEffect(Unit) { onDispose { sv.forgetPhrase() } }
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
                is PhraseUi.Shown -> {
                    PhraseBlock(s.words)
                    Text(
                        stringResource(if (s.changed) R.string.phrase_changed_note else R.string.welcome_note),
                        style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft,
                    )
                }
                PhraseUi.Failed -> Text(stringResource(R.string.phrase_error), color = Palette.Error, style = MaterialTheme.typography.bodyMedium)
                else -> Row(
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
                onSaved()
            },
            enabled = state is PhraseUi.Shown,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Palette.Accent, contentColor = Color.White),
        ) { Text(stringResource(R.string.phrase_done), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, fontFamily = BodyFont) }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(24.dp)) {
            Text(stringResource(R.string.log_back), color = Palette.Ink, fontFamily = BodyFont)
        }
    }
}
