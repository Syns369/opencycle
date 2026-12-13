// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.data

import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import org.openclue.backup.BackupFormat
import org.openclue.backup.SealedRecord
import org.openclue.importer.mergeImported
import org.openclue.importer.mergeOptionMaps
import org.openclue.core.model.DayEntry
import org.openclue.core.model.LogEdit
import org.openclue.core.model.applyEdit
import org.openclue.crypto.BlockCipher
import org.openclue.crypto.dayAad

/**
 * All state changes go through one mutex. Everything waits for the first load, and vault
 * create / restore / change-phrase run under the same mutex followed by a reload, so no save
 * or backup can interleave with them.
 */
class Repository(private val db: Db, private val vault: Vault) {
    private val _entries = MutableStateFlow<Map<Long, DayEntry>>(emptyMap())
    private val _settings = MutableStateFlow(Settings())
    private val _unreadable = MutableStateFlow(0)
    private val _loadError = MutableStateFlow(false)

    /** The stored settings blob failed to decrypt: it must never be overwritten with defaults. */
    @Volatile private var settingsUnreadable = false
    private val _ready = MutableStateFlow(false)
    private val lock = Mutex()
    private val loaded = CompletableDeferred<Unit>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** False until the first load has finished (entries are empty until then). */
    val isLoaded: StateFlow<Boolean> = _ready

    val entries: StateFlow<Map<Long, DayEntry>> = _entries
    val settings: StateFlow<Settings> = _settings

    /** Day rows (and a settings blob) that failed to decrypt at the last load. */
    val unreadableDays: StateFlow<Int> = _unreadable

    /** True when the database itself could not be read; writes are refused until a reload works. */
    val loadError: StateFlow<Boolean> = _loadError

    /** True when something stored could not be read (rows, settings or the whole database). */
    val hasUnreadableData: Boolean get() = _loadError.value || _unreadable.value > 0

    init {
        scope.launch {
            try {
                // Migration: older installs stored the phrase sealed; it must not stay on disk.
                try { db.deleteKvs(Db.LEGACY_PHRASE_SEALED) } catch (_: Exception) { /* loadLocked reports DB failures */ }
                lock.withLock { loadLocked() }
            } finally {
                loaded.complete(Unit)
                _ready.value = true
            }
        }
    }

    /** Reloads everything from disk. */
    suspend fun reload() {
        loaded.await()
        withContext(Dispatchers.IO) { lock.withLock { loadLocked() } }
    }

    suspend fun createVault(): List<String> = guarded { vault.create().also { loadLocked() } }

    /** Replaces all data with the backup file. @throws org.openclue.backup.WrongPhraseException, org.openclue.backup.BadBackupException */
    suspend fun restore(file: InputStream, phrase: String) = guarded { vault.restore(file, phrase); loadLocked() }

    /** New phrase; the settings get phraseSaved = false in the same transaction. */
    suspend fun changePhrase(): List<String> = guarded {
        checkWritable()
        checkSettingsWritable()
        val next = _settings.value.copy(phraseSaved = false)
        vault.changePhrase(settingsToBytes(next)).also { _settings.value = next }
    }

    /**
     * Applies [edit] to the entry stored for [day] inside the lock, so an import or restore running
     * between the read and the write cannot be overwritten with a stale entry.
     */
    suspend fun edit(day: Long, edit: LogEdit) = guarded {
        checkWritable()
        saveLocked(applyEdit(_entries.value[day], day, edit))
    }

    /** Caller holds [lock]. */
    private fun saveLocked(entry: DayEntry) {
        if (isEmptyEntry(entry)) {
            db.deleteDay(entry.date)
            _entries.value = _entries.value - entry.date
        } else {
            val blob = vault.withMaster { master ->
                BlockCipher(master, DAY_INFO)
                    .seal(AppJson.encodeToString(entry).toByteArray(Charsets.UTF_8), dayAad(entry.date))
            }
            db.putDay(entry.date, blob, System.currentTimeMillis())
            _entries.value = _entries.value + (entry.date to entry)
        }
    }

    /**
     * Bulk import in one lock hold and one SQLite transaction: every day is merged into the latest stored
     * entry ([mergeImported]) and the new custom categories / options are added to the settings, recorded as
     * Clue's, and shown on the log screen or not ([showClueOptions]).
     * Returns the number of days written.
     */
    suspend fun importDays(
        days: List<DayEntry>,
        newCustom: Map<String, List<String>>,
        newOptions: Map<String, List<String>> = emptyMap(),
        showClueOptions: Boolean = true,
    ): Int = guarded {
        checkWritable()
        val current = _entries.value
        // Names that differ only by case from an existing custom category go into that category.
        val canon = _settings.value.customCategories.keys.associateBy { it.lowercase() }
        fun name(n: String) = canon[n.lowercase()] ?: n
        val days = days.map { d -> d.copy(tags = d.tags.mapKeysMerging(::name)) }
        val newCustom = newCustom.mapKeysMergingLists(::name)
        val merged = LinkedHashMap<Long, DayEntry>()
        for (d in days) {
            val base = merged[d.date] ?: current[d.date]
            val m = mergeImported(base, d)
            if (m != base && !isEmptyEntry(m)) merged[d.date] = m
        }
        val s = _settings.value
        val nextSettings = s.copy(
            customCategories = mergeOptionMaps(s.customCategories, newCustom),
            customOptions = mergeOptionMaps(s.customOptions, newOptions),
            clueCategories = s.clueCategories + legacyClueCategories(s) + newCustom.keys,
            clueOptionsShown = showClueOptions,
        )
        if (nextSettings != s) checkSettingsWritable()
        val now = System.currentTimeMillis()
        val kv = HashMap<String, ByteArray>()
        val rows = vault.withMaster { master ->
            val cipher = BlockCipher(master, DAY_INFO)
            if (nextSettings != s) kv[Db.SETTINGS_SEALED] = Vault.sealSettings(master, settingsToBytes(nextSettings))
            merged.values.map { e ->
                SealedRecord(e.date, now, cipher.seal(AppJson.encodeToString(e).toByteArray(Charsets.UTF_8), dayAad(e.date)))
            }
        }
        if (rows.isNotEmpty() || kv.isNotEmpty()) db.putAll(rows, kv)
        _entries.value = _entries.value + merged
        _settings.value = nextSettings
        merged.size
    }

    /** @throws IllegalStateException when the stored settings could not be read (they are kept as they are). */
    suspend fun updateSettings(f: (Settings) -> Settings) = guarded {
        checkWritable()
        checkSettingsWritable()
        val next = f(_settings.value)
        val sealed = vault.withMaster { Vault.sealSettings(it, settingsToBytes(next)) }
        db.putKv(Db.SETTINGS_SEALED, sealed)
        _settings.value = next
    }

    /** Snapshots the sealed rows and seals the backup body under the lock, then writes the stream outside it. */
    suspend fun writeBackup(out: OutputStream) {
        val file = guarded {
            val days = db.allDays()
            val envelope = vault.loadEnvelope()
            val settings = db.getKv(Db.SETTINGS_SEALED)
            val buf = java.io.ByteArrayOutputStream()
            vault.withMaster { master -> BackupFormat.write(buf, master, envelope, settings, days) }
            buf.toByteArray()
        }
        withContext(Dispatchers.IO) {
            out.write(file)
            out.flush()
        }
    }

    /** @throws IllegalStateException when some data could not be read: an export would silently miss it. */
    suspend fun exportJson(out: OutputStream) {
        loaded.await()
        checkExportable()
        withContext(Dispatchers.IO) {
            val clean = _settings.value.copy(backupTreeUri = null, lastBackupOk = null)
            out.write(exportToJson(_entries.value.values.sortedBy { it.date }, clean).toByteArray(Charsets.UTF_8))
            out.flush()
        }
    }

    suspend fun exportCsv(out: OutputStream) {
        loaded.await()
        checkExportable()
        withContext(Dispatchers.IO) {
            out.write(entriesToCsv(_entries.value.values.sortedBy { it.date }).toByteArray(Charsets.UTF_8))
            out.flush()
        }
    }

    private suspend fun <T> guarded(body: suspend () -> T): T {
        loaded.await()
        return withContext(Dispatchers.IO) { lock.withLock { body() } }
    }

    private fun checkWritable() {
        if (_loadError.value) throw IllegalStateException("storage could not be read")
    }

    private fun checkSettingsWritable() {
        if (settingsUnreadable) throw IllegalStateException("stored settings could not be read")
    }

    private fun checkExportable() {
        if (hasUnreadableData) throw IllegalStateException("some data could not be read")
    }

    /** Caller holds [lock]. Never throws: a database failure sets [loadError]. */
    private fun loadLocked() {
        try {
            if (!vault.isInitialized) {
                _entries.value = emptyMap(); _settings.value = Settings(); _unreadable.value = 0
                settingsUnreadable = false
                _loadError.value = false
                return
            }
            val rows = db.allDays()
            val settingsBlob = db.getKv(Db.SETTINGS_SEALED)
            var bad = 0
            val loadedDays = HashMap<Long, DayEntry>()
            var settings = Settings()
            var settingsBad = false
            try {
                vault.withMaster { master ->
                    val dayCipher = BlockCipher(master, DAY_INFO)
                    for (r in rows) {
                        try {
                            loadedDays[r.epochDay] = AppJson.decodeFromString<DayEntry>(
                                String(dayCipher.open(r.blob, dayAad(r.epochDay)), Charsets.UTF_8),
                            )
                        } catch (_: Exception) {
                            bad++
                        }
                    }
                    if (settingsBlob != null) {
                        try {
                            settings = settingsFromBytes(BlockCipher(master, SETTINGS_INFO).open(settingsBlob, SETTINGS_AAD))
                        } catch (_: Exception) {
                            bad++
                            settingsBad = true
                        }
                    }
                }
            } catch (_: Exception) {
                // Keystore key lost or unusable: everything is unreadable, never a crash.
                bad = rows.size + (if (settingsBlob != null) 1 else 0)
                settingsBad = settingsBlob != null
                loadedDays.clear()
            }
            settingsUnreadable = settingsBad
            _unreadable.value = bad
            _entries.value = loadedDays
            _settings.value = settings
            _loadError.value = false
        } catch (_: Exception) {
            _loadError.value = true
        }
    }
}

private fun Map<String, List<String>>.mapKeysMerging(f: (String) -> String): Map<String, List<String>> = mapKeysMergingLists(f)

private fun Map<String, List<String>>.mapKeysMergingLists(f: (String) -> String): Map<String, List<String>> {
    val out = LinkedHashMap<String, List<String>>()
    for ((k, v) in this) {
        val key = f(k)
        out[key] = out[key].orEmpty().let { have -> have + v.filter { it !in have } }
    }
    return out
}
