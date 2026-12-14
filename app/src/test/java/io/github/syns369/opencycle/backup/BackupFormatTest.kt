// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    private val headerLen = 8 + 1 + 16 + 4 + 60

    private fun bytes(settings: ByteArray? = byteArrayOf(9, 8, 7), records: List<SealedRecord> = days): ByteArray {
        val o = ByteArrayOutputStream()
        BackupFormat.write(o, master, envelope, settings, records)
        return o.toByteArray()
    }

    /** Header read plus body opened with the right master. */
    private fun open(data: ByteArray): BackupContents {
        val h = BackupFormat.readHeader(ByteArrayInputStream(data))
        return BackupFormat.openBody(h.envelope.open(phrase), h)
    }

    private fun reason(data: ByteArray, body: Boolean = false): BadBackupException.Reason {
        try {
            if (body) open(data) else BackupFormat.readHeader(ByteArrayInputStream(data))
        } catch (e: BadBackupException) {
            return e.reason
        }
        fail("expected BadBackupException")
        throw IllegalStateException()
    }

    @Test fun writeReadRoundTrip() {
        val h = BackupFormat.readHeader(ByteArrayInputStream(bytes()))
        assertArrayEquals(envelope.salt, h.envelope.salt)
        assertEquals(1000, h.envelope.iterations)
        assertArrayEquals(envelope.wrappedMaster, h.envelope.wrappedMaster)
        assertArrayEquals(master, h.envelope.open(phrase))
        val c = BackupFormat.openBody(master, h)
        assertArrayEquals(byteArrayOf(9, 8, 7), c.settings)
        assertEquals(2, c.days.size)
        assertEquals(20001L, c.days[1].epochDay)
        assertEquals(222L, c.days[1].updatedAt)
        assertArrayEquals(days[1].blob, c.days[1].blob)
    }

    @Test fun roundTripWithoutSettings() {
        assertNull(open(bytes(null)).settings)
        assertEquals(0, open(bytes(null, emptyList())).days.size)
    }

    @Test fun noDayOrTimestampInClear() {
        val day = 20345L
        val updated = 1_765_432_100_123L
        val b = bytes(null, listOf(SealedRecord(day, updated, byteArrayOf(5, 5))))
        for (needle in listOf(ByteBuffer.allocate(8).putLong(day).array(), ByteBuffer.allocate(8).putLong(updated).array())) {
            assertFalse("found ${needle.toList()} in file", contains(b, needle))
        }
    }

    private fun contains(hay: ByteArray, needle: ByteArray): Boolean =
        (0..hay.size - needle.size).any { i -> needle.indices.all { hay[i + it] == needle[it] } }

    @Test fun bodyTamperingIsCorrupt() {
        val b = bytes()
        for (i in listOf(headerLen, headerLen + 15, b.size - 1)) {
            val t = b.copyOf().also { it[i] = (it[i] + 1).toByte() }
            assertEquals("flip $i", BadBackupException.Reason.CORRUPT, reason(t, body = true))
        }
        assertEquals(BadBackupException.Reason.CORRUPT, reason(b.copyOf(b.size - 1), body = true))
        assertEquals(BadBackupException.Reason.CORRUPT, reason(b.copyOf(headerLen + 3), body = true))
    }

    @Test fun bodyBoundToHeader() {
        // Same body behind another header (other salt / wrapped master for the same master) does not open.
        val other = PhraseEnvelope.create(master, phrase, 1000)
        val a = bytes()
        val o = ByteArrayOutputStream()
        BackupFormat.write(o, master, other, null, emptyList())
        val spliced = o.toByteArray().copyOf(headerLen) + a.copyOfRange(headerLen, a.size)
        assertEquals(BadBackupException.Reason.CORRUPT, reason(spliced, body = true))
    }

    @Test fun wrongPhraseThrowsWrongPhrase() {
        val h = BackupFormat.readHeader(ByteArrayInputStream(bytes()))
        for (p in listOf("", "one two", "alpha bravo charlie delta echo golf", "alpha bravo charlie delta echo foxtrot extra")) {
            try {
                h.envelope.open(p)
                fail("expected WrongPhraseException for '$p'")
            } catch (_: WrongPhraseException) {
            }
        }
    }

    /** The app was renamed OpenClue -> OpenCycle: files still start with the old magic so existing backups stay readable. */
    @Test fun keepsLegacyMagic() {
        assertTrue(bytes().copyOf(8).contentEquals("OPENCLUE".toByteArray(Charsets.US_ASCII)))
    }

    @Test fun badMagicRejected() {
        val b = bytes()
        b[0] = 'X'.code.toByte()
        assertEquals(BadBackupException.Reason.NOT_OPENCYCLE, reason(b))
        assertEquals(BadBackupException.Reason.TRUNCATED, reason(ByteArray(0)))
    }

    @Test fun newerVersionRejected() {
        val b = bytes()
        b[8] = 2
        assertEquals(BadBackupException.Reason.NEWER_VERSION, reason(b))
    }

    @Test fun truncatedHeaderRejected() {
        val b = bytes()
        for (cut in listOf(20, headerLen - 1)) {
            assertEquals("cut $cut", BadBackupException.Reason.TRUNCATED, reason(b.copyOf(cut)))
        }
    }

    @Test fun badIterationsRejected() {
        val b = bytes()
        val iter = b.copyOf().also { for (i in 25..28) it[i] = 0 }
        assertEquals(BadBackupException.Reason.CORRUPT, reason(iter))
    }

    @Test fun tamperedHeaderFailsAsWrongPhrase() {
        val b = bytes()
        b[25 + 3] = (b[25 + 3] + 1).toByte() // iterations changed: AAD mismatch
        val h = BackupFormat.readHeader(ByteArrayInputStream(b))
        try {
            h.envelope.open(phrase)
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

    @Test fun plaintextBoundsChecked() {
        // Lengths inside the decrypted payload are checked like before: huge / negative / trailing → CORRUPT.
        fun body(vararg parts: ByteArray) = parts.fold(ByteArray(0)) { a, p -> a + p }
        fun int(v: Int) = ByteBuffer.allocate(4).putInt(v).array()
        fun long(v: Long) = ByteBuffer.allocate(8).putLong(v).array()
        val bad = listOf(
            body(int(0x7f000000)),
            body(int(-2)),
            body(int(-1), int(-1)),
            body(int(-1), int(1), long(1), long(1), int(16 * 1024 * 1024 + 1)),
            body(int(-1), int(0), byteArrayOf(0)),
        )
        for ((i, plain) in bad.withIndex()) {
            val h = BackupFormat.readHeader(ByteArrayInputStream(bytes(null, emptyList())))
            val forged = BackupFormat.sealBodyForTest(master, h, plain)
            assertEquals("case $i", BadBackupException.Reason.CORRUPT, reason(forged, body = true))
        }
        val truncated = body(int(-1), int(2), long(1), long(1), int(0))
        val h = BackupFormat.readHeader(ByteArrayInputStream(bytes(null, emptyList())))
        assertEquals(BadBackupException.Reason.CORRUPT, reason(BackupFormat.sealBodyForTest(master, h, truncated), body = true))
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
            BackupFormat.readHeader(endless)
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
        try { BackupFormat.write(ByteArrayOutputStream(), master, envelope, big, days); fail() } catch (_: IllegalArgumentException) {}
        try { BackupFormat.write(ByteArrayOutputStream(), master, envelope, null, listOf(SealedRecord(1, 1, big))); fail() } catch (_: IllegalArgumentException) {}
    }
}
