// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.openclue.backup.BackupFormat
import org.openclue.backup.PhraseEnvelope
import org.openclue.core.model.DayEntry
import org.openclue.core.model.Flow

class StorageTest {
    private val phrase = "alpha bravo charlie delta echo foxtrot"

    @Test
    fun envelopeCodecRoundTrip() {
        val master = ByteArray(32) { it.toByte() }
        val e = PhraseEnvelope.create(master, phrase, iterations = 10)
        val d = EnvelopeCodec.decode(EnvelopeCodec.encode(e))
        assertArrayEquals(e.salt, d.salt)
        assertEquals(e.iterations, d.iterations)
        assertArrayEquals(e.wrappedMaster, d.wrappedMaster)
    }

    @Test
    fun envelopeCodecRejectsBadIterationsAndVersion() {
        val e = PhraseEnvelope.create(ByteArray(32), phrase, iterations = 10)
        val bytes = EnvelopeCodec.encode(e)
        val badVersion = bytes.copyOf().also { it[0] = 9 }
        try { EnvelopeCodec.decode(badVersion); fail() } catch (_: IllegalArgumentException) {}
        val zeroIter = EnvelopeCodec.encode(PhraseEnvelope(e.salt, 0, e.wrappedMaster))
        try { EnvelopeCodec.decode(zeroIter); fail() } catch (_: IllegalArgumentException) {}
    }

    @Test
    fun storedEnvelopeThroughBackupOpensWithPhrase() {
        val master = ByteArray(32) { (it * 3).toByte() }
        val stored = EnvelopeCodec.decode(EnvelopeCodec.encode(PhraseEnvelope.create(master, phrase, iterations = 10)))
        val out = ByteArrayOutputStream()
        BackupFormat.write(out, master, stored, null, emptyList())
        val read = BackupFormat.readHeader(ByteArrayInputStream(out.toByteArray()))
        assertArrayEquals(master, read.envelope.open(phrase))
        assertEquals(0, BackupFormat.openBody(master, read).days.size)
    }

    @Test
    fun emptyEntryRule() {
        assertTrue(isEmptyEntry(DayEntry(1)))
        assertTrue(isEmptyEntry(DayEntry(1, null, mapOf("mood" to emptyList()), "  \n")))
        assertFalse(isEmptyEntry(DayEntry(1, Flow.NONE)))
        assertFalse(isEmptyEntry(DayEntry(1, null, mapOf("mood" to listOf("calm")))))
        assertFalse(isEmptyEntry(DayEntry(1, null, emptyMap(), "x")))
    }

    @Test
    fun csvNeutralizesFormulas() {
        val csv = entriesToCsv(listOf(DayEntry(19000, null, emptyMap(), "=1+1"), DayEntry(19001, null, emptyMap(), "-5")))
        val lines = csv.split("\r\n")
        assertEquals("2022-01-08,,,'=1+1", lines[1])
        assertEquals("2022-01-09,,,'-5", lines[2])
    }
}
