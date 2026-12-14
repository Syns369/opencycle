// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.backup

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

private val NAME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm")
private val PARSE_FORMAT = DateTimeFormatter.ofPattern("uuuu-MM-dd-HHmm").withResolverStyle(ResolverStyle.STRICT)
private val NAME_PATTERN = Regex("^opencycle-\\d{4}-\\d{2}-\\d{2}-\\d{4}(-\\d+)?\\.opencycle$")

fun backupFileName(now: LocalDateTime): String = "opencycle-${now.format(NAME_FORMAT)}.opencycle"

/** Names to delete so only the [keep] newest (by timestamp in the name) remain; oldest first. Other names are ignored. */
fun filesToDelete(existing: List<String>, keep: Int = 10): List<String> =
    existing.mapNotNull { n -> parseStamp(n)?.let { (it to seqOf(n)) to n } }
        .sortedWith(compareBy({ it.first.first }, { it.first.second }))
        .map { it.second }
        .let { it.take((it.size - keep).coerceAtLeast(0)) }

/** [base] if free, else the same name with "-2", "-3"... before ".opencycle". */
fun uniqueBackupName(base: String, existing: Set<String>): String {
    if (base !in existing) return base
    val stem = base.removeSuffix(".opencycle")
    var n = 2
    while ("$stem-$n.opencycle" in existing) n++
    return "$stem-$n.opencycle"
}

private val SEQ_PATTERN = Regex("-(\\d+)\\.opencycle$")

/** 1 for the plain name, n for "...-n.opencycle". */
private fun seqOf(name: String): Int =
    if (name.length > "opencycle-0000-00-00-0000.opencycle".length) SEQ_PATTERN.find(name)!!.groupValues[1].toInt() else 1

private fun parseStamp(name: String): LocalDateTime? {
    if (!NAME_PATTERN.matches(name)) return null
    return try {
        LocalDateTime.parse(name.removePrefix("opencycle-").removeSuffix(".opencycle").take(15), PARSE_FORMAT)
    } catch (_: java.time.format.DateTimeParseException) {
        null
    }
}
