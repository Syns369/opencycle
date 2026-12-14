// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.model

/** A field-level change to one day, applied to the latest stored entry at write time. */
sealed interface LogEdit {
    data class SetFlow(val flow: Flow?) : LogEdit
    data class ToggleTag(val categoryId: String, val optionId: String) : LogEdit
    data class SetNote(val note: String) : LogEdit
}

/** Applies [edit] to [entry] (or a fresh entry for [day] when none is stored), keeping every other field. */
fun applyEdit(entry: DayEntry?, day: Long, edit: LogEdit): DayEntry {
    val cur = entry ?: DayEntry(day)
    return when (edit) {
        is LogEdit.SetFlow -> cur.copy(flow = edit.flow)
        is LogEdit.SetNote -> cur.copy(note = edit.note)
        is LogEdit.ToggleTag -> {
            val list = cur.tags[edit.categoryId].orEmpty()
            val next = if (edit.optionId in list) list - edit.optionId else list + edit.optionId
            cur.copy(tags = if (next.isEmpty()) cur.tags - edit.categoryId else cur.tags + (edit.categoryId to next))
        }
    }
}
