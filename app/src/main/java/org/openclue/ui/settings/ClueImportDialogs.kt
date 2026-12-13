// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.settings

import androidx.compose.foundation.layout.Column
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
import org.openclue.R
import org.openclue.ui.formatLong
import org.openclue.ui.theme.Palette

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
        is ClueUi.Preview -> AlertDialog(
            onDismissRequest = { sv.cancelClueImport() },
            title = { Text(stringResource(R.string.import_preview_title)) },
            text = {
                Text(
                    pluralStringResource(R.plurals.import_preview, state.days, state.days, formatLong(state.first), formatLong(state.last)) +
                        (if (state.otherCategories > 0) " " + pluralStringResource(R.plurals.import_preview_categories, state.otherCategories, state.otherCategories) else "") +
                        if (state.skipped > 0) "\n" + pluralStringResource(R.plurals.import_preview_skipped, state.skipped, state.skipped) else "",
                )
            },
            confirmButton = {
                TextButton(onClick = { sv.confirmClueImport() }) { Text(stringResource(R.string.import_confirm), color = Palette.AccentText) }
            },
            dismissButton = {
                TextButton(onClick = { sv.cancelClueImport() }) { Text(stringResource(R.string.common_cancel), color = Palette.InkSoft) }
            },
        )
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
