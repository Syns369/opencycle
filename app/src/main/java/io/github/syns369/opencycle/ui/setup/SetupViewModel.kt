// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.setup

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.syns369.opencycle.OpenCycleApp
import io.github.syns369.opencycle.R

sealed interface PhraseState {
    data object Idle : PhraseState
    data object Creating : PhraseState
    data class Ready(val words: List<String>) : PhraseState

    /** The phrase was shown and confirmed earlier; it cannot be shown again. */
    data object Saved : PhraseState
    data object Failed : PhraseState
}

/** Holds the wizard position (survives process death) and the one-time phrase (never saved to disk or state). */
class SetupViewModel(app: Application, private val handle: SavedStateHandle) : AndroidViewModel(app) {
    private val clue = app as OpenCycleApp
    private val repo = clue.repository

    private val _state = MutableStateFlow(SetupState.decode(handle.get<String>(KEY)))
    val state: StateFlow<SetupState> = _state

    private val _phrase = MutableStateFlow<PhraseState>(PhraseState.Idle)
    val phrase: StateFlow<PhraseState> = _phrase

    private val _finishFailed = MutableStateFlow(false)
    val finishFailed: StateFlow<Boolean> = _finishFailed

    private var finishing = false
    private var phraseJob: Job? = null

    private val _importResult = MutableStateFlow<String?>(null)

    /** Result text of the Clue import done on the import step; kept here so Back/Forward cannot import twice. */
    val importResult: StateFlow<String?> = _importResult

    fun setImportResult(text: String) {
        _importResult.value = text
    }

    private val _busy = MutableStateFlow(false)

    /** A settings write started by a step button is running. */
    val busy: StateFlow<Boolean> = _busy

    private val _stepError = MutableStateFlow<Int?>(null)

    /** String resource of an error to show on the current step. */
    val stepError: StateFlow<Int?> = _stepError

    fun dispatch(action: SetupAction) {
        val before = _state.value
        if (action == SetupAction.Restored && before.restoring) {
            // The user proved they hold the phrase: never let the wizard run again and replace it.
            viewModelScope.launch {
                try {
                    repo.updateSettings { it.copy(setupDone = true, phraseSaved = true) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // finish() writes the same flags again on the last step.
                }
            }
        }
        val after = setupReducer(before, action)
        _state.value = after
        handle[KEY] = after.encode()
        _stepError.value = null
        // Leaving the phrase step drops the words (or the pending creation); coming back makes a new phrase.
        if (before.step == SetupStep.PHRASE && after.step != SetupStep.PHRASE) {
            val p = _phrase.value
            if (p is PhraseState.Ready || p is PhraseState.Creating || p is PhraseState.Failed) {
                phraseJob?.cancel()
                phraseGen++
                _phrase.value = PhraseState.Idle
            }
        }
    }

    private var phraseGen = 0

    /**
     * Called when the phrase step is shown. Creates the vault the first time; when a vault already exists
     * (process death, or coming back to this step) the old phrase cannot be shown, so a NEW one is made.
     */
    fun ensurePhrase() {
        if (_phrase.value !is PhraseState.Idle && _phrase.value !is PhraseState.Failed) return
        _phrase.value = PhraseState.Creating
        val gen = phraseGen
        phraseJob = viewModelScope.launch {
            val result = try {
                repo.isLoaded.first { it }
                val exists = withContext(Dispatchers.IO) { clue.vault.isInitialized }
                when {
                    !exists -> PhraseState.Ready(repo.createVault())
                    repo.settings.value.phraseSaved -> PhraseState.Saved
                    else -> PhraseState.Ready(repo.changePhrase())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                PhraseState.Failed
            }
            if (gen == phraseGen) _phrase.value = result
        }
    }

    /** "Next" on the phrase step: stores phraseSaved, forgets the words, moves on. On failure it stays and shows an error. */
    fun confirmPhrase() {
        if (_busy.value) return
        if (_phrase.value is PhraseState.Saved) {
            dispatch(SetupAction.Next)
            return
        }
        _busy.value = true
        _stepError.value = null
        viewModelScope.launch {
            try {
                repo.updateSettings { it.copy(phraseSaved = true) }
                _phrase.value = PhraseState.Saved
                dispatch(SetupAction.Next)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _stepError.value = R.string.setup_phrase_save_error
            } finally {
                _busy.value = false
            }
        }
    }

    /** Last step: marks the setup as done. After a restore the user typed the phrase, so it counts as saved. */
    fun finish(onDone: () -> Unit) {
        if (finishing) return
        finishing = true
        _finishFailed.value = false
        val restored = _state.value.restored
        viewModelScope.launch {
            try {
                repo.updateSettings { it.copy(setupDone = true, phraseSaved = it.phraseSaved || restored) }
                // Folder and daily backup chosen in the wizard: make the first backup now, not at the first charge.
                val s = repo.settings.value
                if (s.autoBackup && s.backupTreeUri != null && s.lastBackupOk == null) {
                    io.github.syns369.opencycle.backup.BackupScheduler.runSoon(getApplication())
                }
                _phrase.value = PhraseState.Idle
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _finishFailed.value = true
            } finally {
                finishing = false
            }
        }
    }

    override fun onCleared() {
        _phrase.value = PhraseState.Idle
    }

    private companion object {
        const val KEY = "setup"
    }
}

