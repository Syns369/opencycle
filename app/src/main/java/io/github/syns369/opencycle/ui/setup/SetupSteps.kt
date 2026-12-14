// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.setup

import androidx.compose.animation.Crossfade
import androidx.compose.ui.platform.LocalContext
import io.github.syns369.opencycle.ui.Languages
import io.github.syns369.opencycle.core.model.AppLanguage
import io.github.syns369.opencycle.core.model.languageFromTags
import androidx.compose.ui.platform.LocalConfiguration
import io.github.syns369.opencycle.ui.settings.LanguageDialog
import io.github.syns369.opencycle.ui.settings.languageName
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
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.ui.AppIcons
import io.github.syns369.opencycle.ui.theme.Palette

@Composable
internal fun WelcomeStep(onStart: () -> Unit, onRestore: () -> Unit) {
    var languageAsked by remember { mutableStateOf(false) }
    SetupPage(
        step = SetupStep.WELCOME,
        actions = {
            SetupPrimaryButton(stringResource(R.string.setup_start), onClick = onStart)
            SetupSecondaryButton(stringResource(R.string.welcome_restore), onClick = onRestore)
        },
    ) {
        // Mockup AssistantAccueil: language pill at the top right (Android 13+, see Languages).
        if (Languages.supported) {
            // The pill names the language the app shows now: "follow the phone" resolves to the phone's language
            // (English when the phone's language is not one the app has).
            val chosen = Languages.current(LocalContext.current)
            val shown = if (chosen != AppLanguage.SYSTEM) chosen
            else languageFromTags(LocalConfiguration.current.locales[0].toLanguageTag()).takeIf { it != AppLanguage.SYSTEM } ?: AppLanguage.EN
            val name = languageName(shown)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                LanguagePill(name, stringResource(R.string.language_a11y, name)) { languageAsked = true }
            }
        }
        SetupHeader(stringResource(R.string.welcome_title), stringResource(R.string.welcome_intro)) { Logo() }
    }
    if (languageAsked) LanguageDialog { languageAsked = false }
}

private const val PHRASE_CARD_MIN_DP = 176

@Composable
internal fun PhraseStep(setup: SetupViewModel) {
    LaunchedEffect(Unit) { setup.ensurePhrase() }
    val phrase by setup.phrase.collectAsState()
    val busy by setup.busy.collectAsState()
    val error by setup.stepError.collectAsState()
    var ack by remember { mutableStateOf(false) }
    SetupPage(
        step = SetupStep.PHRASE,
        actions = {
            SetupPrimaryButton(
                stringResource(R.string.setup_next),
                enabled = !busy && (phrase is PhraseState.Saved || (phrase is PhraseState.Ready && ack)),
            ) { setup.confirmPhrase() }
        },
    ) {
        SetupHeader(stringResource(R.string.welcome_phrase_title), icon = AppIcons.Key)
        // Fixed minimum height: loading -> ready (or failed) swaps the content without resizing the card.
        SetupCard(minHeight = PHRASE_CARD_MIN_DP.dp) {
            Crossfade(phrase, label = "phraseState") { p ->
            // Crossfade lays its content in a Box: wrap in a Column so stacked items don't overlap.
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            when (p) {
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
            }
        }
        error?.let { Text(stringResource(it), color = Palette.Error, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
internal fun DoneStep(setup: SetupViewModel, onFinished: () -> Unit) {
    val failed by setup.finishFailed.collectAsState()
    SetupPage(
        step = SetupStep.DONE,
        actions = { SetupPrimaryButton(stringResource(R.string.setup_open)) { setup.finish(onFinished) } },
    ) {
        SetupHeader(stringResource(R.string.setup_done_title), stringResource(R.string.setup_done_body), AppIcons.Check)
        if (failed) Text(stringResource(R.string.setup_finish_error), color = Palette.Error, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Logo() {
    val line = Palette.Line
    val accent = Palette.Accent
    val fertile = Palette.Fertile
    Canvas(Modifier.size(40.dp)) {
        val stroke = 6.dp.toPx()
        val r = 13f / 36f * size.width
        val tl = Offset(size.width / 2 - r, size.height / 2 - r)
        val sz = Size(2 * r, 2 * r)
        drawArc(line, 0f, 360f, false, tl, sz, style = Stroke(stroke))
        val sweep = 360f / 82f
        drawArc(accent, -90f, 22f * sweep, false, tl, sz, style = Stroke(stroke))
        drawArc(fertile, -90f + 34f * sweep, 26f * sweep, false, tl, sz, style = Stroke(stroke))
    }
}
