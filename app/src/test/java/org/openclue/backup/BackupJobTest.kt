// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.backup

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import java.time.LocalDateTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeTarget(initial: List<String> = emptyList()) : BackupTarget {
    val files = LinkedHashMap<String, ByteArray>().apply { initial.forEach { put(it, ByteArray(0)) } }
    var createFails = false
    override fun list() = files.keys.toList()
    override fun create(name: String): OutputStream {
        if (createFails) throw IOException("folder gone")
        files[name] = ByteArray(0)
        return object : ByteArrayOutputStream() {
            override fun flush() { files[name] = toByteArray() }
            override fun close() { files[name] = toByteArray() }
        }
    }
    override fun delete(name: String) { files.remove(name) }
    override fun rename(from: String, to: String) { files[to] = files.remove(from)!! }
}

class BackupJobTest {
    private val now = LocalDateTime.of(2026, 12, 12, 3, 12)
    private fun old(d: Int) = "openclue-2026-12-%02d-0312.openclue".format(d)

    @Test fun successWritesRotatesAndMarksOk() = runBlocking {
        val target = FakeTarget((1..10).map { old(it) })
        var marked = 0
        val job = BackupJob(target, { now }, { it.write(byteArrayOf(1, 2, 3)) }, { marked++ })
        val r = job.run()
        assertEquals(BackupResult.Success("openclue-2026-12-12-0312.openclue"), r)
        assertEquals(10, target.files.size)
        assertFalse(old(1) in target.files)
        assertTrue(target.files["openclue-2026-12-12-0312.openclue"]!!.contentEquals(byteArrayOf(1, 2, 3)))
        assertEquals(1, marked)
    }

    @Test fun createFailureIsFailureAndNotMarked() = runBlocking {
        val target = FakeTarget(listOf(old(1))).apply { createFails = true }
        var marked = 0
        val r = BackupJob(target, { now }, { }, { marked++ }).run()
        assertTrue(r is BackupResult.Failure)
        assertEquals(0, marked)
        assertEquals(listOf(old(1)), target.files.keys.toList())
    }

    @Test fun partialFileDeletedOnWriteFailureAndOldOnesKept() = runBlocking {
        val target = FakeTarget((1..10).map { old(it) })
        var marked = 0
        val r = BackupJob(target, { now }, { it.write(1); throw IOException("disk full") }, { marked++ }).run()
        assertTrue(r is BackupResult.Failure)
        assertEquals(0, marked)
        assertEquals((1..10).map { old(it) }, target.files.keys.toList())
    }

    @Test fun markFailureDoesNotDeleteTheNewBackupButReportsFailure() = runBlocking {
        val target = FakeTarget()
        val r = BackupJob(target, { now }, { it.write(7) }, { throw IllegalStateException("x") }).run()
        assertTrue(r is BackupResult.Failure)
        assertTrue("openclue-2026-12-12-0312.openclue" in target.files)
    }

    @Test fun rotationNeverDeletesTheNewFileEvenWithFutureStamps() = runBlocking {
        val future = (1..10).map { "openclue-2030-01-%02d-0312.openclue".format(it) }
        val target = FakeTarget(future)
        val r = BackupJob(target, { now }, { it.write(1) }, { }).run()
        assertTrue(r is BackupResult.Success)
        assertTrue("openclue-2026-12-12-0312.openclue" in target.files)
        assertEquals(10, target.files.size)
        assertFalse(future[0] in target.files)
    }

    @Test fun sameMinuteTwiceKeepsBothAndNamesSecondWithSuffix() = runBlocking {
        val target = FakeTarget()
        BackupJob(target, { now }, { it.write(1) }, { }).run()
        val r = BackupJob(target, { now }, { it.write(2) }, { }).run()
        assertEquals(BackupResult.Success("openclue-2026-12-12-0312-2.openclue"), r)
        assertEquals(setOf("openclue-2026-12-12-0312.openclue", "openclue-2026-12-12-0312-2.openclue"), target.files.keys)
    }

    @Test fun failedSecondRunInSameMinuteKeepsFirstFileAndLeavesNoTemp() = runBlocking {
        val target = FakeTarget()
        BackupJob(target, { now }, { it.write(1) }, { }).run()
        val r = BackupJob(target, { now }, { it.write(2); throw IOException("x") }, { }).run()
        assertTrue(r is BackupResult.Failure)
        assertEquals(listOf("openclue-2026-12-12-0312.openclue"), target.files.keys.toList())
    }
}
