// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.ui.formatLong
import io.github.syns369.opencycle.ui.theme.Palette

/** A radio row; the whole row is the touch target (48 dp min), pill-free like the other dialog rows. */
@Composable
private fun ChoiceRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Palette.Accent))
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
}

/** The dialogs of the "Import from Clue" flow: password, working, preview, error. */
@Composable
fun ClueImportDialogs(state: ClueUi, sv: SettingsViewModel) {
    when (state) {
        ClueUi.Idle -> Unit
        ClueUi.Working -> AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            text = { CircularProgressIndicator(color = Palette.Accent) },
        )
        is ClueUi.NeedsPassword -> {
            // Not saveable: the password must not survive process death or rotation snapshots.
            var password by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { password = ""; sv.cancelClueImport() },
                title = { Text(stringResource(R.string.import_password_title)) },
                text = {
                    Column {
                        Text(stringResource(R.string.import_password_body))
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            singleLine = true,
                            isError = state.wrong,
                            supportingText = if (state.wrong) ({ Text(stringResource(R.string.import_password_wrong)) }) else null,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = password.isNotEmpty(),
                        onClick = {
                            val chars = password.toCharArray()
                            password = ""
                            sv.submitClueImport(chars)
                        },
                    ) { Text(stringResource(R.string.import_password_open), color = Palette.AccentText) }
                },
                dismissButton = {
                    TextButton(onClick = { password = ""; sv.cancelClueImport() }) { Text(stringResource(R.string.common_cancel), color = Palette.InkSoft) }
                },
            )
        }
        is ClueUi.Preview -> {
            var showClue by rememberSaveable { mutableStateOf(true) }
            AlertDialog(
            onDismissRequest = { sv.cancelClueImport() },
            title = { Text(stringResource(R.string.import_preview_title)) },
            text = {
                Column {
                    Text(
                        pluralStringResource(R.plurals.import_preview, state.days, state.days, formatLong(state.first), formatLong(state.last)) +
                            (if (state.otherCategories > 0) " " + pluralStringResource(R.plurals.import_preview_categories, state.otherCategories, state.otherCategories) else "") +
                            if (state.skipped > 0) "\n" + pluralStringResource(R.plurals.import_preview_skipped, state.skipped, state.skipped) else "",
                    )
                    if (state.hasClueOptions) {
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(R.string.import_clue_options_head), fontWeight = FontWeight.SemiBold)
                        Column(Modifier.selectableGroup()) {
                            ChoiceRow(stringResource(R.string.import_clue_options_add), showClue) { showClue = true }
                            ChoiceRow(stringResource(R.string.import_clue_options_stats), !showClue) { showClue = false }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { sv.confirmClueImport(if (state.hasClueOptions) showClue else null) }) { Text(stringResource(R.string.import_confirm), color = Palette.AccentText) }
            },
            dismissButton = {
                TextButton(onClick = { sv.cancelClueImport() }) { Text(stringResource(R.string.common_cancel), color = Palette.InkSoft) }
            },
            )
        }
        is ClueUi.Failed -> AlertDialog(
            onDismissRequest = { sv.cancelClueImport() },
            title = { Text(stringResource(R.string.import_failed_title)) },
            text = { Text(stringResource(state.message)) },
            confirmButton = {
                TextButton(onClick = { sv.cancelClueImport() }) { Text(stringResource(R.string.common_ok), color = Palette.AccentText) }
            },
        )
    }
}
