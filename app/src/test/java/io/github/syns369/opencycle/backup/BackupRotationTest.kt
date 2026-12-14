// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.backup

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupRotationTest {
    private fun name(d: Int) = "opencycle-2026-12-%02d-0312.opencycle".format(d)

    @Test fun fileName() {
        assertEquals("opencycle-2026-12-12-0312.opencycle", backupFileName(LocalDateTime.of(2026, 12, 12, 3, 12, 45)))
    }

    @Test fun rotationKeepsTen() {
        val all = (1..13).map { name(it) }.shuffled(java.util.Random(42))
        assertEquals((1..3).map { name(it) }, filesToDelete(all))
        assertEquals(emptyList<String>(), filesToDelete(all.take(10)))
    }

    @Test fun rotationIgnoresOtherFiles() {
        val junk = listOf("notes.txt", "opencycle-2026-12-01-0312.opencycle.bak", "opencycle-26-12-01-0312.opencycle", "photo.jpg")
        val all = junk + (1..12).map { name(it) }
        assertEquals(listOf(name(1), name(2)), filesToDelete(all))
    }

    @Test fun yearBoundaryAndTimeOfDay() {
        val a = "opencycle-2025-12-31-2359.opencycle"
        val b = "opencycle-2026-01-01-0000.opencycle"
        val c = "opencycle-2026-01-01-0001.opencycle"
        assertEquals(listOf(a, b), filesToDelete(listOf(c, b, a), keep = 1))
    }

    @Test fun invalidDatesIgnored() {
        val bad = listOf("opencycle-2026-13-45-2599.opencycle", "opencycle-2026-02-30-1200.opencycle", "opencycle-2026-01-01-2460.opencycle")
        val good = listOf("opencycle-2026-01-01-0000.opencycle", "opencycle-2026-01-02-0000.opencycle")
        assertEquals(listOf(good[0]), filesToDelete(bad + good, keep = 1))
    }

    @Test fun suffixedNamesAreRotatedAndOrderedAfterTheirBase() {
        val a = "opencycle-2026-12-01-0312.opencycle"
        val b = "opencycle-2026-12-01-0312-2.opencycle"
        val c = "opencycle-2026-12-01-0312-10.opencycle"
        assertEquals(listOf(a, b), filesToDelete(listOf(c, b, a, name(5)), keep = 2))
        assertEquals(b, uniqueBackupName(a, setOf(a)).replace("-2", "-2"))
        assertEquals("opencycle-2026-12-01-0312-3.opencycle", uniqueBackupName(a, setOf(a, b)))
    }
}
