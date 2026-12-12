// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.data

import java.io.OutputStream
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
import org.openclue.core.model.DayEntry
import org.openclue.crypto.BlockCipher
import org.openclue.crypto.dayAad

class Repository(private val db: Db, private val vault: Vault) {
    private val _entries = MutableStateFlow<Map<Long, DayEntry>>(emptyMap())
    private val _settings = MutableStateFlow(Settings())
    private val _unreadable = MutableStateFlow(0)
    private val lock = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val entries: StateFlow<Map<Long, DayEntry>> = _entries
    val settings: StateFlow<Settings> = _settings

    /** Day rows (and a settings blob) that failed to decrypt at the last load. */
    val unreadableDays: StateFlow<Int> = _unreadable

    init {
        if (vault.isInitialized) scope.launch { reload() }
    }

    /** Reloads everything from disk (after create or restore). */
    suspend fun reload() = withContext(Dispatchers.IO) {
        lock.withLock {
            if (!vault.isInitialized) {
                _entries.value = emptyMap(); _settings.value = Settings(); _unreadable.value = 0
                return@withLock
            }
            val rows = db.allDays()
            val settingsBlob = db.getKv(Db.SETTINGS_SEALED)
            var bad = 0
            val loaded = HashMap<Long, DayEntry>()
            var settings = Settings()
            try {
                vault.withMaster { master ->
                    val dayCipher = BlockCipher(master, DAY_INFO)
                    for (r in rows) {
                        try {
                            loaded[r.epochDay] = AppJson.decodeFromString<DayEntry>(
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
                        }
                    }
                }
            } catch (_: Exception) {
                // Keystore key lost or unusable: everything is unreadable, never a crash.
                bad = rows.size + (if (settingsBlob != null) 1 else 0)
                loaded.clear()
            }
            _unreadable.value = bad
            _entries.value = loaded
            _settings.value = settings
        }
    }

    suspend fun save(entry: DayEntry) = withContext(Dispatchers.IO) {
        lock.withLock {
            if (entry.flow == null && entry.tags.values.all { it.isEmpty() } && entry.note.isBlank()) {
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
    }

    suspend fun updateSettings(f: (Settings) -> Settings) = withContext(Dispatchers.IO) {
        lock.withLock {
            val next = f(_settings.value)
            val sealed = vault.withMaster { Vault.sealSettings(it, settingsToBytes(next)) }
            db.putKv(Db.SETTINGS_SEALED, sealed)
            _settings.value = next
        }
    }

    /** Writes the sealed rows as they are; the phrase envelope is the current one. */
    suspend fun writeBackup(out: OutputStream) = withContext(Dispatchers.IO) {
        lock.withLock {
            val days: List<SealedRecord> = db.allDays()
            BackupFormat.write(out, vault.loadEnvelope(), db.getKv(Db.SETTINGS_SEALED), days)
        }
    }

    fun exportJson(out: OutputStream) {
        val text = exportToJson(_entries.value.values.sortedBy { it.date }, _settings.value)
        out.write(text.toByteArray(Charsets.UTF_8)); out.flush()
    }

    fun exportCsv(out: OutputStream) {
        out.write(entriesToCsv(_entries.value.values.sortedBy { it.date }).toByteArray(Charsets.UTF_8)); out.flush()
    }
}
