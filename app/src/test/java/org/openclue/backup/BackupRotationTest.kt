// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.backup

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupRotationTest {
    private fun name(d: Int) = "openclue-2026-12-%02d-0312.openclue".format(d)

    @Test fun fileName() {
        assertEquals("openclue-2026-12-12-0312.openclue", backupFileName(LocalDateTime.of(2026, 12, 12, 3, 12, 45)))
    }

    @Test fun rotationKeepsTen() {
        val all = (1..13).map { name(it) }.shuffled(java.util.Random(42))
        assertEquals((1..3).map { name(it) }, filesToDelete(all))
        assertEquals(emptyList<String>(), filesToDelete(all.take(10)))
    }

    @Test fun rotationIgnoresOtherFiles() {
        val junk = listOf("notes.txt", "openclue-2026-12-01-0312.openclue.bak", "openclue-26-12-01-0312.openclue", "photo.jpg")
        val all = junk + (1..12).map { name(it) }
        assertEquals(listOf(name(1), name(2)), filesToDelete(all))
    }

    @Test fun yearBoundaryAndTimeOfDay() {
        val a = "openclue-2025-12-31-2359.openclue"
        val b = "openclue-2026-01-01-0000.openclue"
        val c = "openclue-2026-01-01-0001.openclue"
        assertEquals(listOf(a, b), filesToDelete(listOf(c, b, a), keep = 1))
    }

    @Test fun invalidDatesIgnored() {
        val bad = listOf("openclue-2026-13-45-2599.openclue", "openclue-2026-02-30-1200.openclue", "openclue-2026-01-01-2460.openclue")
        val good = listOf("openclue-2026-01-01-0000.openclue", "openclue-2026-01-02-0000.openclue")
        assertEquals(listOf(good[0]), filesToDelete(bad + good, keep = 1))
    }

    @Test fun suffixedNamesAreRotatedAndOrderedAfterTheirBase() {
        val a = "openclue-2026-12-01-0312.openclue"
        val b = "openclue-2026-12-01-0312-2.openclue"
        val c = "openclue-2026-12-01-0312-10.openclue"
        assertEquals(listOf(a, b), filesToDelete(listOf(c, b, a, name(5)), keep = 2))
        assertEquals(b, uniqueBackupName(a, setOf(a)).replace("-2", "-2"))
        assertEquals("openclue-2026-12-01-0312-3.openclue", uniqueBackupName(a, setOf(a, b)))
    }

    @Test fun tempNamesAreNeverRotated() =
        assertEquals(emptyList<String>(), filesToDelete(listOf(".openclue-tmp-123"), keep = 0))
}
