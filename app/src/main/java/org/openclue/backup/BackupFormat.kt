// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.backup

import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.openclue.crypto.NONCE_LEN
import org.openclue.crypto.Phrase
import org.openclue.crypto.TAG_BITS
import org.openclue.crypto.TAG_LEN

class WrongPhraseException : Exception("wrong recovery phrase")

class BadBackupException(val reason: Reason) : Exception("bad backup file: $reason") {
    enum class Reason { NOT_OPENCLUE, NEWER_VERSION, TRUNCATED, CORRUPT }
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

object BackupFormat {
    fun write(out: OutputStream, envelope: PhraseEnvelope, settings: ByteArray?, days: List<SealedRecord>) {
        require(envelope.salt.size == SALT_LEN && envelope.wrappedMaster.size == WRAPPED_LEN)
        require(envelope.iterations in 1..MAX_ITERATIONS) { "iterations out of range" }
        require((settings?.size ?: 0) <= MAX_BLOB) { "settings too large" }
        require(days.all { it.blob.size <= MAX_BLOB }) { "blob too large" }
        val d = DataOutputStream(out)
        d.write(MAGIC)
        d.writeByte(VERSION)
        d.write(envelope.salt)
        d.writeInt(envelope.iterations)
        d.write(envelope.wrappedMaster)
        if (settings == null) d.writeInt(-1) else {
            d.writeInt(settings.size)
            d.write(settings)
        }
        d.writeInt(days.size)
        for (r in days) {
            d.writeLong(r.epochDay)
            d.writeLong(r.updatedAt)
            d.writeInt(r.blob.size)
            d.write(r.blob)
        }
        d.flush()
    }

    private fun readUpTo(input: InputStream, limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (out.size() < limit) {
            val n = input.read(buf, 0, minOf(buf.size, limit - out.size()))
            if (n < 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    /** @throws BadBackupException; never allocates from an unchecked length. */
    fun read(input: InputStream): BackupContents {
        val raw = readUpTo(input, MAX_FILE + 1)
        if (raw.size > MAX_FILE) throw BadBackupException(BadBackupException.Reason.CORRUPT)
        val bytes = ByteArrayInputStream(raw)
        val d = DataInputStream(bytes)
        try {
            val magic = ByteArray(MAGIC.size).also { d.readFully(it) }
            if (!magic.contentEquals(MAGIC)) throw BadBackupException(BadBackupException.Reason.NOT_OPENCLUE)
            val version = d.readUnsignedByte()
            if (version > VERSION) throw BadBackupException(BadBackupException.Reason.NEWER_VERSION)
            if (version < 1) throw BadBackupException(BadBackupException.Reason.CORRUPT)
            val salt = ByteArray(SALT_LEN).also { d.readFully(it) }
            val iterations = d.readInt()
            if (iterations !in 1..MAX_ITERATIONS) throw BadBackupException(BadBackupException.Reason.CORRUPT)
            val wrapped = ByteArray(WRAPPED_LEN).also { d.readFully(it) }

            val settingsLen = d.readInt()
            val settings = if (settingsLen == -1) null else ByteArray(checkLen(settingsLen, bytes)).also { d.readFully(it) }

            val count = d.readInt()
            if (count < 0) throw BadBackupException(BadBackupException.Reason.CORRUPT)
            if (count.toLong() * MIN_DAY_BYTES > bytes.available()) {
                throw BadBackupException(BadBackupException.Reason.TRUNCATED)
            }
            val days = ArrayList<SealedRecord>(count)
            repeat(count) {
                val epochDay = d.readLong()
                val updatedAt = d.readLong()
                val blob = ByteArray(checkLen(d.readInt(), bytes)).also { d.readFully(it) }
                days.add(SealedRecord(epochDay, updatedAt, blob))
            }
            if (bytes.available() > 0) throw BadBackupException(BadBackupException.Reason.CORRUPT)
            return BackupContents(PhraseEnvelope(salt, iterations, wrapped), settings, days)
        } catch (_: EOFException) {
            throw BadBackupException(BadBackupException.Reason.TRUNCATED)
        }
    }

    private fun checkLen(len: Int, rest: ByteArrayInputStream): Int {
        if (len < 0 || len > MAX_BLOB) throw BadBackupException(BadBackupException.Reason.CORRUPT)
        if (len > rest.available()) throw BadBackupException(BadBackupException.Reason.TRUNCATED)
        return len
    }
}
