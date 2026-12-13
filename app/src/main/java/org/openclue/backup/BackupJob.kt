// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.backup

import java.io.OutputStream
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException

/** Where backup files go. Blocking calls: run the job off the main thread. */
interface BackupTarget {
    fun list(): List<String>
    fun create(name: String): OutputStream
    fun delete(name: String)
    fun rename(from: String, to: String)
}

sealed interface BackupResult {
    data class Success(val name: String) : BackupResult
    data class Failure(val cause: Throwable) : BackupResult
}

/**
 * One backup run: write a new file, rotate to the newest 10, then call [onSuccess] (which records
 * the last-success date). A failure leaves that date untouched and removes a half-written file.
 */
class BackupJob(
    private val target: BackupTarget,
    private val clock: () -> LocalDateTime,
    private val write: suspend (OutputStream) -> Unit,
    private val onSuccess: suspend () -> Unit,
) {
    suspend fun run(): BackupResult {
        // Written under a name rotation never matches, then renamed: a failure or a concurrent
        // run can never touch a finished backup.
        val tmp = "$TMP_PREFIX${System.currentTimeMillis()}"
        try {
            target.create(tmp).use { write(it) }
        } catch (e: Throwable) {
            ignoring { target.delete(tmp) }
            if (e is CancellationException) throw e
            return BackupResult.Failure(e)
        }
        val name: String
        try {
            name = uniqueBackupName(backupFileName(clock()), target.list().toSet())
            target.rename(tmp, name)
        } catch (e: Throwable) {
            ignoring { target.delete(tmp) }
            if (e is CancellationException) throw e
            return BackupResult.Failure(e)
        }
        // The file is complete; rotation problems must not turn it into a failure.
        ignoring { filesToDelete(target.list() - name, keep = 9).forEach { ignoring { target.delete(it) } } }
        return try {
            onSuccess()
            BackupResult.Success(name)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            BackupResult.Failure(e)
        }
    }

    companion object {
        const val TMP_PREFIX = ".openclue-tmp-"
    }
}

internal inline fun ignoring(f: () -> Unit) {
    try {
        f()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // best effort
    }
}
