// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.settings

import android.app.Application
import android.content.res.Resources
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.syns369.opencycle.OpenCycleApp
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.backup.BackupResult
import io.github.syns369.opencycle.backup.BackupRunner
import io.github.syns369.opencycle.backup.BackupScheduler
import io.github.syns369.opencycle.backup.ignoring
import io.github.syns369.opencycle.core.model.CategoryCheck
import io.github.syns369.opencycle.core.model.validateCustomCategory
import io.github.syns369.opencycle.core.report.fullReport
import io.github.syns369.opencycle.core.report.medicalReport
import io.github.syns369.opencycle.data.Settings
import io.github.syns369.opencycle.ui.report.ReportKind
import io.github.syns369.opencycle.ui.report.writeFullPdf
import io.github.syns369.opencycle.ui.report.writeMedicalPdf
import io.github.syns369.opencycle.importer.ClueImportResult
import io.github.syns369.opencycle.importer.ClueNoteLabels
import io.github.syns369.opencycle.importer.NotAClueExportException
import io.github.syns369.opencycle.importer.WrongPasswordException
import io.github.syns369.opencycle.importer.openClueZip
import io.github.syns369.opencycle.importer.parseClueMeasurements
import java.time.LocalDate

sealed interface PhraseUi {
    data object Hidden : PhraseUi
    data object Loading : PhraseUi
    data class Shown(val words: List<String>) : PhraseUi
    data object Failed : PhraseUi
}

enum class ExportFormat(val mime: String, val extension: String) {
    JSON("application/json", "json"),
    CSV("text/csv", "csv"),
}

sealed interface ClueUi {
    data object Idle : ClueUi
    data object Working : ClueUi
    data class NeedsPassword(val wrong: Boolean) : ClueUi
    data class Preview(
        val days: Int, val first: LocalDate, val last: LocalDate, val otherCategories: Int, val skipped: Int,
        /** The export has options or categories OpenCycle lacks: ask whether they appear on the log screen. */
        val hasClueOptions: Boolean = false,
    ) : ClueUi
    data class Failed(val message: Int) : ClueUi
}

/** One-shot result of a Clue import. */
data class ClueDone(val days: Int, val skipped: Int)

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val clue = app as OpenCycleApp
    private val repo = clue.repository
    private val resolver get() = getApplication<Application>().contentResolver

    private val _backingUp = MutableStateFlow(false)
    val backingUp: StateFlow<Boolean> = _backingUp

    private val _phrase = MutableStateFlow<PhraseUi>(PhraseUi.Hidden)
    val phrase: StateFlow<PhraseUi> = _phrase

    private val _clue = MutableStateFlow<ClueUi>(ClueUi.Idle)
    val clueState: StateFlow<ClueUi> = _clue
    private var clueUri: Uri? = null
    private var clueResult: ClueImportResult? = null
    private val clueDone = Channel<ClueDone>(Channel.BUFFERED)

    /** One-shot: emits once per finished Clue import. */
    val clueDoneEvents = clueDone.receiveAsFlow()

    /** Picked file: tries it without a password; asks for one when the zip is encrypted. */
    fun startClueImport(uri: Uri?) {
        if (uri == null) return
        clueUri = uri
        openClue(null, wrong = false)
    }

    /** [password] is wiped once used. */
    fun submitClueImport(password: CharArray) = openClue(password, wrong = true)

    fun cancelClueImport() {
        clueUri = null
        clueResult = null
        _clue.value = ClueUi.Idle
    }

    private fun openClue(password: CharArray?, wrong: Boolean) {
        val uri = clueUri ?: return
        if (_clue.value == ClueUi.Working) return
        _clue.value = ClueUi.Working
        viewModelScope.launch {
            val ui: ClueUi = try {
                val result = withContext(Dispatchers.IO) {
                    val text = (resolver.openInputStream(uri) ?: throw java.io.IOException("no stream")).use { openClueZip(it, password) }
                    val res = getApplication<Application>().resources
                    val labels = ClueNoteLabels(
                        weight = res.getString(R.string.import_note_weight),
                        bbt = res.getString(R.string.import_note_bbt),
                        tag = res.getString(R.string.import_note_tag),
                    )
                    parseClueMeasurements(text, LocalDate.now(), labels)
                }
                if (result.days.isEmpty()) {
                    ClueUi.Failed(R.string.import_err_empty)
                } else {
                    clueResult = result
                    ClueUi.Preview(
                        result.days.size, LocalDate.ofEpochDay(result.days.first().date), LocalDate.ofEpochDay(result.days.last().date),
                        result.customCategories.size, result.skippedRecords,
                        hasClueOptions = result.customCategories.isNotEmpty() || result.customOptions.isNotEmpty(),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: WrongPasswordException) {
                ClueUi.NeedsPassword(wrong = wrong && !e.missing)
            } catch (e: NotAClueExportException) {
                ClueUi.Failed(R.string.import_err_not_clue)
            } catch (e: OutOfMemoryError) {
                ClueUi.Failed(R.string.import_err_generic)
            } catch (e: Exception) {
                ClueUi.Failed(R.string.import_err_generic)
            } finally {
                password?.fill('\u0000')
            }
            _clue.value = ui
        }
    }

    /** [showClueOptions] null: the preview asked nothing (no Clue extras), keep the stored choice. */
    fun confirmClueImport(showClueOptions: Boolean? = null) {
        val r = clueResult ?: return
        if (_clue.value is ClueUi.Working) return
        _clue.value = ClueUi.Working
        viewModelScope.launch {
            try {
                val written = repo.importDays(r.days, r.customCategories, r.customOptions, showClueOptions)
                clueDone.trySend(ClueDone(written, r.skippedRecords))
                cancelClueImport()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _clue.value = ClueUi.Failed(R.string.import_err_save)
            }
        }
    }

    private val messages = Channel<Int>(Channel.BUFFERED)

    /** One-shot snackbar texts (string resource ids). */
    val messageEvents = messages.receiveAsFlow()

    init {
        // Keeps the daily job in line with the stored setting (also after a restore).
        viewModelScope.launch {
            repo.isLoaded.first { it }
            repo.settings.map { it.autoBackup && it.backupTreeUri != null }.distinctUntilChanged()
                .collect { BackupScheduler.sync(clue, it) }
        }
    }

    fun backupNow() {
        if (_backingUp.value) return
        if (repo.settings.value.backupTreeUri == null) {
            messages.trySend(R.string.settings_backup_no_folder)
            return
        }
        _backingUp.value = true
        viewModelScope.launch {
            val ok = BackupRunner.run(clue) is BackupResult.Success
            _backingUp.value = false
            messages.trySend(if (ok) R.string.settings_backup_ok else R.string.settings_backup_failed)
        }
    }

    /** Keeps read+write access to [uri], releases the previous folder, and optionally switches auto-backup on. */
    fun setFolder(uri: Uri, enableAuto: Boolean) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            resolver.takePersistableUriPermission(uri, flags)
        } catch (e: SecurityException) {
            messages.trySend(R.string.settings_save_failed)
            return
        }
        val old = repo.settings.value.backupTreeUri
        viewModelScope.launch {
            try {
                repo.updateSettings { it.copy(backupTreeUri = uri.toString(), autoBackup = it.autoBackup || enableAuto) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                messages.trySend(R.string.settings_save_failed)
                return@launch
            }
            // Only once the new folder is stored: a failed save must not lose the old access.
            if (old != null && old != uri.toString()) {
                ignoring { resolver.releasePersistableUriPermission(Uri.parse(old), flags) }
            }
        }
    }

    fun setAutoBackup(on: Boolean) = update { it.copy(autoBackup = on) }

    fun setAlertsEnabled(on: Boolean) = update { it.copy(alertsDisabled = !on) }

    fun setThemeMode(mode: io.github.syns369.opencycle.data.ThemeMode) = update { it.copy(themeMode = mode) }

    fun markPhraseSaved() = update { it.copy(phraseSaved = true) }

    fun setCategoryVisible(id: String, visible: Boolean) =
        update { it.copy(hiddenCategories = if (visible) it.hiddenCategories - id else it.hiddenCategories + id) }

    fun setClueOptionsShown(shown: Boolean) = update { it.copy(clueOptionsShown = shown) }

    fun deleteCustomCategory(label: String) = update { it.copy(customCategories = it.customCategories - label, clueCustomOptions = it.clueCustomOptions - label) }

    /** Adds the category when valid; returns the refusal otherwise (the UI shows it). */
    fun addCustomCategory(name: String, optionsText: String): CategoryCheck {
        val check = validateCustomCategory(name, optionsText, repo.settings.value.customCategories.keys)
        if (check is CategoryCheck.Ok) update { it.copy(customCategories = it.customCategories + (check.label to check.options)) }
        return check
    }

    /** Bumped when the screen is left, so a result arriving later is dropped. */
    private var phraseGen = 0

    private fun setPhrase(gen: Int, ui: PhraseUi) {
        if (gen == phraseGen) _phrase.value = ui
    }

    /** New phrase, shown once; it counts as unsaved until the user confirms on the phrase screen. */
    fun changePhrase() {
        if (_phrase.value == PhraseUi.Loading) return
        _phrase.value = PhraseUi.Loading
        val gen = phraseGen
        viewModelScope.launch {
            val words = try {
                repo.changePhrase()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setPhrase(gen, PhraseUi.Failed)
                return@launch
            }
            // phraseSaved = false was written with the new phrase, in one transaction.
            setPhrase(gen, PhraseUi.Shown(words))
        }
    }

    override fun onCleared() {
        _phrase.value = PhraseUi.Hidden
    }

    /** The words must not stay in memory once the screen is explicitly left. */
    fun forgetPhrase() {
        phraseGen++
        _phrase.value = PhraseUi.Hidden
    }

    /** False when some stored data could not be read: an export would silently miss it. */
    fun canExport(): Boolean {
        if (!repo.hasUnreadableData) return true
        messages.trySend(R.string.export_refused_unreadable)
        return false
    }

    private val _reportBusy = MutableStateFlow(false)
    val reportBusy: StateFlow<Boolean> = _reportBusy

    /**
     * Writes the PDF report to [uri]. [res] carries the app language (from the screen). Same refusals and cleanup as
     * [export]: the PDF is not encrypted either.
     */
    fun exportPdf(uri: Uri?, kind: ReportKind, res: Resources) {
        if (uri == null) return
        if (repo.hasUnreadableData) {
            ignoring { DocumentsContract.deleteDocument(resolver, uri) }
            messages.trySend(R.string.export_refused_unreadable)
            return
        }
        _reportBusy.value = true
        viewModelScope.launch {
            val ok = try {
                val entries = repo.entries.value.values
                val settings = repo.settings.value
                val confirmed = settings.confirmedCycles.mapTo(HashSet()) { LocalDate.ofEpochDay(it) }
                val today = LocalDate.now()
                withContext(Dispatchers.IO) {
                    val out = resolver.openOutputStream(uri, "w") ?: throw java.io.IOException("no stream")
                    out.use {
                        when (kind) {
                            ReportKind.MEDICAL -> writeMedicalPdf(
                                it, medicalReport(entries, today, confirmed, settings.alertsDisabled), res, today, settings.alertsDisabled,
                            )
                            ReportKind.FULL -> writeFullPdf(it, fullReport(entries, today, confirmed), res, today)
                        }
                    }
                }
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ignoring { DocumentsContract.deleteDocument(resolver, uri) }
                false
            } finally {
                _reportBusy.value = false
            }
            messages.trySend(if (ok) R.string.report_done else R.string.report_failed)
        }
    }

    fun export(uri: Uri?, format: ExportFormat) {
        if (uri == null) return
        if (repo.hasUnreadableData) {
            ignoring { DocumentsContract.deleteDocument(resolver, uri) }
            messages.trySend(R.string.export_refused_unreadable)
            return
        }
        viewModelScope.launch {
            val ok = try {
                withContext(Dispatchers.IO) {
                    val out = resolver.openOutputStream(uri, "w") ?: throw java.io.IOException("no stream")
                    out.use { if (format == ExportFormat.JSON) repo.exportJson(it) else repo.exportCsv(it) }
                }
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ignoring { DocumentsContract.deleteDocument(resolver, uri) }
                false
            }
            messages.trySend(if (ok) R.string.export_done else R.string.export_failed)
        }
    }

    private fun update(f: (Settings) -> Settings) {
        viewModelScope.launch {
            try {
                repo.updateSettings(f)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                messages.trySend(R.string.settings_save_failed)
            }
        }
    }
}
