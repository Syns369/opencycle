// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.backup

import org.junit.Assert.assertEquals
import org.junit.Test
import io.github.syns369.opencycle.data.Settings

class BackupStatusTest {
    private val day = 24L * 3600 * 1000
    private val now = 1_800_000_000_000L

    @Test fun neverBackedUpNoFolder() = assertEquals(BackupBanner.NO_FOLDER, backupBanner(Settings(), true, now))

    // Folder chosen in the setup wizard, no backup yet: Home must not ask to choose a folder again.
    @Test fun neverBackedUpWithFolder() =
        assertEquals(BackupBanner.NEVER, backupBanner(Settings(backupTreeUri = "content://tree/x"), true, now))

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
