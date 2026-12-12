// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.backup

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val NAME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm")
private val NAME_PATTERN = Regex("^openclue-\\d{4}-\\d{2}-\\d{2}-\\d{4}\\.openclue$")

fun backupFileName(now: LocalDateTime): String = "openclue-${now.format(NAME_FORMAT)}.openclue"

/** Names to delete so only the [keep] newest (by timestamp in the name) remain; oldest first. Other names are ignored. */
fun filesToDelete(existing: List<String>, keep: Int = 10): List<String> =
    existing.filter { NAME_PATTERN.matches(it) }
        .sorted() // fixed-width timestamp: lexicographic == chronological
        .let { it.take((it.size - keep).coerceAtLeast(0)) }
