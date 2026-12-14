// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.backup

import android.net.Uri
import java.io.FileNotFoundException
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import io.github.syns369.opencycle.OpenCycleApp

/** The one backup path, used by the worker and by "Back up now". */
object BackupRunner {
    /** One backup at a time in this process (worker and "Back up now"). */
    private val lock = Mutex()

    suspend fun run(app: OpenCycleApp): BackupResult = lock.withLock { runLocked(app) }

    private suspend fun runLocked(app: OpenCycleApp): BackupResult {
        val repo = app.repository
        repo.isLoaded.first { it }
        val uri = repo.settings.value.backupTreeUri
        if (uri == null || !hasTreePermission(app, uri)) {
            return BackupResult.Failure(FileNotFoundException("no backup folder access"))
        }
        return withContext(Dispatchers.IO) {
            try {
                BackupJob(
                    SafBackupTarget(app, Uri.parse(uri)),
                    { LocalDateTime.now() },
                    { repo.writeBackup(it) },
                    { repo.updateSettings { s -> s.copy(lastBackupOk = System.currentTimeMillis()) } },
                ).run()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                BackupResult.Failure(e)
            }
        }
    }
}
