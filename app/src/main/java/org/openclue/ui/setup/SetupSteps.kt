// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.setup

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.openclue.R
import org.openclue.ui.theme.Palette

@Composable
internal fun WelcomeStep(onStart: () -> Unit, onRestore: () -> Unit) = SetupPage(
    pageIndex = 0,
    actions = {
        SetupPrimaryButton(stringResource(R.string.setup_start), onClick = onStart)
        SetupSecondaryButton(stringResource(R.string.welcome_restore), onClick = onRestore)
    },
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Logo()
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.welcome_title), style = MaterialTheme.typography.headlineLarge)
        Text(stringResource(R.string.welcome_intro), style = MaterialTheme.typography.bodyLarge, color = Palette.InkSoft)
    }
}

@Composable
internal fun PhraseStep(setup: SetupViewModel, state: SetupState) {
    LaunchedEffect(Unit) { setup.ensurePhrase() }
    val phrase by setup.phrase.collectAsState()
    val busy by setup.busy.collectAsState()
    val error by setup.stepError.collectAsState()
    var ack by remember { mutableStateOf(false) }
    SetupPage(
        pageIndex = state.pageIndex,
        onBack = if (state.showBackArrow) ({ setup.dispatch(SetupAction.Back) }) else null,
        actions = {
            SetupPrimaryButton(
                stringResource(R.string.setup_next),
                enabled = !busy && (phrase is PhraseState.Saved || (phrase is PhraseState.Ready && ack)),
            ) { setup.confirmPhrase() }
        },
    ) {
        Text(stringResource(R.string.welcome_phrase_title), style = MaterialTheme.typography.headlineLarge)
        SetupCard {
            when (val p = phrase) {
                is PhraseState.Ready -> PhraseReveal(p.words, ack, { ack = it }, stringResource(R.string.welcome_note))
                PhraseState.Saved -> Text(stringResource(R.string.phrase_already_saved), style = MaterialTheme.typography.bodyMedium)
                PhraseState.Failed -> {
                    Text(stringResource(R.string.welcome_error), color = Palette.Error, style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = { setup.ensurePhrase() }) { Text(stringResource(R.string.welcome_retry)) }
                }
                else -> Row(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                    Text(stringResource(R.string.welcome_creating), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        error?.let { Text(stringResource(it), color = Palette.Error, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
internal fun DoneStep(setup: SetupViewModel, onFinished: () -> Unit) {
    val failed by setup.finishFailed.collectAsState()
    SetupPage(
        pageIndex = 4,
        actions = { SetupPrimaryButton(stringResource(R.string.setup_open)) { setup.finish(onFinished) } },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.setup_done_title), style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(R.string.setup_done_body), style = MaterialTheme.typography.bodyLarge, color = Palette.InkSoft)
        }
        if (failed) Text(stringResource(R.string.setup_finish_error), color = Palette.Error, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Logo() {
    Canvas(Modifier.size(36.dp)) {
        val stroke = 6.dp.toPx()
        val r = 13f / 36f * size.width
        val tl = Offset(size.width / 2 - r, size.height / 2 - r)
        val sz = Size(2 * r, 2 * r)
        drawArc(Color(0xFFEDE4DE), 0f, 360f, false, tl, sz, style = Stroke(stroke))
        val sweep = 360f / 82f
        drawArc(Palette.Accent, -90f, 22f * sweep, false, tl, sz, style = Stroke(stroke))
        drawArc(Palette.Fertile, -90f + 34f * sweep, 26f * sweep, false, tl, sz, style = Stroke(stroke))
    }
}
