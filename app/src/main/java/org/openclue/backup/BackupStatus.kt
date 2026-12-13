// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.backup

import org.openclue.data.Settings

enum class BackupBanner { NEVER, STALE, NO_ACCESS }

private const val STALE_AFTER_MS = 7L * 24 * 3600 * 1000

/** Which backup warning Home shows, if any. [permissionOk] is whether the persisted folder permission still exists. */
fun backupBanner(s: Settings, permissionOk: Boolean, nowMillis: Long): BackupBanner? = when {
    s.backupTreeUri != null && !permissionOk -> BackupBanner.NO_ACCESS
    s.lastBackupOk == null -> BackupBanner.NEVER
    nowMillis - s.lastBackupOk > STALE_AFTER_MS -> BackupBanner.STALE
    else -> null
}
