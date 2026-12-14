// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.importer

import java.math.BigDecimal
import java.time.DateTimeException
import java.time.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.core.model.defaultCategories

/** The file is neither a Clue export zip nor a measurements.json. */
class NotAClueExportException : Exception("not a Clue export")

/** [missing] is true when the zip is encrypted and no password was given. */
class WrongPasswordException(val missing: Boolean = false) : Exception(if (missing) "password required" else "wrong password")

/**
 * [customCategories]: Clue type id -> option labels (custom-category convention, see Category).
 * [customOptions]: default category id -> raw option ids that the defaults do not list.
 */
data class ClueImportResult(
    val days: List<DayEntry>,
    val customCategories: Map<String, List<String>>,
    val skippedRecords: Int,
    val customOptions: Map<String, List<String>> = emptyMap(),
)

/** Prefixes of the note lines made from Clue's weight, BBT and free tags; resolved from string resources at import time. */
data class ClueNoteLabels(val weight: String = "Weight", val bbt: String = "BBT", val tag: String = "Tag")

private val flowLevels = mapOf("light" to Flow.LIGHT, "medium" to Flow.MEDIUM, "heavy" to Flow.HEAVY, "very_heavy" to Flow.HEAVY)

/** Clue type id -> OpenCycle default category id. */
private val knownTypes = mapOf("pain" to "pain", "feelings" to "mood", "energy" to "energy", "skin" to "skin", "discharge" to "discharge")

/** Clue option id -> OpenCycle option id, per OpenCycle category. Options absent here are kept raw and registered as custom options. */
private val optionMap: Map<String, Map<String, String>> = mapOf(
    "pain" to mapOf("migraine" to "headache"),
    "mood" to mapOf("fine" to "calm", "angry" to "irritable"),
    "energy" to mapOf("exhausted" to "low", "tired" to "low", "ok" to "normal", "energetic" to "high"),
    "skin" to mapOf("good" to "clear", "ok" to "clear"),
    "discharge" to mapOf("none" to "dry"),
)

private val defaultOptions: Map<String, Set<String>> = defaultCategories.associate { it.id to it.options.toSet() }

private class DayAcc {
    var period: Flow? = null
    var spotting = false
    val tags = LinkedHashMap<String, LinkedHashSet<String>>()
    val notes = ArrayList<Pair<Int, String>>() // (order, line)
}

/** Underscored Clue id -> display label. */
fun clueOptionLabel(id: String): String = id.replace('_', ' ')

fun sleepBucket(minutes: Double): String = when {
    minutes < 360 -> "bad"
    minutes < 420 -> "ok"
    else -> "good"
}

/**
 * Pure. Records dated after [today] are left out and counted as skipped.
 * @throws NotAClueExportException when [json] is not a JSON array.
 */
fun parseClueMeasurements(json: String, today: LocalDate, labels: ClueNoteLabels = ClueNoteLabels()): ClueImportResult {
    val root = try {
        Json.parseToJsonElement(json)
    } catch (e: Exception) {
        throw NotAClueExportException()
    }
    val records = root as? JsonArray ?: throw NotAClueExportException()
    val days = HashMap<Long, DayAcc>()
    val custom = LinkedHashMap<String, LinkedHashSet<String>>()
    val extra = LinkedHashMap<String, LinkedHashSet<String>>()
    var skipped = 0
    for (rec in records) {
        val ok = try {
            applyRecord(rec, today.toEpochDay(), labels, days, custom, extra)
        } catch (e: Exception) {
            false
        }
        if (!ok) skipped++
    }
    val entries = days.entries.sortedBy { it.key }.map { (date, a) ->
        DayEntry(
            date = date,
            flow = a.period ?: if (a.spotting) Flow.SPOTTING else null,
            tags = a.tags.mapValues { it.value.toList() },
            note = a.notes.sortedWith(compareBy({ it.first }, { it.second })).joinToString("\n") { it.second },
        )
    }
    return ClueImportResult(entries, custom.mapValues { it.value.toList() }, skipped, extra.mapValues { it.value.toList() })
}

private fun JsonElement.text(): String? = (this as? JsonPrimitive)?.takeIf { it.isString }?.content

private fun optionsOf(elements: List<JsonElement>): List<String> = elements.flatMap { el ->
    val o = el as? JsonObject ?: return@flatMap emptyList()
    val single = o["option"]?.text()?.let { listOf(it) } ?: emptyList()
    val many = (o["options"] as? JsonArray)?.mapNotNull { it.text() } ?: emptyList()
    (single + many).map { it.trim() }.filter { it.isNotEmpty() }
}

private fun numberOf(elements: List<JsonElement>, field: String): BigDecimal? {
    val p = (elements.firstOrNull() as? JsonObject)?.get(field) as? JsonPrimitive ?: return null
    if (p.isString) return null
    return try { BigDecimal(p.content) } catch (e: NumberFormatException) { null }
}

private fun applyRecord(
    rec: JsonElement,
    lastDay: Long,
    labels: ClueNoteLabels,
    days: HashMap<Long, DayAcc>,
    custom: MutableMap<String, LinkedHashSet<String>>,
    extra: MutableMap<String, LinkedHashSet<String>>,
): Boolean {
    val obj = rec as? JsonObject ?: return false
    val date = obj["date"]?.text()?.let {
        try { LocalDate.parse(it).toEpochDay() } catch (e: DateTimeException) { null }
    } ?: return false
    if (date > lastDay) return false
    val type = obj["type"]?.text()?.trim()?.takeIf { it.isNotEmpty() } ?: return false
    val elements = when (val v = obj["value"]) {
        is JsonArray -> v.toList()
        is JsonObject -> listOf(v)
        else -> return false
    }
    val acc = { days.getOrPut(date) { DayAcc() } }
    fun tag(cat: String, option: String) { acc().tags.getOrPut(cat) { LinkedHashSet() }.add(option) }
    fun customTag(cat: String, optionId: String) {
        val label = clueOptionLabel(optionId)
        custom.getOrPut(cat) { LinkedHashSet() }.add(label)
        tag(cat, label)
    }
    fun knownTag(cat: String, clueId: String) {
        val optionId = optionMap[cat]?.get(clueId) ?: clueId
        tag(cat, optionId)
        if (optionId !in defaultOptions.getValue(cat)) extra.getOrPut(cat) { LinkedHashSet() }.add(optionId)
    }

    when (type) {
        "period" -> {
            val first = optionsOf(elements).firstOrNull() ?: return false
            acc().period = flowLevels[first] ?: Flow.MEDIUM
        }
        "spotting" -> {
            if (optionsOf(elements).isEmpty()) return false
            acc().spotting = true
        }
        "sleep_duration" -> {
            val minutes = numberOf(elements, "minutes")?.takeIf { it.signum() >= 0 } ?: return false
            tag("sleep", sleepBucket(minutes.toDouble()))
        }
        "weight" -> {
            val kg = numberOf(elements, "kilograms") ?: return false
            acc().notes.add(1 to "${labels.weight}: ${kg.stripTrailingZeros().toPlainString()} kg")
        }
        "bbt" -> {
            val c = numberOf(elements, "celsius") ?: return false
            acc().notes.add(2 to "${labels.bbt}: ${c.stripTrailingZeros().toPlainString()} °C")
        }
        "tags" -> {
            val texts = optionsOf(elements)
            if (texts.isEmpty()) return false
            texts.forEach { acc().notes.add(0 to "${labels.tag}: $it") }
        }
        "sex_life" -> {
            val opts = optionsOf(elements)
            if (opts.isEmpty()) return false
            opts.forEach { if (it == "high_sex_drive") tag("libido", "high") else customTag("sex_life", it) }
        }
        else -> {
            val opts = optionsOf(elements)
            if (opts.isEmpty()) return false
            val cat = knownTypes[type] ?: type.takeIf { it in defaultOptions }
            if (cat != null) opts.forEach { knownTag(cat, it) } else opts.forEach { customTag(type, it) }
        }
    }
    return true
}

/**
 * Merges an imported day into the stored one: stored flow wins, tags are unioned per category,
 * imported note lines are appended unless the stored note already has them (so re-importing is a no-op).
 */
fun mergeImported(stored: DayEntry?, imported: DayEntry): DayEntry {
    if (stored == null) return imported
    val tags = LinkedHashMap<String, List<String>>(stored.tags)
    for ((cat, opts) in imported.tags) {
        val have = tags[cat].orEmpty()
        tags[cat] = have + opts.filter { it !in have }
    }
    val haveLines = stored.note.lines().toSet()
    val newLines = imported.note.lines().filter { it.isNotBlank() && it !in haveLines }
    val note = when {
        newLines.isEmpty() -> stored.note
        stored.note.isBlank() -> newLines.joinToString("\n")
        else -> stored.note + "\n" + newLines.joinToString("\n")
    }
    return DayEntry(stored.date, stored.flow ?: imported.flow, tags, note)
}

/** Union of option lists per key, keeping the existing order and adding only new options. */
fun mergeOptionMaps(base: Map<String, List<String>>, add: Map<String, List<String>>): Map<String, List<String>> {
    val out = LinkedHashMap(base)
    for ((k, v) in add) {
        val have = out[k].orEmpty()
        out[k] = have + v.filter { it !in have }.distinct()
    }
    return out
}
