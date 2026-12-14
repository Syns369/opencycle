// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.onboarding

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.ui.AppIcons
import io.github.syns369.opencycle.ui.AppViewModel
import io.github.syns369.opencycle.ui.RestoreState
import io.github.syns369.opencycle.ui.theme.Palette

@Composable
fun RestoreScreen(vm: AppViewModel, onBack: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val state by vm.restoreState.collectAsState()
    var uriText by rememberSaveable { mutableStateOf<String?>(null) }
    var phrase by remember { mutableStateOf("") }
    val uri = uriText?.let(Uri::parse)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            uriText = picked.toString()
            vm.clearRestoreError()
        }
    }
    val fileName = remember(uriText) { uri?.let { displayName(context, it) } }
    LaunchedEffect(Unit) { vm.resetRestore() }
    LaunchedEffect(Unit) {
        vm.restoreDoneEvents.collect {
            phrase = ""
            onDone()
        }
    }
    val working = state is RestoreState.Working
    val entries by vm.entries.collectAsState()
    val unreadable by vm.dataUnreadable.collectAsState()
    var confirming by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(AppIcons.Back, stringResource(R.string.restore_back), Modifier.size(24.dp))
        }
        Text(stringResource(R.string.restore_title), style = MaterialTheme.typography.headlineLarge)
        Text(stringResource(R.string.restore_intro), style = MaterialTheme.typography.bodyLarge, color = Palette.InkSoft)
        OutlinedButton(
            onClick = { picker.launch(arrayOf("*/*")) },
            enabled = !working,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Palette.Outline),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Palette.Ink),
        ) { Text(stringResource(R.string.restore_pick_file), style = MaterialTheme.typography.labelLarge) }
        if (fileName != null) {
            Text(stringResource(R.string.restore_file_chosen, fileName), style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft)
        }
        OutlinedTextField(
            value = phrase,
            onValueChange = {
                phrase = it
                vm.clearRestoreError()
            },
            label = { Text(stringResource(R.string.restore_phrase_label)) },
            enabled = !working,
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = VisualTransformation.None,
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = ImeAction.Done),
        )
        (state as? RestoreState.Failed)?.let {
            Text(stringResource(it.message), color = Palette.Error, style = MaterialTheme.typography.bodyMedium)
        }
        Button(
            onClick = {
                // Something is stored here: the user must agree to lose it first.
                if (uri != null && (entries.isNotEmpty() || unreadable)) confirming = true else vm.restore(uri, phrase)
            },
            enabled = !working,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Palette.Accent, contentColor = Color.White),
        ) {
            Text(
                stringResource(if (working) R.string.restore_working else R.string.restore_button),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            text = { Text(stringResource(R.string.restore_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirming = false
                    vm.restore(uri, phrase)
                }) { Text(stringResource(R.string.restore_button), color = Palette.AccentText) }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text(stringResource(R.string.common_cancel), color = Palette.InkSoft) }
            },
        )
    }
}

private fun displayName(context: android.content.Context, uri: Uri): String? = try {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    } ?: uri.lastPathSegment
} catch (_: Exception) {
    uri.lastPathSegment
}
