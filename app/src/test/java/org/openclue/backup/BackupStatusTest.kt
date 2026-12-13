// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.backup

import org.junit.Assert.assertEquals
import org.junit.Test
import org.openclue.data.Settings

class BackupStatusTest {
    private val day = 24L * 3600 * 1000
    private val now = 1_800_000_000_000L

    @Test fun neverBackedUp() = assertEquals(BackupBanner.NEVER, backupBanner(Settings(), true, now))

    @Test fun staleAfterSevenDays() {
        assertEquals(BackupBanner.STALE, backupBanner(Settings(lastBackupOk = now - 8 * day), true, now))
        assertEquals(null, backupBanner(Settings(lastBackupOk = now - 6 * day), true, now))
        assertEquals(null, backupBanner(Settings(lastBackupOk = now - 7 * day), true, now))
    }

    @Test fun lostPermissionWinsWhenAFolderWasChosen() {
        val s = Settings(backupTreeUri = "content://x", lastBackupOk = now)
        assertEquals(BackupBanner.NO_ACCESS, backupBanner(s, false, now))
        assertEquals(null, backupBanner(s, true, now))
    }

    @Test fun noFolderMeansPermissionIsIrrelevant() =
        assertEquals(null, backupBanner(Settings(lastBackupOk = now), false, now))
}
