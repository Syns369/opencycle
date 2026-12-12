// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.backup

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

private val NAME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm")
private val PARSE_FORMAT = DateTimeFormatter.ofPattern("uuuu-MM-dd-HHmm").withResolverStyle(ResolverStyle.STRICT)
private val NAME_PATTERN = Regex("^openclue-\\d{4}-\\d{2}-\\d{2}-\\d{4}\\.openclue$")

fun backupFileName(now: LocalDateTime): String = "openclue-${now.format(NAME_FORMAT)}.openclue"

/** Names to delete so only the [keep] newest (by timestamp in the name) remain; oldest first. Other names are ignored. */
fun filesToDelete(existing: List<String>, keep: Int = 10): List<String> =
    existing.mapNotNull { n -> parseStamp(n)?.let { it to n } }
        .sortedBy { it.first }
        .map { it.second }
        .let { it.take((it.size - keep).coerceAtLeast(0)) }

private fun parseStamp(name: String): LocalDateTime? {
    if (!NAME_PATTERN.matches(name)) return null
    return try {
        LocalDateTime.parse(name.removePrefix("openclue-").removeSuffix(".openclue"), PARSE_FORMAT)
    } catch (_: java.time.format.DateTimeParseException) {
        null
    }
}
