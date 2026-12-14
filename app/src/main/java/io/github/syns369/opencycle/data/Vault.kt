// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.data

import android.content.Context
import java.io.InputStream
import java.security.SecureRandom
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.syns369.opencycle.backup.BackupFormat
import io.github.syns369.opencycle.backup.PhraseEnvelope
import io.github.syns369.opencycle.backup.WrongPhraseException
import io.github.syns369.opencycle.crypto.BlockCipher
import io.github.syns369.opencycle.crypto.KeystoreWrap
import io.github.syns369.opencycle.crypto.Phrase

// Frozen key labels from the OpenClue name (changing them breaks every existing backup).
internal const val DAY_INFO = "openclue-day-v1"
internal const val SETTINGS_INFO = "openclue-settings-v1"
internal val SETTINGS_AAD = "settings".toByteArray(Charsets.UTF_8)

/** Master key and recovery phrase. Use the app-wide instances (one [KeystoreWrap], one [Db]). */
class Vault(private val ctx: Context, private val db: Db, private val keystore: KeystoreWrap) {
    val isInitialized: Boolean get() = db.getKv(Db.MASTER_WRAPPED) != null

    /**
     * First run: new master, new phrase. Returns the 6 words to show once (the phrase is never stored).
     * Use through [Repository.createVault] so state is reloaded under the repository lock.
     * @throws IllegalStateException if a vault already exists.
     */
    internal suspend fun create(): List<String> = withContext(Dispatchers.IO) {
        if (isInitialized) throw IllegalStateException("vault already exists")
        val master = ByteArray(32).also { SecureRandom().nextBytes(it) }
        try {
            val words = newPhrase()
            val normalized = words.joinToString(" ")
            db.insertNewVault(
                mapOf(
                    Db.MASTER_WRAPPED to keystore.wrap(master),
                    Db.PHRASE_ENVELOPE to EnvelopeCodec.encode(PhraseEnvelope.create(master, normalized)),
                    Db.SETTINGS_SEALED to sealSettings(master, settingsToBytes(Settings())),
                ),
            )
            words
        } finally {
            master.fill(0)
        }
    }

    /**
     * Replaces all data with the backup. Nothing is written unless the phrase opens the file;
     * then every row of `days` and `kv` is replaced in one transaction.
     * Use through [Repository.restore].
     * @throws WrongPhraseException, io.github.syns369.opencycle.backup.BadBackupException
     */
    internal suspend fun restore(file: InputStream, phrase: String) = withContext(Dispatchers.IO) {
        val normalized = Phrase.normalize(phrase)
        if (normalized.isEmpty() || normalized.split(" ").size != Phrase.WORD_COUNT) throw WrongPhraseException()
        val header = BackupFormat.readHeader(file)
        val master = header.envelope.open(normalized)
        try {
            val contents = BackupFormat.openBody(master, header)
            val kv = mapOf(
                Db.MASTER_WRAPPED to keystore.wrap(master),
                Db.PHRASE_ENVELOPE to EnvelopeCodec.encode(contents.envelope),
                Db.SETTINGS_SEALED to (contents.settings ?: sealSettings(master, settingsToBytes(Settings()))),
            )
            db.replaceAll(kv, contents.days)
        } finally {
            master.fill(0)
        }
    }

    /**
     * New phrase for the SAME master; old backups keep their old phrase. [settingsJson] (with phraseSaved = false)
     * is written in the same transaction, so the "save your phrase" nag can never be lost.
     */
    internal suspend fun changePhrase(settingsJson: ByteArray): List<String> = withContext(Dispatchers.IO) {
        withMaster { master ->
            val words = newPhrase()
            val normalized = words.joinToString(" ")
            db.putKvs(
                mapOf(
                    Db.PHRASE_ENVELOPE to EnvelopeCodec.encode(PhraseEnvelope.create(master, normalized)),
                    Db.SETTINGS_SEALED to sealSettings(master, settingsJson),
                ),
            )
            words
        }
    }

    /** Unwraps the master for one operation and zeroes it afterwards. */
    internal fun <T> withMaster(body: (ByteArray) -> T): T {
        val wrapped = db.getKv(Db.MASTER_WRAPPED) ?: error("vault not initialized")
        val master = keystore.unwrap(wrapped)
        try {
            return body(master)
        } finally {
            master.fill(0)
        }
    }

    fun loadEnvelope(): PhraseEnvelope = EnvelopeCodec.decode(db.getKv(Db.PHRASE_ENVELOPE) ?: error("no envelope"))

    private fun newPhrase(): List<String> {
        val lang = if (Locale.getDefault().language == "fr") "fr" else "en"
        val words = ctx.assets.open("words_$lang.txt").bufferedReader().use { r -> r.readLines().filter { it.isNotEmpty() } }
        return Phrase.generate(words)
    }

    companion object {
        fun sealSettings(master: ByteArray, json: ByteArray): ByteArray =
            BlockCipher(master, SETTINGS_INFO).seal(json, SETTINGS_AAD)
    }
}
