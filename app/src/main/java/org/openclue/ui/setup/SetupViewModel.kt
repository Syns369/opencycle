// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.setup

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.openclue.OpenClueApp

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
    private val clue = app as OpenClueApp
    private val repo = clue.repository

    private val _state = MutableStateFlow(SetupState.decode(handle.get<String>(KEY)))
    val state: StateFlow<SetupState> = _state

    private val _phrase = MutableStateFlow<PhraseState>(PhraseState.Idle)
    val phrase: StateFlow<PhraseState> = _phrase

    private val _finishFailed = MutableStateFlow(false)
    val finishFailed: StateFlow<Boolean> = _finishFailed

    private var working = false

    fun dispatch(action: SetupAction) {
        val before = _state.value
        val after = setupReducer(before, action)
        _state.value = after
        handle[KEY] = after.encode()
        // Leaving the phrase step without confirming drops the words; coming back makes a new phrase.
        if (before.step == SetupStep.PHRASE && after.step != SetupStep.PHRASE && _phrase.value is PhraseState.Ready) {
            _phrase.value = PhraseState.Idle
        }
    }

    /**
     * Called when the phrase step is shown. Creates the vault the first time; when a vault already exists
     * (process death, or coming back to this step) the old phrase cannot be shown, so a NEW one is made.
     */
    fun ensurePhrase() {
        if (working || _phrase.value !is PhraseState.Idle && _phrase.value !is PhraseState.Failed) return
        working = true
        _phrase.value = PhraseState.Creating
        viewModelScope.launch {
            _phrase.value = try {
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
            } finally {
                working = false
            }
        }
    }

    /** "Next" on the phrase step: the user confirmed; the words leave memory. */
    fun confirmPhrase() {
        if (_phrase.value is PhraseState.Ready) _phrase.value = PhraseState.Saved
        viewModelScope.launch {
            try {
                repo.updateSettings { it.copy(phraseSaved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The banner on Home stays and offers a new phrase.
            }
        }
    }

    /** Last step: marks the setup as done. After a restore the user typed the phrase, so it counts as saved. */
    fun finish(onDone: () -> Unit) {
        if (working) return
        working = true
        _finishFailed.value = false
        val restored = _state.value.restored
        viewModelScope.launch {
            try {
                repo.updateSettings { it.copy(setupDone = true, phraseSaved = it.phraseSaved || restored) }
                _phrase.value = PhraseState.Idle
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _finishFailed.value = true
            } finally {
                working = false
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

