// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.syns369.opencycle.OpenCycleApp
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.backup.BadBackupException
import io.github.syns369.opencycle.backup.WrongPhraseException
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.LogEdit
import io.github.syns369.opencycle.core.predict.Prediction
import io.github.syns369.opencycle.core.predict.predict
import io.github.syns369.opencycle.core.stats.Alert
import io.github.syns369.opencycle.core.stats.CycleStats
import io.github.syns369.opencycle.core.stats.alerts
import io.github.syns369.opencycle.core.stats.cycleStats
import io.github.syns369.opencycle.data.Settings

sealed interface RestoreState {
    data object Idle : RestoreState
    data object Working : RestoreState
    data class Failed(@StringRes val message: Int) : RestoreState
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val clue = app as OpenCycleApp
    private val repo = clue.repository

    /** Null until known (the vault check is a blocking read, done off the main thread). */
    private val _start = MutableStateFlow<String?>(null)
    val startDestination: StateFlow<String?> = _start

    val entries: StateFlow<Map<Long, DayEntry>> = repo.entries
    val settings: StateFlow<Settings> = repo.settings

    /** Something stored could not be read (rows, settings or the database): Home offers a restore. */
    val dataUnreadable: StateFlow<Boolean> = combine(repo.unreadableDays, repo.loadError) { n, err -> n > 0 || err }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _today = MutableStateFlow(LocalDate.now())

    /** Local date; refreshed at local midnight and on resume. */
    val today: StateFlow<LocalDate> = _today

    fun refreshToday() {
        _today.value = LocalDate.now()
    }

    val prediction: StateFlow<Prediction> = combine(entries, settings, today) { e, s, t ->
        predict(e.values, t, s.confirmedCycles.toDates())
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Prediction.NoData)

    val stats: StateFlow<CycleStats> = combine(entries, settings, today) { e, s, t ->
        cycleStats(e.values, t, s.confirmedCycles.toDates())
    }.flowOn(Dispatchers.Default).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), cycleStats(emptyList(), LocalDate.now()),
    )

    val alerts: StateFlow<Set<Alert>> = combine(entries, settings, today) { e, s, t ->
        alerts(e.values, t, s.alertsDisabled, s.confirmedCycles.toDates())
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _restore = MutableStateFlow<RestoreState>(RestoreState.Idle)
    val restoreState: StateFlow<RestoreState> = _restore

    fun restore(uri: Uri?, phrase: String) {
        if (_restore.value == RestoreState.Working) return
        if (uri == null) {
            _restore.value = RestoreState.Failed(R.string.restore_err_no_file)
            return
        }
        _restore.value = RestoreState.Working
        viewModelScope.launch {
            _restore.value = try {
                val input = withContext(Dispatchers.IO) { getApplication<Application>().contentResolver.openInputStream(uri) }
                    ?: throw java.io.IOException("no stream")
                input.use { repo.restore(it, phrase) }
                restoreDone.trySend(Unit)
                RestoreState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: WrongPhraseException) {
                RestoreState.Failed(R.string.restore_err_wrong_phrase)
            } catch (e: BadBackupException) {
                RestoreState.Failed(
                    when (e.reason) {
                        BadBackupException.Reason.NOT_OPENCYCLE -> R.string.restore_err_not_opencycle
                        BadBackupException.Reason.NEWER_VERSION -> R.string.restore_err_newer
                        BadBackupException.Reason.TRUNCATED -> R.string.restore_err_truncated
                        BadBackupException.Reason.CORRUPT -> R.string.restore_err_corrupt
                    },
                )
            } catch (e: Exception) {
                RestoreState.Failed(R.string.restore_err_generic)
            }
        }
    }

    private val restoreDone = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.BUFFERED)

    /** One-shot: emits once per successful restore. */
    val restoreDoneEvents = restoreDone.receiveAsFlow()

    fun resetRestore() {
        while (restoreDone.tryReceive().isSuccess) { /* drop stale events */ }
        if (_restore.value != RestoreState.Working) _restore.value = RestoreState.Idle
    }

    fun clearRestoreError() {
        if (_restore.value is RestoreState.Failed) _restore.value = RestoreState.Idle
    }

    private val saves = kotlinx.coroutines.channels.Channel<Pair<Long, LogEdit>>(kotlinx.coroutines.channels.Channel.UNLIMITED)
    private val _saveTick = MutableStateFlow(0)

    /** Increments after each successful entry save (drives the "Saved" confirmation). */
    val saveTick: StateFlow<Int> = _saveTick
    private val _saveFailed = MutableStateFlow(false)
    val saveFailed: StateFlow<Boolean> = _saveFailed

    /** True once the stored entries have been read; the log form must not be shown before. */
    val loaded: StateFlow<Boolean> = repo.isLoaded

    /** Queues an edit; each is applied to the latest stored entry when written, in call order. */
    fun edit(day: Long, edit: LogEdit) {
        saves.trySend(day to edit)
    }

    private val failEvents = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)

    /** One-shot: emits once per failed write (Home shows a snackbar). */
    val saveFailedEvents = failEvents.receiveAsFlow()

    // Declared after every property it uses: viewModelScope runs on Main.immediate, so these
    // coroutines start synchronously inside the constructor.
    init {
        viewModelScope.launch {
            while (true) {
                val now = java.time.ZonedDateTime.now()
                val next = now.toLocalDate().plusDays(1).atStartOfDay(ZoneId.systemDefault())
                delay(maxOf(1000L, java.time.Duration.between(now, next).toMillis() + 500))
                refreshToday()
            }
        }
        viewModelScope.launch {
            for ((day, edit) in saves) {
                try {
                    repo.edit(day, edit)
                    _saveFailed.value = false
                    _saveTick.value++
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _saveFailed.value = true
                    failEvents.trySend(Unit)
                }
            }
        }
        viewModelScope.launch {
            repo.isLoaded.first { it }
            val initialized = withContext(Dispatchers.IO) { clue.vault.isInitialized }
            // Unreadable stored settings must not send an existing user back into the wizard: Home offers a restore.
            val done = initialized && (settings.value.setupDone || repo.hasUnreadableData)
            _start.value = if (done) ROUTE_HOME else ROUTE_SETUP
        }
    }

    /** "No, it was real": the cycle starting on [startEpochDay] counts in the statistics. */
    fun confirmCycle(startEpochDay: Long) {
        viewModelScope.launch {
            try {
                repo.updateSettings { it.copy(confirmedCycles = it.confirmedCycles + startEpochDay) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _saveFailed.value = true
                failEvents.trySend(Unit)
            }
        }
    }

    private fun Set<Long>.toDates(): Set<LocalDate> = mapTo(HashSet()) { LocalDate.ofEpochDay(it) }

    companion object {
        const val ROUTE_HOME = "home"
        const val ROUTE_SETUP = "setup"
    }
}
