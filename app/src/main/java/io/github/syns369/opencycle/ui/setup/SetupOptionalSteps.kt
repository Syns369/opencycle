// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.setup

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
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.ui.AppIcons
import io.github.syns369.opencycle.ui.AppViewModel
import io.github.syns369.opencycle.ui.home.rememberTreePermission
import io.github.syns369.opencycle.ui.settings.ClueImportDialogs
import io.github.syns369.opencycle.ui.settings.SettingsViewModel
import io.github.syns369.opencycle.ui.settings.folderName
import io.github.syns369.opencycle.ui.theme.Palette

@Composable
internal fun BackupStep(vm: AppViewModel, sv: SettingsViewModel, onNext: () -> Unit, onLater: () -> Unit) {
    val settings by vm.settings.collectAsState()
    val hasFolder = settings.backupTreeUri != null
    // After a restore the folder comes back from the backup, but Android's access to it does not: ask again.
    val accessOk = hasFolder && rememberTreePermission(settings.backupTreeUri)
    // First folder pick turns the daily backup on; changing the folder later keeps the user's choice.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) sv.setFolder(uri, enableAuto = !hasFolder)
    }
    var error by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(Unit) { sv.messageEvents.collect { error = it } }
    SetupPage(
        step = SetupStep.BACKUPS,
        actions = {
            SetupPrimaryButton(stringResource(R.string.setup_next), enabled = accessOk, onClick = onNext)
            SetupSecondaryButton(stringResource(R.string.setup_skip), onClick = onLater)
        },
    ) {
        SetupHeader(stringResource(R.string.setup_backup_title), stringResource(R.string.setup_backup_intro), AppIcons.Folder)
        SetupCard {
            val folder = folderName(settings.backupTreeUri) ?: stringResource(R.string.settings_folder_unknown)
            if (hasFolder && !accessOk) {
                Text(stringResource(R.string.setup_folder_lost, folder), style = MaterialTheme.typography.bodyLarge, color = Palette.Error)
            }
            // Chosen folder: the button stays tinted and shows its name (mockup AssistantSauvegardesChoisi); tapping it changes folder.
            SetupOutlinedButton(
                text = if (accessOk) folder else stringResource(R.string.setup_folder_choose),
                icon = AppIcons.Folder,
                selected = accessOk,
                description = if (accessOk) stringResource(R.string.setup_folder_chosen_a11y, folder) else null,
            ) {
                picker.launch(null)
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.setup_auto), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(
                    checked = settings.autoBackup && accessOk,
                    onCheckedChange = { sv.setAutoBackup(it) },
                    enabled = accessOk,
                    colors = SwitchDefaults.colors(checkedTrackColor = Palette.Accent),
                )
            }
        }
        error?.let { Text(stringResource(it), color = Palette.Error, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
internal fun ImportStep(setup: SetupViewModel, sv: SettingsViewModel, onNext: () -> Unit, onSkip: () -> Unit) {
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
        step = SetupStep.IMPORT,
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
        SetupHeader(stringResource(R.string.setup_import_title), stringResource(R.string.setup_import_intro), AppIcons.Import)
        if (done != null) SetupCard { Text(done, style = MaterialTheme.typography.bodyLarge) }
    }
    ClueImportDialogs(clueUi, sv)
}
