// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.settings

import android.app.Application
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
import org.openclue.OpenClueApp
import org.openclue.R
import org.openclue.backup.BackupResult
import org.openclue.backup.BackupRunner
import org.openclue.backup.BackupScheduler
import org.openclue.backup.ignoring
import org.openclue.core.model.CategoryCheck
import org.openclue.core.model.validateCustomCategory
import org.openclue.data.Settings

sealed interface PhraseUi {
    data object Hidden : PhraseUi
    data object Loading : PhraseUi
    data class Shown(val words: List<String>, val changed: Boolean) : PhraseUi
    data object Failed : PhraseUi
}

enum class ExportFormat(val mime: String, val extension: String) {
    JSON("application/json", "json"),
    CSV("text/csv", "csv"),
}

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val clue = app as OpenClueApp
    private val repo = clue.repository
    private val resolver get() = getApplication<Application>().contentResolver

    private val _backingUp = MutableStateFlow(false)
    val backingUp: StateFlow<Boolean> = _backingUp

    private val _phrase = MutableStateFlow<PhraseUi>(PhraseUi.Hidden)
    val phrase: StateFlow<PhraseUi> = _phrase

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

    fun markPhraseSaved() = update { it.copy(phraseSaved = true) }

    fun setCategoryVisible(id: String, visible: Boolean) =
        update { it.copy(hiddenCategories = if (visible) it.hiddenCategories - id else it.hiddenCategories + id) }

    fun deleteCustomCategory(label: String) = update { it.copy(customCategories = it.customCategories - label) }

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

    fun showPhrase() {
        if (_phrase.value == PhraseUi.Loading) return
        _phrase.value = PhraseUi.Loading
        val gen = phraseGen
        viewModelScope.launch {
            val ui = try {
                PhraseUi.Shown(repo.phrase(), changed = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                PhraseUi.Failed
            }
            setPhrase(gen, ui)
        }
    }

    /** New phrase; it counts as unsaved until the user confirms. */
    fun changePhrase() {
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
            // The new words are shown whatever happens next; the "unsaved" flag is retried.
            setPhrase(gen, PhraseUi.Shown(words, changed = true))
            for (attempt in 1..3) {
                try {
                    repo.updateSettings { it.copy(phraseSaved = false) }
                    break
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    kotlinx.coroutines.delay(500L * attempt)
                }
            }
        }
    }

    /** The words must not stay in memory once the screen is left. */
    fun forgetPhrase() {
        phraseGen++
        _phrase.value = PhraseUi.Hidden
    }

    fun export(uri: Uri?, format: ExportFormat) {
        if (uri == null) return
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
