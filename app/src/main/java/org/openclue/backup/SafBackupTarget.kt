// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.backup

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.FileNotFoundException
import java.io.IOException
import java.io.OutputStream

/** A folder chosen with the system folder picker (Storage Access Framework). */
class SafBackupTarget(private val context: Context, treeUri: Uri) : BackupTarget {
    private val dir: DocumentFile? = DocumentFile.fromTreeUri(context, treeUri)

    private fun folder(): DocumentFile = dir?.takeIf { it.exists() && it.isDirectory && it.canWrite() }
        ?: throw FileNotFoundException("backup folder not reachable")

    override fun list(): List<String> = folder().listFiles().mapNotNull { it.name }

    override fun create(name: String): OutputStream {
        val d = folder()
        val file = d.createFile("application/octet-stream", name) ?: throw IOException("cannot create $name")
        return context.contentResolver.openOutputStream(file.uri, "w") ?: throw IOException("cannot open $name")
    }

    override fun delete(name: String) {
        folder().findFile(name)?.delete()
    }

    override fun rename(from: String, to: String) {
        val f = folder().findFile(from) ?: throw FileNotFoundException(from)
        if (!f.renameTo(to)) throw IOException("cannot rename to $to")
    }
}

/** True while the app still holds read+write access to [treeUri]. */
fun hasTreePermission(context: Context, treeUri: String?): Boolean =
    treeUri != null && context.contentResolver.persistedUriPermissions.any {
        it.uri.toString() == treeUri && it.isReadPermission && it.isWritePermission
    }
