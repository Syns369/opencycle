// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.data

import android.content.Context
import java.io.InputStream
import java.security.SecureRandom
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.openclue.backup.BackupFormat
import org.openclue.backup.PhraseEnvelope
import org.openclue.backup.WrongPhraseException
import org.openclue.crypto.BlockCipher
import org.openclue.crypto.KeystoreWrap
import org.openclue.crypto.Phrase

internal const val DAY_INFO = "openclue-day-v1"
internal const val SETTINGS_INFO = "openclue-settings-v1"
internal const val PHRASE_INFO = "openclue-phrase-v1"
internal val SETTINGS_AAD = "settings".toByteArray(Charsets.UTF_8)
internal val PHRASE_AAD = "phrase".toByteArray(Charsets.UTF_8)

/** Master key and recovery phrase. Use the app-wide instances (one [KeystoreWrap], one [Db]). */
class Vault(private val ctx: Context, private val db: Db, private val keystore: KeystoreWrap) {
    val isInitialized: Boolean get() = db.getKv(Db.MASTER_WRAPPED) != null

    /**
     * First run: new master, new phrase. Returns the 6 words to show once.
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
                    Db.PHRASE_SEALED to sealPhrase(master, normalized),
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
     * @throws WrongPhraseException, org.openclue.backup.BadBackupException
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
                Db.PHRASE_SEALED to sealPhrase(master, normalized),
                Db.SETTINGS_SEALED to (contents.settings ?: sealSettings(master, settingsToBytes(Settings()))),
            )
            db.replaceAll(kv, contents.days)
        } finally {
            master.fill(0)
        }
    }

    suspend fun phrase(): List<String> = withContext(Dispatchers.IO) {
        withMaster { master ->
            val sealed = db.getKv(Db.PHRASE_SEALED) ?: error("no phrase stored")
            String(BlockCipher(master, PHRASE_INFO).open(sealed, PHRASE_AAD), Charsets.UTF_8).split(" ")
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
                    Db.PHRASE_SEALED to sealPhrase(master, normalized),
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

    private fun sealPhrase(master: ByteArray, normalized: String) =
        BlockCipher(master, PHRASE_INFO).seal(normalized.toByteArray(Charsets.UTF_8), PHRASE_AAD)

    companion object {
        fun sealSettings(master: ByteArray, json: ByteArray): ByteArray =
            BlockCipher(master, SETTINGS_INFO).seal(json, SETTINGS_AAD)
    }
}
