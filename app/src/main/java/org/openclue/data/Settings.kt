// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.data

import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.openclue.core.model.DayEntry
import org.openclue.core.model.clueCategoryIds
import org.openclue.core.model.normId

@Serializable
data class Settings(
    val hiddenCategories: Set<String> = emptySet(),
    val customCategories: Map<String, List<String>> = emptyMap(),
    /** Extra options (raw ids) added to a default category, e.g. from a Clue import. */
    val customOptions: Map<String, List<String>> = emptyMap(),
    val confirmedCycles: Set<Long> = emptySet(),
    val alertsDisabled: Boolean = false,
    val autoBackup: Boolean = false,
    val backupTreeUri: String? = null,
    val lastBackupOk: Long? = null, // epoch millis
    val phraseSaved: Boolean = false,
    /** First-launch wizard finished (or a backup was restored through it). */
    val setupDone: Boolean = false,
    /** Clue's extra options and categories appear on the log screen (asked at import; data is kept either way). */
    val clueOptionsShown: Boolean = true,
    /** Custom category labels created by a Clue import. */
    val clueCategories: Set<String> = emptySet(),
)

/**
 * A custom category came from Clue: recorded at import, or, for imports made before that record
 * existed (empty [Settings.clueCategories]), its key is a known Clue type. The user's own categories never count.
 */
fun isClueCategory(label: String, s: Settings): Boolean =
    label in s.clueCategories || (s.clueCategories.isEmpty() && normId(label) in clueCategoryIds)

internal val AppJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

private val PrettyJson = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

fun settingsToBytes(s: Settings): ByteArray = AppJson.encodeToString(s).toByteArray(Charsets.UTF_8)

fun settingsFromBytes(b: ByteArray): Settings = AppJson.decodeFromString(String(b, Charsets.UTF_8))

@Serializable
private class ExportDoc(val entries: List<DayEntry>, val settings: Settings)

fun exportToJson(entries: List<DayEntry>, settings: Settings): String =
    PrettyJson.encodeToString(ExportDoc(entries, settings))

/** RFC 4180: CRLF row ends, fields quoted when they hold a comma, quote, CR or LF. */
fun entriesToCsv(entries: List<DayEntry>): String {
    val sb = StringBuilder("date,flow,tags,note\r\n")
    for (e in entries) {
        val tags = e.tags.entries.flatMap { (cat, opts) -> opts.map { "$cat:$it" } }.joinToString(";")
        sb.append(csvField(LocalDate.ofEpochDay(e.date).toString())).append(',')
            .append(csvField(e.flow?.name ?: "")).append(',')
            .append(csvField(tags)).append(',')
            .append(csvField(e.note)).append("\r\n")
    }
    return sb.toString()
}

/** Flow NONE is an explicit log and is kept; only no flow, no tags and a blank note is empty. */
fun isEmptyEntry(e: DayEntry): Boolean = e.flow == null && e.tags.values.all { it.isEmpty() } && e.note.isBlank()

/**
 * Prefixes a quote on cells a spreadsheet would read as a formula (= + @ tab CR), then applies RFC 4180 quoting.
 * "-" is not prefixed, so notes such as "- bought pads" stay intact.
 */
private fun csvField(raw: String): String {
    val v = if (raw.isNotEmpty() && raw[0] in "=+@\t\r") "'$raw" else raw
    return csvQuote(v)
}

private fun csvQuote(v: String): String =
    if (v.any { it == ',' || it == '"' || it == '\r' || it == '\n' }) "\"" + v.replace("\"", "\"\"") + "\"" else v

/** Custom categories counted as Clue's by the legacy rule of [isClueCategory], so the first recorded import keeps them. */
fun legacyClueCategories(s: Settings): Set<String> =
    if (s.clueCategories.isEmpty()) s.customCategories.keys.filter { normId(it) in clueCategoryIds }.toSet() else emptySet()
