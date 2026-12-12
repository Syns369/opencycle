// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class BackupFormatTest {
    private val master = ByteArray(32) { it.toByte() }
    private val phrase = "alpha bravo charlie delta echo foxtrot"
    private val envelope = PhraseEnvelope.create(master, phrase, 1000)
    private val days = listOf(
        SealedRecord(20000, 111L, byteArrayOf(1, 2, 3)),
        SealedRecord(20001, 222L, ByteArray(50) { 7 }),
    )

    private fun bytes(settings: ByteArray? = byteArrayOf(9, 8, 7)): ByteArray {
        val o = ByteArrayOutputStream()
        BackupFormat.write(o, envelope, settings, days)
        return o.toByteArray()
    }

    private fun reason(data: ByteArray): BadBackupException.Reason {
        try {
            BackupFormat.read(ByteArrayInputStream(data))
        } catch (e: BadBackupException) {
            return e.reason
        }
        fail("expected BadBackupException")
        throw IllegalStateException()
    }

    @Test fun writeReadRoundTrip() {
        val c = BackupFormat.read(ByteArrayInputStream(bytes()))
        assertArrayEquals(envelope.salt, c.envelope.salt)
        assertEquals(1000, c.envelope.iterations)
        assertArrayEquals(envelope.wrappedMaster, c.envelope.wrappedMaster)
        assertArrayEquals(byteArrayOf(9, 8, 7), c.settings)
        assertEquals(2, c.days.size)
        assertEquals(20001L, c.days[1].epochDay)
        assertEquals(222L, c.days[1].updatedAt)
        assertArrayEquals(days[1].blob, c.days[1].blob)
        assertArrayEquals(master, c.envelope.open(phrase))
    }

    @Test fun roundTripWithoutSettings() {
        val c = BackupFormat.read(ByteArrayInputStream(bytes(null)))
        assertNull(c.settings)
    }

    @Test fun wrongPhraseThrowsWrongPhrase() {
        for (p in listOf("", "one two", "alpha bravo charlie delta echo golf", "alpha bravo charlie delta echo foxtrot extra")) {
            try {
                envelope.open(p)
                fail("expected WrongPhraseException for '$p'")
            } catch (_: WrongPhraseException) {
            }
        }
    }

    @Test fun badMagicRejected() {
        val b = bytes()
        b[0] = 'X'.code.toByte()
        assertEquals(BadBackupException.Reason.NOT_OPENCLUE, reason(b))
        assertEquals(BadBackupException.Reason.TRUNCATED, reason(ByteArray(0)))
    }

    @Test fun newerVersionRejected() {
        val b = bytes()
        b[8] = 2
        assertEquals(BadBackupException.Reason.NEWER_VERSION, reason(b))
    }

    @Test fun truncatedFileRejected() {
        val b = bytes()
        val settingsStart = 8 + 1 + 16 + 4 + 60
        for (cut in listOf(20, settingsStart + 2, b.size - 5)) {
            assertEquals("cut $cut", BadBackupException.Reason.TRUNCATED, reason(b.copyOf(cut)))
        }
    }

    @Test fun impossibleLengthsRejectedWithoutAllocation() {
        val b = bytes()
        val settingsLen = 8 + 1 + 16 + 4 + 60
        val huge = b.copyOf().also { it[settingsLen] = 0x7f }
        assertEquals(BadBackupException.Reason.CORRUPT, reason(huge))
        val neg = b.copyOf().also { it[settingsLen] = 0xff.toByte(); it[settingsLen + 3] = 0xfe.toByte() }
        assertEquals(BadBackupException.Reason.CORRUPT, reason(neg))
        val iter = b.copyOf().also { for (i in 25..28) it[i] = 0 }
        assertEquals(BadBackupException.Reason.CORRUPT, reason(iter))
    }

    @Test fun tamperedHeaderFailsAsWrongPhrase() {
        val b = bytes()
        b[25 + 3] = (b[25 + 3] + 1).toByte() // iterations changed: AAD mismatch
        val c = BackupFormat.read(ByteArrayInputStream(b))
        try {
            c.envelope.open(phrase)
            fail()
        } catch (_: WrongPhraseException) {
        }
    }

    @Test fun aadIsBound() {
        val aad = byteArrayOf(0) // altered AAD, correct key and phrase
        try {
            envelope.open(phrase, aad)
            fail()
        } catch (_: WrongPhraseException) {
        }
    }

    @Test fun trailingBytesRejected() {
        assertEquals(BadBackupException.Reason.CORRUPT, reason(bytes() + byteArrayOf(0)))
    }

    @Test fun oversizedFileRejected() {
        val endless = object : java.io.InputStream() {
            var served = 0L
            override fun read(): Int = 0.also { served++ }
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                served += len
                if (served > 200L * 1024 * 1024) return -1
                return len
            }
        }
        try {
            BackupFormat.read(endless)
            fail()
        } catch (e: BadBackupException) {
            assertEquals(BadBackupException.Reason.CORRUPT, e.reason)
        }
    }

    @Test fun hugeIterationsRejected() {
        val b = bytes()
        b[25] = 0x77 // ~2e9
        assertEquals(BadBackupException.Reason.CORRUPT, reason(b))
        val e = PhraseEnvelope(envelope.salt, 2_000_000_000, envelope.wrappedMaster)
        try {
            e.open(phrase)
            fail()
        } catch (_: WrongPhraseException) {
        }
    }

    @Test fun writeAndCreateRefuseWhatReadRejects() {
        for (it in listOf(0, 10_000_001)) {
            try { PhraseEnvelope.create(master, phrase, it); fail() } catch (_: IllegalArgumentException) {}
        }
        val big = ByteArray(16 * 1024 * 1024 + 1)
        try { BackupFormat.write(ByteArrayOutputStream(), envelope, big, days); fail() } catch (_: IllegalArgumentException) {}
        try { BackupFormat.write(ByteArrayOutputStream(), envelope, null, listOf(SealedRecord(1, 1, big))); fail() } catch (_: IllegalArgumentException) {}
    }
}
