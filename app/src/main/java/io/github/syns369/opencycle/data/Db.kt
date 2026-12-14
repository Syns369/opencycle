// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import io.github.syns369.opencycle.backup.SealedRecord

/** Two tables of encrypted blobs. Create ONE instance per process (see OpenCycleApp). */
class Db(ctx: Context) : SQLiteOpenHelper(ctx.applicationContext, "opencycle.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE days(date INTEGER PRIMARY KEY, blob BLOB NOT NULL, updated INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE kv(k TEXT PRIMARY KEY, v BLOB NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun getKv(key: String): ByteArray? =
        readableDatabase.query("kv", arrayOf("v"), "k = ?", arrayOf(key), null, null, null).use {
            if (it.moveToFirst()) it.getBlob(0) else null
        }

    fun putKv(key: String, value: ByteArray) {
        writableDatabase.insertWithOnConflict("kv", null, kvValues(key, value), SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun putKvs(pairs: Map<String, ByteArray>) {
        val db = writableDatabase
        db.transaction { for ((k, v) in pairs) insertWithOnConflict("kv", null, kvValues(k, v), SQLiteDatabase.CONFLICT_REPLACE) }
    }

    /** Deletes the given kv rows in one transaction (no-op for rows that do not exist). */
    fun deleteKvs(vararg keys: String) {
        writableDatabase.transaction { for (k in keys) delete("kv", "k = ?", arrayOf(k)) }
    }

    /** @throws IllegalStateException if a vault already exists. */
    fun insertNewVault(kv: Map<String, ByteArray>) {
        writableDatabase.transaction {
            val exists = query("kv", arrayOf("k"), "k = ?", arrayOf(MASTER_WRAPPED), null, null, null).use { it.moveToFirst() }
            if (exists) throw IllegalStateException("vault already exists")
            for ((k, v) in kv) insertOrThrow("kv", null, kvValues(k, v))
        }
    }

    fun allDays(): List<SealedRecord> =
        readableDatabase.query("days", arrayOf("date", "updated", "blob"), null, null, null, null, "date").use {
            buildList { while (it.moveToNext()) add(SealedRecord(it.getLong(0), it.getLong(1), it.getBlob(2))) }
        }

    fun putDay(epochDay: Long, blob: ByteArray, updated: Long) {
        writableDatabase.insertWithOnConflict("days", null, dayValues(epochDay, blob, updated), SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteDay(epochDay: Long) {
        writableDatabase.delete("days", "date = ?", arrayOf(epochDay.toString()))
    }

    /** Writes day rows and kv pairs in ONE transaction. */
    fun putAll(days: List<SealedRecord>, kv: Map<String, ByteArray>) {
        writableDatabase.transaction {
            for (r in days) insertWithOnConflict("days", null, dayValues(r.epochDay, r.blob, r.updatedAt), SQLiteDatabase.CONFLICT_REPLACE)
            for ((k, v) in kv) insertWithOnConflict("kv", null, kvValues(k, v), SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    /** Replaces every row of `days` and `kv` in one transaction. */
    fun replaceAll(kv: Map<String, ByteArray>, days: List<SealedRecord>) {
        writableDatabase.transaction {
            delete("days", null, null)
            delete("kv", null, null)
            for ((k, v) in kv) insertOrThrow("kv", null, kvValues(k, v))
            for (r in days) insertWithOnConflict("days", null, dayValues(r.epochDay, r.blob, r.updatedAt), SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    private fun kvValues(k: String, v: ByteArray) = ContentValues().apply { put("k", k); put("v", v) }

    private fun dayValues(d: Long, blob: ByteArray, updated: Long) =
        ContentValues().apply { put("date", d); put("blob", blob); put("updated", updated) }

    private inline fun SQLiteDatabase.transaction(body: SQLiteDatabase.() -> Unit) {
        beginTransaction()
        try {
            body()
            setTransactionSuccessful()
        } finally {
            endTransaction()
        }
    }

    companion object {
        const val MASTER_WRAPPED = "master_wrapped"
        const val PHRASE_ENVELOPE = "phrase_envelope"
        /** Old installs stored the phrase sealed here; it is no longer written and is deleted at startup. */
        const val LEGACY_PHRASE_SEALED = "phrase_sealed"
        const val SETTINGS_SEALED = "settings_sealed"
    }
}
