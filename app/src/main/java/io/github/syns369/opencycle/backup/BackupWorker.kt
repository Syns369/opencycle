// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.backup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import io.github.syns369.opencycle.OpenCycleApp

class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as OpenCycleApp
        // Switched off since this run was queued: nothing to do.
        if (!app.vault.isInitialized) return Result.success()
        app.repository.isLoaded.first { it }
        if (!app.repository.settings.value.autoBackup) return Result.success()
        // Skipped (not failed) while the phrase is unconfirmed: a backup made now would open with a phrase nobody saw.
        if (!app.repository.settings.value.phraseSaved) return Result.success()
        // A backup already succeeded in the last 20 hours: nothing to add.
        if (!shouldRunAutoBackup(app.repository.settings.value.lastBackupOk, System.currentTimeMillis())) return Result.success()
        return when (BackupRunner.run(app)) {
            is BackupResult.Success -> Result.success()
            // Failed: lastBackupOk is untouched, so Home keeps warning. Try again a few times.
            is BackupResult.Failure -> if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val MAX_RETRIES = 3
    }
}
