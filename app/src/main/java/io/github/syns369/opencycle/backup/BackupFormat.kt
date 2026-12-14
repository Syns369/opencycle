// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import io.github.syns369.opencycle.crypto.BlockCipher
import io.github.syns369.opencycle.crypto.NONCE_LEN
import io.github.syns369.opencycle.crypto.Phrase
import io.github.syns369.opencycle.crypto.TAG_BITS
import io.github.syns369.opencycle.crypto.TAG_LEN

class WrongPhraseException : Exception("wrong recovery phrase")

class BadBackupException(val reason: Reason) : Exception("bad backup file: $reason") {
    enum class Reason { NOT_OPENCYCLE, NEWER_VERSION, TRUNCATED, CORRUPT }
}

class SealedRecord(val epochDay: Long, val updatedAt: Long, val blob: ByteArray)

class BackupContents(val envelope: PhraseEnvelope, val settings: ByteArray?, val days: List<SealedRecord>)

private const val MASTER_LEN = 32
private const val WRAPPED_LEN = NONCE_LEN + MASTER_LEN + TAG_LEN
private const val SALT_LEN = 16
private const val VERSION = 1
private const val MAX_BLOB = 16 * 1024 * 1024
private const val MAX_FILE = 64 * 1024 * 1024
private const val MAX_ITERATIONS = 10_000_000
private const val MIN_DAY_BYTES = 8 + 8 + 4
// Frozen: the app was first named OpenClue; the file magic and key labels keep that name so old backups stay readable.
private val MAGIC = "OPENCLUE".toByteArray(Charsets.US_ASCII)

/** The recovery-phrase wrapping of the master key, as stored in the backup header. */
class PhraseEnvelope(val salt: ByteArray, val iterations: Int, val wrappedMaster: ByteArray) {
    /** @throws WrongPhraseException on empty/not-6-word phrase or failed decryption. */
    fun open(normalizedPhrase: String): ByteArray = open(normalizedPhrase, headerAad(salt, iterations))

    internal fun open(normalizedPhrase: String, aad: ByteArray): ByteArray {
        if (iterations !in 1..MAX_ITERATIONS) throw WrongPhraseException()
        if (normalizedPhrase.isEmpty() || normalizedPhrase.split(" ").size != Phrase.WORD_COUNT) {
            throw WrongPhraseException()
        }
        if (wrappedMaster.size != WRAPPED_LEN) throw WrongPhraseException()
        val key = Phrase.deriveKey(normalizedPhrase, salt, iterations)
        try {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(
                Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"),
                GCMParameterSpec(TAG_BITS, wrappedMaster.copyOfRange(0, NONCE_LEN)),
            )
            c.updateAAD(aad)
            return c.doFinal(wrappedMaster, NONCE_LEN, WRAPPED_LEN - NONCE_LEN)
        } catch (_: AEADBadTagException) {
            throw WrongPhraseException()
        } finally {
            key.fill(0)
        }
    }

    companion object {
        fun create(master: ByteArray, normalizedPhrase: String, iterations: Int = 600_000): PhraseEnvelope {
            require(master.size == MASTER_LEN) { "master must be 32 bytes" }
            require(iterations in 1..MAX_ITERATIONS) { "iterations out of range" }
            val random = SecureRandom()
            val salt = ByteArray(SALT_LEN).also { random.nextBytes(it) }
            val nonce = ByteArray(NONCE_LEN).also { random.nextBytes(it) }
            val key = Phrase.deriveKey(normalizedPhrase, salt, iterations)
            try {
                val c = Cipher.getInstance("AES/GCM/NoPadding")
                c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
                c.updateAAD(headerAad(salt, iterations))
                return PhraseEnvelope(salt, iterations, nonce + c.doFinal(master))
            } finally {
                key.fill(0)
            }
        }
    }
}

/** magic + version + salt + iterations, exactly as laid out in the file header. */
private fun headerAad(salt: ByteArray, iterations: Int): ByteArray =
    ByteBuffer.allocate(MAGIC.size + 1 + SALT_LEN + 4)
        .put(MAGIC).put(VERSION.toByte()).put(salt).putInt(iterations).array()

/** The clear part of a backup file: the phrase envelope, the exact header bytes (AAD of the body) and the sealed body. */
class BackupHeader internal constructor(val envelope: PhraseEnvelope, internal val headerBytes: ByteArray, internal val body: ByteArray)

/**
 * File layout: header (magic, version, salt, iterations, wrapped master) followed by ONE AES-256-GCM payload
 * under hkdfSha256(master, [BODY_INFO]), AAD = all header bytes. Payload plaintext: settings length i32 (-1 none)
 * + settings blob, day count i32, then per day epochDay i64, updatedAt i64, blob length i32, blob.
 * The inner blobs stay sealed with their own keys; nothing about the days is in clear.
 */
object BackupFormat {
    private const val BODY_INFO = "openclue-backup-v1"
    private const val HEADER_LEN = 8 + 1 + SALT_LEN + 4 + WRAPPED_LEN

    fun write(out: OutputStream, master: ByteArray, envelope: PhraseEnvelope, settings: ByteArray?, days: List<SealedRecord>) {
        require(master.size == MASTER_LEN) { "master must be 32 bytes" }
        require(envelope.salt.size == SALT_LEN && envelope.wrappedMaster.size == WRAPPED_LEN)
        require(envelope.iterations in 1..MAX_ITERATIONS) { "iterations out of range" }
        require((settings?.size ?: 0) <= MAX_BLOB) { "settings too large" }
        require(days.all { it.blob.size <= MAX_BLOB }) { "blob too large" }
        val header = ByteArrayOutputStream()
        DataOutputStream(header).run {
            write(MAGIC)
            writeByte(VERSION)
            write(envelope.salt)
            writeInt(envelope.iterations)
            write(envelope.wrappedMaster)
            flush()
        }
        val plain = ByteArrayOutputStream()
        DataOutputStream(plain).run {
            if (settings == null) writeInt(-1) else {
                writeInt(settings.size)
                write(settings)
            }
            writeInt(days.size)
            for (r in days) {
                writeLong(r.epochDay)
                writeLong(r.updatedAt)
                writeInt(r.blob.size)
                write(r.blob)
            }
            flush()
        }
        val headerBytes = header.toByteArray()
        require(headerBytes.size + plain.size() + NONCE_LEN + TAG_LEN <= MAX_FILE) { "backup too large" }
        out.write(headerBytes)
        out.write(BlockCipher(master, BODY_INFO).seal(plain.toByteArray(), headerBytes))
        out.flush()
    }

    private fun readUpTo(input: InputStream, limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (out.size() < limit) {
            val n = input.read(buf, 0, minOf(buf.size, limit - out.size()))
            if (n < 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    /** Reads and checks the clear header. The body stays sealed until [openBody]. @throws BadBackupException */
    fun readHeader(input: InputStream): BackupHeader {
        val raw = readUpTo(input, MAX_FILE + 1)
        if (raw.size > MAX_FILE) throw BadBackupException(BadBackupException.Reason.CORRUPT)
        val d = DataInputStream(ByteArrayInputStream(raw))
        try {
            val magic = ByteArray(MAGIC.size).also { d.readFully(it) }
            if (!magic.contentEquals(MAGIC)) throw BadBackupException(BadBackupException.Reason.NOT_OPENCYCLE)
            val version = d.readUnsignedByte()
            if (version > VERSION) throw BadBackupException(BadBackupException.Reason.NEWER_VERSION)
            if (version < 1) throw BadBackupException(BadBackupException.Reason.CORRUPT)
            val salt = ByteArray(SALT_LEN).also { d.readFully(it) }
            val iterations = d.readInt()
            if (iterations !in 1..MAX_ITERATIONS) throw BadBackupException(BadBackupException.Reason.CORRUPT)
            val wrapped = ByteArray(WRAPPED_LEN).also { d.readFully(it) }
            return BackupHeader(
                PhraseEnvelope(salt, iterations, wrapped),
                raw.copyOfRange(0, HEADER_LEN),
                raw.copyOfRange(HEADER_LEN, raw.size),
            )
        } catch (_: EOFException) {
            throw BadBackupException(BadBackupException.Reason.TRUNCATED)
        }
    }

    /**
     * Decrypts the body with the master the envelope gave. A failed tag (tampering, truncation) is CORRUPT.
     * @throws BadBackupException; never allocates from an unchecked length.
     */
    fun openBody(master: ByteArray, header: BackupHeader): BackupContents {
        val plain = try {
            BlockCipher(master, BODY_INFO).open(header.body, header.headerBytes)
        } catch (_: GeneralSecurityException) {
            throw BadBackupException(BadBackupException.Reason.CORRUPT)
        }
        val bytes = ByteArrayInputStream(plain)
        val d = DataInputStream(bytes)
        try {
            val settingsLen = d.readInt()
            val settings = if (settingsLen == -1) null else ByteArray(checkLen(settingsLen, bytes)).also { d.readFully(it) }
            val count = d.readInt()
            if (count < 0 || count.toLong() * MIN_DAY_BYTES > bytes.available()) {
                throw BadBackupException(BadBackupException.Reason.CORRUPT)
            }
            val days = ArrayList<SealedRecord>(count)
            repeat(count) {
                val epochDay = d.readLong()
                val updatedAt = d.readLong()
                val blob = ByteArray(checkLen(d.readInt(), bytes)).also { d.readFully(it) }
                days.add(SealedRecord(epochDay, updatedAt, blob))
            }
            if (bytes.available() > 0) throw BadBackupException(BadBackupException.Reason.CORRUPT)
            return BackupContents(header.envelope, settings, days)
        } catch (_: EOFException) {
            // The tag was valid, so a short payload is a malformed (not a cut) file.
            throw BadBackupException(BadBackupException.Reason.CORRUPT)
        } finally {
            plain.fill(0)
        }
    }

    /** Test hook: seals an arbitrary payload behind [header], to exercise the plaintext bounds. */
    internal fun sealBodyForTest(master: ByteArray, header: BackupHeader, plain: ByteArray): ByteArray =
        header.headerBytes + BlockCipher(master, BODY_INFO).seal(plain, header.headerBytes)

    private fun checkLen(len: Int, rest: ByteArrayInputStream): Int {
        if (len < 0 || len > MAX_BLOB || len > rest.available()) throw BadBackupException(BadBackupException.Reason.CORRUPT)
        return len
    }
}
