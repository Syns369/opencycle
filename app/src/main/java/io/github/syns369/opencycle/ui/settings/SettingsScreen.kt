// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.platform.LocalContext
import io.github.syns369.opencycle.core.model.AppLanguage
import io.github.syns369.opencycle.ui.Languages
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import io.github.syns369.opencycle.ui.report.ReportKind
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import io.github.syns369.opencycle.data.ThemeMode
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
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.ui.home.rememberTreePermission
import io.github.syns369.opencycle.ui.AppViewModel
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette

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
    var reportAsked by rememberSaveable { mutableStateOf(false) }
    var reportKind by rememberSaveable { mutableStateOf<ReportKind?>(null) }
    val reportBusy by sv.reportBusy.collectAsState()
    var confirmChange by rememberSaveable { mutableStateOf(false) }
    var themeAsked by rememberSaveable { mutableStateOf(false) }
    var languageAsked by rememberSaveable { mutableStateOf(false) }
    val language = Languages.current(LocalContext.current)
    val jsonSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportFormat.JSON.mime)) { sv.export(it, ExportFormat.JSON) }
    val csvSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportFormat.CSV.mime)) { sv.export(it, ExportFormat.CSV) }
    // The kind survives the system save dialog in reportKind; resources carry the app language into the PDF.
    val pdfSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        reportKind?.let { sv.exportPdf(uri, it, resources) }
        reportKind = null
    }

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
                SettingsRow(
                    stringResource(R.string.settings_report), stringResource(R.string.settings_report_sub),
                    onClick = { if (!reportBusy && sv.canExport()) reportAsked = true },
                    trailing = if (reportBusy) { { CircularProgressIndicator(Modifier.size(20.dp), color = Palette.Accent, strokeWidth = 2.dp) } } else null,
                )
                RowDivider()
                SettingsRow(stringResource(R.string.settings_categories), onClick = onCategories)
                RowDivider()
                SettingsSwitchRow(
                    stringResource(R.string.settings_alerts), stringResource(R.string.settings_alerts_sub),
                    checked = !settings.alertsDisabled,
                ) { sv.setAlertsEnabled(it) }
            }

            // Mockup Reglages: "Apparence" section, one row opening the theme choice (ReglagesTheme).
            SectionTitle(stringResource(R.string.settings_appearance))
            SettingsCard {
                SettingsRow(stringResource(R.string.settings_theme), stringResource(themeLabel(settings.themeMode)), onClick = { themeAsked = true })
                if (Languages.supported) {
                    RowDivider()
                    SettingsRow(stringResource(R.string.settings_language), languageName(language), onClick = { languageAsked = true })
                }
            }

            PrivacyFooter(stringResource(R.string.settings_footer))
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    ClueImportDialogs(clueUi, sv)
    if (themeAsked) {
        ChoiceDialog(
            stringResource(R.string.settings_theme),
            ThemeMode.entries.map { it to stringResource(themeLabel(it)) },
            settings.themeMode,
            onPick = { sv.setThemeMode(it); themeAsked = false },
            onDismiss = { themeAsked = false },
        )
    }
    if (languageAsked) LanguageDialog { languageAsked = false }
    if (exportAsked) {
        // One "Export unencrypted" row: the warning offers both formats.
        val launch = { format: ExportFormat ->
            exportAsked = false
            val name = "opencycle-export-${LocalDate.now()}.${format.extension}"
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
    if (reportAsked) {
        ReportDialog(
            onPick = { reportKind = it; reportAsked = false },
            onDismiss = { reportAsked = false },
        )
    }
    if (reportKind != null && !reportAsked) {
        // Same warning as the CSV/JSON export, then the save dialog.
        AlertDialog(
            onDismissRequest = { reportKind = null },
            title = { Text(stringResource(R.string.export_warning_title)) },
            text = { Text(stringResource(R.string.export_warning)) },
            confirmButton = {
                Row {
                    TextButton(onClick = { reportKind = null }) { Text(stringResource(R.string.common_cancel), color = Palette.InkSoft) }
                    TextButton(onClick = { pdfSaver.launch(resources.getString(R.string.report_file_name, LocalDate.now().toString())) }) {
                        Text(stringResource(R.string.common_ok), color = Palette.AccentText)
                    }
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

/** Folder name as the mockup writes it: "Syncthing / OpenCycle". */
@Composable
private fun folderLabel(treeUri: String?): String =
    (folderName(treeUri) ?: stringResource(R.string.settings_folder_unknown)).replace("/", " / ")

/** "primary:Syncthing/OpenCycle" -> "Syncthing/OpenCycle" (no IO: read from the tree URI itself). */
internal fun folderName(treeUri: String?): String? =
    treeUri?.let { Uri.parse(it).lastPathSegment }?.substringAfter(':')?.ifEmpty { null }

private fun themeLabel(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}

/** The two report formats, each a full-width row with its subtitle. */
@Composable
private fun ReportDialog(onPick: (ReportKind) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.report_choice_title)) },
        text = {
            Column {
                for ((kind, title, sub) in listOf(
                    Triple(ReportKind.MEDICAL, R.string.report_choice_medical, R.string.report_choice_medical_sub),
                    Triple(ReportKind.FULL, R.string.report_choice_full, R.string.report_choice_full_sub),
                )) {
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) { onPick(kind) }.padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(stringResource(title), color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Text(stringResource(sub), color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 13.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = Palette.InkSoft) }
        },
    )
}

/** Mockups ReglagesTheme / ReglagesLangue: radio rows (whole row is the 48 dp target), "Close". Picking applies at once. */
@Composable
internal fun <T> ChoiceDialog(title: String, options: List<Pair<T, String>>, selected: T, onPick: (T) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.selectableGroup()) {
                for ((value, label) in options) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                            .selectable(selected = value == selected, role = Role.RadioButton) { onPick(value) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = value == selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Palette.Accent))
                        Spacer(Modifier.width(14.dp))
                        Text(label, color = Palette.Ink, fontFamily = BodyFont, fontSize = 16.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_close), color = Palette.AccentText) }
        },
    )
}

/** Display name of a language: in its own language, except "follow the phone". */
@Composable
internal fun languageName(language: AppLanguage): String = when (language) {
    AppLanguage.SYSTEM -> stringResource(R.string.settings_theme_system)
    AppLanguage.EN -> "English"
    AppLanguage.FR -> "Français"
}

/** The language choice, shared by Settings and the setup wizard's first screen. */
@Composable
internal fun LanguageDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val current = remember { Languages.current(context) }
    ChoiceDialog(
        stringResource(R.string.settings_language),
        AppLanguage.entries.map { it to languageName(it) },
        current,
        onPick = { onDismiss(); if (it != current) Languages.set(context, it) },
        onDismiss = onDismiss,
    )
}
