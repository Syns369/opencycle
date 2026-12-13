// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.setup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.openclue.R
import org.openclue.ui.AppViewModel
import org.openclue.ui.settings.ClueImportDialogs
import org.openclue.ui.settings.SettingsViewModel
import org.openclue.ui.settings.folderName
import org.openclue.ui.theme.Palette

@Composable
internal fun BackupStep(vm: AppViewModel, sv: SettingsViewModel, state: SetupState, onBack: () -> Unit, onNext: () -> Unit, onLater: () -> Unit) {
    val settings by vm.settings.collectAsState()
    val hasFolder = settings.backupTreeUri != null
    // First folder pick turns the daily backup on; changing the folder later keeps the user's choice.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) sv.setFolder(uri, enableAuto = !hasFolder)
    }
    var error by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(Unit) { sv.messageEvents.collect { error = it } }
    SetupPage(
        pageIndex = state.pageIndex,
        onBack = if (state.showBackArrow) ({ onBack() }) else null,
        actions = {
            SetupPrimaryButton(stringResource(R.string.setup_next), enabled = hasFolder, onClick = onNext)
            SetupSecondaryButton(stringResource(R.string.setup_skip), onClick = onLater)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.setup_backup_title), style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(R.string.setup_backup_intro), style = MaterialTheme.typography.bodyLarge, color = Palette.InkSoft)
        }
        SetupCard {
            if (hasFolder) {
                Text(
                    stringResource(R.string.settings_folder, folderName(settings.backupTreeUri) ?: stringResource(R.string.settings_folder_unknown)),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            SetupSecondaryButton(stringResource(if (hasFolder) R.string.setup_folder_change else R.string.setup_folder_choose)) {
                picker.launch(null)
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.setup_auto), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(
                    checked = settings.autoBackup && hasFolder,
                    onCheckedChange = { sv.setAutoBackup(it) },
                    enabled = hasFolder,
                    colors = SwitchDefaults.colors(checkedTrackColor = Palette.Accent),
                )
            }
        }
        error?.let { Text(stringResource(it), color = Palette.Error, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
internal fun ImportStep(setup: SetupViewModel, sv: SettingsViewModel, state: SetupState, onBack: () -> Unit, onNext: () -> Unit, onSkip: () -> Unit) {
    val resources = LocalResources.current
    val clueUi by sv.clueState.collectAsState()
    val result by setup.importResult.collectAsState()
    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { sv.startClueImport(it) }
    LaunchedEffect(Unit) {
        sv.clueDoneEvents.collect {
            setup.setImportResult(resources.getQuantityString(R.plurals.import_done, it.days, it.days) +
                if (it.skipped > 0) " " + resources.getQuantityString(R.plurals.import_done_skipped, it.skipped, it.skipped) else "",
            )
        }
    }
    val done = result
    SetupPage(
        pageIndex = state.pageIndex,
        onBack = if (state.showBackArrow) ({ onBack() }) else null,
        actions = {
            if (done != null) {
                SetupPrimaryButton(stringResource(R.string.setup_next), onClick = onNext)
            } else {
                SetupPrimaryButton(stringResource(R.string.setup_import_button)) {
                    opener.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/json", "application/octet-stream"))
                }
                SetupSecondaryButton(stringResource(R.string.setup_skip), onClick = onSkip)
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.setup_import_title), style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(R.string.setup_import_intro), style = MaterialTheme.typography.bodyLarge, color = Palette.InkSoft)
        }
        if (done != null) SetupCard { Text(done, style = MaterialTheme.typography.bodyLarge) }
    }
    ClueImportDialogs(clueUi, sv)
}
