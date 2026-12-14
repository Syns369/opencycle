// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.backup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupFreshnessTest {
    private val hour = 3600L * 1000
    private val now = 1_800_000_000_000L

    @Test fun neverBackedUpRuns() = assertTrue(shouldRunAutoBackup(null, now))

    @Test fun recentBackupSkips() {
        assertFalse(shouldRunAutoBackup(now - 1 * hour, now))
        assertFalse(shouldRunAutoBackup(now - 19 * hour, now))
    }

    @Test fun twentyHoursOrMoreRuns() {
        assertTrue(shouldRunAutoBackup(now - 20 * hour, now))
        assertTrue(shouldRunAutoBackup(now - 30 * hour, now))
    }

    @Test fun clockWentBackRuns() = assertTrue(shouldRunAutoBackup(now + 5 * hour, now))
}
