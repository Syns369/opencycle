// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object BackupScheduler {
    const val WORK_NAME = "opencycle-auto-backup"

    /** Daily while charging when [enabled]; cancelled otherwise. Safe to call repeatedly. */
    fun sync(context: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<BackupWorker>(24, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiresCharging(true).build())
            .build()
        wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    const val FIRST_WORK_NAME = "opencycle-first-backup"

    /**
     * One backup as soon as possible, not waiting for the phone to charge: after the setup wizard, so the first
     * backup exists right away (the daily one only runs while charging). Same checks as the daily run.
     */
    fun runSoon(context: Context) {
        WorkManager.getInstance(context)
            .enqueueUniqueWork(FIRST_WORK_NAME, ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<BackupWorker>().build())
    }
}
