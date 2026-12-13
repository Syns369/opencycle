// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import org.openclue.R
import org.openclue.ui.home.rememberTreePermission
import org.openclue.ui.AppViewModel
import org.openclue.ui.theme.BodyFont
import org.openclue.ui.theme.Palette

@Composable
fun SettingsScreen(
    vm: AppViewModel,
    sv: SettingsViewModel,
    onRestore: () -> Unit,
    onPhrase: () -> Unit,
    onCategories: () -> Unit,
) {
    val settings by vm.settings.collectAsState()
    val backingUp by sv.backingUp.collectAsState()
    val resources = LocalResources.current
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        sv.messageEvents.collect { snackbar.showSnackbar(resources.getString(it)) }
    }

    var enableAfterPick by rememberSaveable { mutableStateOf(false) }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) sv.setFolder(uri, enableAfterPick)
        enableAfterPick = false
    }
    var exportAsked by rememberSaveable { mutableStateOf(false) }
    var confirmChange by rememberSaveable { mutableStateOf(false) }
    val jsonSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportFormat.JSON.mime)) { sv.export(it, ExportFormat.JSON) }
    val csvSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportFormat.CSV.mime)) { sv.export(it, ExportFormat.CSV) }

    val clueUi by sv.clueState.collectAsState()
    val clueOpener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { sv.startClueImport(it) }
    LaunchedEffect(Unit) {
        sv.clueDoneEvents.collect { snackbar.showSnackbar(
                resources.getQuantityString(R.plurals.import_done, it.days, it.days) +
                    if (it.skipped > 0) " " + resources.getQuantityString(R.plurals.import_done_skipped, it.skipped, it.skipped) else "",
            ) }
    }

    val hasFolder = settings.backupTreeUri != null
    val accessOk = hasFolder && rememberTreePermission(settings.backupTreeUri)

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ScreenTitle(stringResource(R.string.settings_title), Modifier.padding(bottom = 4.dp))

            SectionTitle(stringResource(R.string.settings_backups), first = true)
            BackupStatusCard(
                lastOk = settings.lastBackupOk,
                folder = if (hasFolder) folderLabel(settings.backupTreeUri) else null,
                backingUp = backingUp,
                onBackup = { sv.backupNow() },
            )
            SettingsCard {
                SettingsSwitchRow(
                    stringResource(R.string.settings_auto), stringResource(R.string.settings_auto_sub),
                    checked = settings.autoBackup && hasFolder,
                ) { on ->
                    if (on && !accessOk) {
                        enableAfterPick = true
                        folderPicker.launch(null)
                    } else {
                        sv.setAutoBackup(on)
                    }
                }
                RowDivider()
                SettingsRow(
                    title = stringResource(R.string.settings_folder_title),
                    subtitle = when {
                        !hasFolder -> stringResource(R.string.settings_folder_none)
                        !accessOk -> stringResource(R.string.banner_backup_no_access)
                        else -> folderLabel(settings.backupTreeUri)
                    },
                    onClick = { folderPicker.launch(null) },
                ) {
                    Text(
                        stringResource(if (hasFolder) R.string.settings_folder_change else R.string.settings_folder_choose),
                        color = Palette.AccentText, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                    )
                }
                RowDivider()
                SettingsRow(stringResource(R.string.settings_restore), stringResource(R.string.settings_restore_sub), onClick = onRestore)
            }

            SectionTitle(stringResource(R.string.settings_phrase))
            SettingsCard {
                SettingsRow(stringResource(R.string.settings_phrase_change), onClick = { confirmChange = true })
            }

            SectionTitle(stringResource(R.string.settings_data))
            SettingsCard {
                SettingsRow(stringResource(R.string.settings_import_clue), stringResource(R.string.settings_import_clue_sub), onClick = { clueOpener.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/json", "application/octet-stream")) })
                RowDivider()
                SettingsRow(stringResource(R.string.settings_export), stringResource(R.string.settings_export_sub), onClick = { if (sv.canExport()) exportAsked = true })
                RowDivider()
                SettingsRow(stringResource(R.string.settings_categories), onClick = onCategories)
                RowDivider()
                SettingsSwitchRow(
                    stringResource(R.string.settings_alerts), stringResource(R.string.settings_alerts_sub),
                    checked = !settings.alertsDisabled,
                ) { sv.setAlertsEnabled(it) }
            }

            PrivacyFooter(stringResource(R.string.settings_footer))
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    ClueImportDialogs(clueUi, sv)
    if (exportAsked) {
        // One "Export unencrypted" row: the warning offers both formats.
        val launch = { format: ExportFormat ->
            exportAsked = false
            val name = "openclue-export-${LocalDate.now()}.${format.extension}"
            if (format == ExportFormat.JSON) jsonSaver.launch(name) else csvSaver.launch(name)
        }
        AlertDialog(
            onDismissRequest = { exportAsked = false },
            title = { Text(stringResource(R.string.export_warning_title)) },
            text = { Text(stringResource(R.string.export_warning)) },
            confirmButton = {
                Row {
                    TextButton(onClick = { exportAsked = false }) { Text(stringResource(R.string.common_cancel), color = Palette.InkSoft) }
                    TextButton(onClick = { launch(ExportFormat.CSV) }) { Text(stringResource(R.string.settings_export_csv), color = Palette.AccentText) }
                    TextButton(onClick = { launch(ExportFormat.JSON) }) { Text(stringResource(R.string.settings_export_json), color = Palette.AccentText) }
                }
            },
        )
    }
    if (confirmChange) {
        ChangePhraseDialog(
            onConfirm = {
                confirmChange = false
                sv.changePhrase()
                onPhrase()
            },
            onDismiss = { confirmChange = false },
        )
    }
}

/** Folder name as the mockup writes it: "Syncthing / OpenClue". */
@Composable
private fun folderLabel(treeUri: String?): String =
    (folderName(treeUri) ?: stringResource(R.string.settings_folder_unknown)).replace("/", " / ")

/** "primary:Syncthing/OpenClue" -> "Syncthing/OpenClue" (no IO: read from the tree URI itself). */
internal fun folderName(treeUri: String?): String? =
    treeUri?.let { Uri.parse(it).lastPathSegment }?.substringAfter(':')?.ifEmpty { null }
