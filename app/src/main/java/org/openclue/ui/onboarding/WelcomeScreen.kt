// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.onboarding

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.openclue.R
import org.openclue.ui.AppIcons
import org.openclue.ui.AppViewModel
import org.openclue.ui.WelcomeState
import org.openclue.ui.theme.BodyFont
import org.openclue.ui.theme.Palette

@Composable
fun WelcomeScreen(vm: AppViewModel, onContinue: () -> Unit, onRestore: () -> Unit) {
    LaunchedEffect(Unit) { vm.ensureVault() }
    val state by vm.welcome.collectAsState()
    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Logo()
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.welcome_title), style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(R.string.welcome_intro), style = MaterialTheme.typography.bodyLarge, color = Palette.InkSoft)
        }
        Column(
            Modifier.fillMaxWidth().background(Palette.Card, RoundedCornerShape(18.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.welcome_phrase_title), style = MaterialTheme.typography.titleMedium)
            when (val s = state) {
                is WelcomeState.Ready -> PhraseBlock(s.words)
                WelcomeState.Creating -> Row(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                    Text(stringResource(R.string.welcome_creating), style = MaterialTheme.typography.bodyMedium)
                }
                WelcomeState.Failed -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.welcome_error), color = Palette.Error, style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = { vm.ensureVault() }) { Text(stringResource(R.string.welcome_retry)) }
                }
            }
            Text(stringResource(R.string.welcome_note), style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = {
                    vm.forgetWords()
                    onContinue()
                },
                enabled = state is WelcomeState.Ready,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Accent, contentColor = Color.White),
            ) { Text(stringResource(R.string.welcome_continue), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, fontFamily = BodyFont) }
            Text(
                stringResource(R.string.welcome_restore),
                modifier = Modifier.clickable(onClick = onRestore).padding(12.dp),
                color = Palette.AccentText,
                fontFamily = BodyFont,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
            )
        }
    }
}

@Composable
private fun PhraseBlock(words: List<String>) {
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
                        Text(w, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, fontFamily = BodyFont)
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
            Icon(AppIcons.Print, null, Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.welcome_print), style = MaterialTheme.typography.labelLarge)
        }
        OutlinedButton(
            onClick = {
                copySensitive(context, label, words.joinToString(" "))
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

private const val IS_SENSITIVE_KEY = "android.content.extra.IS_SENSITIVE"

private fun copySensitive(context: Context, label: String, text: String) {
    val clip = ClipData.newPlainText(label, text)
    val key = if (Build.VERSION.SDK_INT >= 33) android.content.ClipDescription.EXTRA_IS_SENSITIVE else IS_SENSITIVE_KEY
    clip.description.extras = PersistableBundle().apply { putBoolean(key, true) }
    val cm = context.applicationContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(clip)
    // Clear after 60 s, but only if the clipboard still holds our phrase.
    Handler(Looper.getMainLooper()).postDelayed({
        val held = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
        if (held == text) {
            if (Build.VERSION.SDK_INT >= 28) cm.clearPrimaryClip() else cm.setPrimaryClip(ClipData.newPlainText("", ""))
        }
    }, CLIP_CLEAR_MS)
}

private const val CLIP_CLEAR_MS = 60_000L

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
