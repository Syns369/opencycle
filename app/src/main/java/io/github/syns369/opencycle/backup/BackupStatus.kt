// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.backup

import io.github.syns369.opencycle.data.Settings

/** NO_FOLDER: no folder chosen yet. NEVER: a folder is chosen but no backup succeeded yet. */
enum class BackupBanner { NO_FOLDER, NEVER, STALE, NO_ACCESS }

private const val STALE_AFTER_MS = 7L * 24 * 3600 * 1000

/** Which backup warning Home shows, if any. [permissionOk] is whether the persisted folder permission still exists. */
fun backupBanner(s: Settings, permissionOk: Boolean, nowMillis: Long): BackupBanner? = when {
    s.backupTreeUri != null && !permissionOk -> BackupBanner.NO_ACCESS
    s.lastBackupOk == null && s.backupTreeUri == null -> BackupBanner.NO_FOLDER
    s.lastBackupOk == null -> BackupBanner.NEVER
    nowMillis - s.lastBackupOk > STALE_AFTER_MS -> BackupBanner.STALE
    else -> null
}

private const val AUTO_BACKUP_MIN_GAP_MS = 20L * 3600 * 1000

/** False when the last successful backup is under 20 hours old, so re-enabling or re-queuing never piles up files. */
fun shouldRunAutoBackup(lastOk: Long?, now: Long): Boolean = lastOk == null || now < lastOk || now - lastOk >= AUTO_BACKUP_MIN_GAP_MS
