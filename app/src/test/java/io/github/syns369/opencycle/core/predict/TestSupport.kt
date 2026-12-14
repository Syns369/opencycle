// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.predict

import java.time.LocalDate
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow

fun d(s: String): LocalDate = LocalDate.parse(s)

fun flowOn(s: String, flow: Flow = Flow.MEDIUM) = DayEntry(d(s).toEpochDay(), flow)

/** One flow day per start date. */
fun entriesFromStarts(vararg starts: String) = starts.map { flowOn(it) }

/** Start dates from a first start and successive cycle lengths. */
fun startsFrom(first: String, vararg lengths: Int): List<LocalDate> {
    val out = mutableListOf(d(first))
    for (l in lengths) out += out.last().plusDays(l.toLong())
    return out
}

fun entriesFor(starts: List<LocalDate>) = starts.map { DayEntry(it.toEpochDay(), Flow.MEDIUM) }
