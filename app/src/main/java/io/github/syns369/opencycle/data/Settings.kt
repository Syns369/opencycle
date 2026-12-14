// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.data

import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.clueCategoryIds
import io.github.syns369.opencycle.core.model.clueVocabulary
import io.github.syns369.opencycle.importer.mergeOptionMaps
import io.github.syns369.opencycle.core.model.normId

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
    /** Per custom category label, the options a Clue import added (never options the category already had). */
    val clueCustomOptions: Map<String, List<String>> = emptyMap(),
    /** Light or dark theme: follow the phone (default), or forced in Settings › Appearance. */
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

@Serializable
enum class ThemeMode { SYSTEM, LIGHT, DARK }

fun isDark(mode: ThemeMode, systemDark: Boolean): Boolean = when (mode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * Options of custom category [label] that came from Clue. Before any import recorded [Settings.clueCustomOptions],
 * a category counts as Clue's only if its key is a Clue type and every option is a known Clue option of that type.
 */
fun clueOptionsOf(label: String, s: Settings): Set<String> {
    if (s.clueCustomOptions.isNotEmpty()) return s.clueCustomOptions[label].orEmpty().toSet()
    return legacyClueOptions(label, s.customCategories[label].orEmpty())
}

private fun legacyClueOptions(label: String, options: List<String>): Set<String> {
    val key = normId(label)
    val known = clueVocabulary[key]?.takeIf { key in clueCategoryIds } ?: return emptySet()
    return if (options.isNotEmpty() && options.all { normId(it) in known }) options.toSet() else emptySet()
}

/**
 * Settings after a Clue import: new categories and options merged, the options Clue added recorded per category,
 * and the log-screen choice stored ([showClueOptions] null = no question was asked, keep the stored choice).
 * [newCustom] keys are already canonicalised onto existing categories.
 */
fun withImportedClue(
    s: Settings,
    newCustom: Map<String, List<String>>,
    newOptions: Map<String, List<String>>,
    showClueOptions: Boolean?,
): Settings {
    val clue = LinkedHashMap<String, List<String>>()
    if (s.clueCustomOptions.isEmpty()) {
        for ((k, v) in s.customCategories) legacyClueOptions(k, v).takeIf { it.isNotEmpty() }?.let { clue[k] = v.filter { o -> o in it } }
    } else {
        clue.putAll(s.clueCustomOptions)
    }
    for ((k, opts) in newCustom) {
        val had = s.customCategories[k].orEmpty()
        val have = clue[k].orEmpty()
        val added = opts.filter { it !in had && it !in have }.distinct()
        if (added.isNotEmpty()) clue[k] = have + added
    }
    return s.copy(
        customCategories = mergeOptionMaps(s.customCategories, newCustom),
        customOptions = mergeOptionMaps(s.customOptions, newOptions),
        clueCustomOptions = clue,
        clueOptionsShown = showClueOptions ?: s.clueOptionsShown,
    )
}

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
