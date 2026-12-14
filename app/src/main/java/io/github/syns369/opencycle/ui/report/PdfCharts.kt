// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.report

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.core.report.Valence
import io.github.syns369.opencycle.core.report.YearBox
import io.github.syns369.opencycle.core.report.YearDays

/*
 * Chart primitives for the PDF report. Always the light theme: colours are constants here, never Palette getters
 * (they follow the app theme). Every chart draws inside the box it is given.
 */

internal object PdfColors {
    const val BACKGROUND = 0xFFFBF7F3.toInt()
    const val CARD = 0xFFFFFFFF.toInt()
    const val INK = 0xFF231B22.toInt()
    const val INK_SOFT = 0xFF4A3F47.toInt()
    const val MUTED = 0xFF6B5E66.toInt()
    const val LINE = 0xFFEDE4DE.toInt()
    const val OUTLINE = 0xFFDCCFC8.toInt()
    const val ACCENT = 0xFFB23A5B.toInt()
    const val FERTILE = 0xFF6FA493.toInt()
    const val BAND = 0xFFE6EFEA.toInt()
    const val EMPTY = 0xFFF1ECE8.toInt()
    const val LIGHT = 0xFFF2C4CF.toInt()
    const val MEDIUM = 0xFFE0607E.toInt()
    const val HEAVY = 0xFFB23A5B.toInt()
    const val SPOTTING = 0xFF7A1F3B.toInt()

    /** For categories and options without a colour of their own. */
    val SERIES = intArrayOf(
        0xFFB23A5B.toInt(), 0xFF6FA493.toInt(), 0xFFE0A458.toInt(), 0xFF6C63B5.toInt(),
        0xFF4E8FB8.toInt(), 0xFFD9779A.toInt(), 0xFF8C6E5A.toInt(), 0xFF9CB85A.toInt(),
    )

    fun flow(f: Flow): Int = when (f) {
        Flow.LIGHT -> LIGHT
        Flow.MEDIUM -> MEDIUM
        Flow.HEAVY -> HEAVY
        Flow.SPOTTING -> SPOTTING
        Flow.NONE -> EMPTY
    }

    /** White to accent for a share in 0..1. */
    fun heat(share: Double): Int {
        val t = share.coerceIn(0.0, 1.0)
        fun ch(shift: Int): Int {
            val a = (0xFF shr 0)
            val b = (ACCENT shr shift) and 0xFF
            return (a + (b - a) * t).toInt()
        }
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
}

/** Fonts and text sizes, in PostScript points. */
internal class PdfStyle(res: Resources) {
    val body: Typeface = res.getFont(R.font.dm_sans)
    val title: Typeface = Typeface.create(res.getFont(R.font.bricolage_grotesque), Typeface.BOLD)
    val bodyBold: Typeface = Typeface.create(body, Typeface.BOLD)

    fun paint(size: Float, color: Int = PdfColors.INK, face: Typeface = body, align: Paint.Align = Paint.Align.LEFT) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = face
            textSize = size
            this.color = color
            textAlign = align
        }
}

internal fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }
internal fun stroke(color: Int, width: Float) =
    Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.STROKE; strokeWidth = width }

/** Splits [text] into lines no wider than [width]. */
internal fun wrap(text: String, paint: Paint, width: Float): List<String> {
    val out = mutableListOf<String>()
    for (para in text.split('\n')) {
        var line = ""
        for (word in para.split(' ')) {
            val next = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(next) <= width || line.isEmpty()) line = next else { out += line; line = word }
        }
        out += line
    }
    return out
}

/** Draws wrapped text from [top]; returns the y below the last line. */
internal fun Canvas.paragraph(text: String, x: Float, top: Float, width: Float, paint: Paint): Float {
    var y = top + paint.textSize
    for (l in wrap(text, paint, width)) { drawText(l, x, y, paint); y += paint.textSize * 1.35f }
    return y - paint.textSize * 0.35f
}

/** Cuts [text] with an ellipsis to fit [width]. */
internal fun ellipsize(text: String, paint: Paint, width: Float): String {
    if (paint.measureText(text) <= width) return text
    var t = text
    while (t.length > 1 && paint.measureText("$t…") > width) t = t.dropLast(1)
    return "$t…"
}

internal fun Canvas.noData(box: RectF, s: PdfStyle, text: String) {
    drawRoundRect(box, 8f, 8f, fill(PdfColors.EMPTY))
    drawText(text, box.centerX(), box.centerY() + 4f, s.paint(10f, PdfColors.MUTED, align = Paint.Align.CENTER))
}

/** Key figures in a grid of white cards: value on top, label below. */
internal fun Canvas.tiles(box: RectF, s: PdfStyle, items: List<Pair<String, String>>, cols: Int = 3) {
    val gap = 10f
    val rows = (items.size + cols - 1) / cols
    val w = (box.width() - gap * (cols - 1)) / cols
    val h = (box.height() - gap * (rows - 1)) / rows
    val value = s.paint(20f, face = s.title)
    val label = s.paint(8.5f, PdfColors.MUTED)
    items.forEachIndexed { i, (v, l) ->
        val x = box.left + (i % cols) * (w + gap)
        val y = box.top + (i / cols) * (h + gap)
        drawRoundRect(RectF(x, y, x + w, y + h), 10f, 10f, fill(PdfColors.CARD))
        drawText(v, x + 12f, y + h / 2f + 2f, value)
        drawText(ellipsize(l, label, w - 24f), x + 12f, y + h / 2f + 18f, label)
    }
}

/** A small coloured square and its label per item, wrapped onto new rows before [maxWidth]; returns the bottom. */
internal fun Canvas.legend(x: Float, y: Float, s: PdfStyle, items: List<Pair<Int, String>>, maxWidth: Float = 515f): Float {
    val p = s.paint(8.5f, PdfColors.INK_SOFT)
    val labels = items.map { ellipsize(it.second, p, maxWidth - 13f) }
    var rowY = y
    for (row in legendRows(labels.map { 13f + p.measureText(it) }, maxWidth, 14f)) {
        var cx = x
        for (i in row) {
            drawRoundRect(RectF(cx, rowY - 7f, cx + 9f, rowY + 2f), 2f, 2f, fill(items[i].first))
            drawText(labels[i], cx + 13f, rowY + 1f, p)
            cx += 13f + p.measureText(labels[i]) + 14f
        }
        rowY += 13f
    }
    return rowY - 7f
}

private fun Canvas.yAxis(plot: RectF, s: PdfStyle, ticks: List<Int>, from: Int = ticks.first()) {
    val p = s.paint(7.5f, PdfColors.MUTED, align = Paint.Align.RIGHT)
    val span = (ticks.last() - from).toFloat()
    for (t in ticks) {
        val y = plot.bottom - (t - from) / span * plot.height()
        drawLine(plot.left, y, plot.right, y, stroke(PdfColors.LINE, 0.6f))
        drawText(t.toString(), plot.left - 4f, y + 2.5f, p)
    }
}

/** X labels under [plot], one per slot, thinned so they never overlap. */
private fun Canvas.xLabels(plot: RectF, s: PdfStyle, labels: List<String>) {
    if (labels.isEmpty()) return
    val p = s.paint(7.5f, PdfColors.MUTED, align = Paint.Align.CENTER)
    val slot = plot.width() / labels.size
    val widest = labels.maxOf { p.measureText(it) } + 4f
    val every = max(1, kotlin.math.ceil(widest / slot).toInt())
    labels.forEachIndexed { i, l ->
        if (i % every == 0) drawText(l, plot.left + slot * (i + 0.5f), plot.bottom + 11f, p)
    }
}

/** Vertical bars from 0, optional shaded [band] (in value units) and value labels when there is room. */
internal fun Canvas.bars(
    box: RectF, s: PdfStyle, labels: List<String>, values: List<Int>, color: Int, band: IntRange? = null,
) {
    val ticks = axisTicks(max(values.maxOrNull() ?: 0, band?.last ?: 0))
    val plot = RectF(box.left + 24f, box.top + 10f, box.right, box.bottom - 16f)
    val top = ticks.last().toFloat()
    if (band != null) {
        val y1 = plot.bottom - min(band.last.toFloat(), top) / top * plot.height()
        val y0 = plot.bottom - band.first / top * plot.height()
        drawRect(plot.left, y1, plot.right, y0, fill(PdfColors.BAND))
    }
    yAxis(plot, s, ticks)
    val slot = plot.width() / max(1, values.size)
    val bw = min(28f, slot * 0.7f)
    val vp = s.paint(7f, PdfColors.INK_SOFT, align = Paint.Align.CENTER)
    values.forEachIndexed { i, v ->
        val cx = plot.left + slot * (i + 0.5f)
        val y = plot.bottom - v / top * plot.height()
        drawRect(cx - bw / 2, y, cx + bw / 2, plot.bottom, fill(color))
        if (slot >= 14f) drawText(v.toString(), cx, y - 3f, vp)
    }
    xLabels(plot, s, labels)
}

/** Stacked vertical bars; [stacks][i][k] is the size of series k in bar i, drawn bottom-up in [colors] order. */
internal fun Canvas.stacked(box: RectF, s: PdfStyle, labels: List<String>, stacks: List<IntArray>, colors: List<Int>) {
    val totals = stacks.map { it.sum() }
    val ticks = axisTicks(totals.maxOrNull() ?: 0)
    val plot = RectF(box.left + 24f, box.top + 10f, box.right, box.bottom - 16f)
    val top = ticks.last().toFloat()
    yAxis(plot, s, ticks)
    val slot = plot.width() / max(1, stacks.size)
    val bw = min(28f, slot * 0.7f)
    val vp = s.paint(7f, PdfColors.INK_SOFT, align = Paint.Align.CENTER)
    stacks.forEachIndexed { i, st ->
        val cx = plot.left + slot * (i + 0.5f)
        var base = plot.bottom
        st.forEachIndexed { k, v ->
            if (v == 0) return@forEachIndexed
            val h = v / top * plot.height()
            drawRect(cx - bw / 2, base - h, cx + bw / 2, base, fill(colors[k]))
            base -= h
        }
        if (slot >= 14f && totals[i] > 0) drawText(totals[i].toString(), cx, base - 3f, vp)
    }
    xLabels(plot, s, labels)
}

/**
 * Points over time ([days] as dates, [values]), an optional [line] (same length) and shaded [band].
 * X axis: one tick per year.
 */
internal fun Canvas.timeline(
    box: RectF, s: PdfStyle, days: List<LocalDate>, values: List<Int>, line: List<Double>?, band: IntRange?, color: Int,
    connect: Boolean = false,
) {
    val lo = min(values.min(), band?.first ?: Int.MAX_VALUE)
    val hi = max(values.max(), band?.last ?: Int.MIN_VALUE)
    val ticks = rangeTicks(lo, hi)
    val plot = RectF(box.left + 24f, box.top + 10f, box.right - 6f, box.bottom - 16f)
    val y0 = ticks.first().toFloat()
    val ySpan = (ticks.last() - ticks.first()).toFloat()
    fun y(v: Double) = plot.bottom - ((v - y0) / ySpan).toFloat() * plot.height()
    val first = days.first().withDayOfYear(1)
    val last = days.last().plusYears(1).withDayOfYear(1)
    val xSpan = (last.toEpochDay() - first.toEpochDay()).toFloat()
    fun x(d: LocalDate) = plot.left + (d.toEpochDay() - first.toEpochDay()) / xSpan * plot.width()
    if (band != null) drawRect(plot.left, y(band.last.toDouble()), plot.right, y(band.first.toDouble()), fill(PdfColors.BAND))
    yAxis(plot, s, ticks)
    val yp = s.paint(7.5f, PdfColors.MUTED, align = Paint.Align.CENTER)
    val years = first.year until last.year
    val every = max(1, kotlin.math.ceil(years.count() * 26f / plot.width()).toInt())
    for (yr in years) {
        val xs = x(LocalDate.of(yr, 1, 1))
        drawLine(xs, plot.bottom, xs, plot.bottom + 3f, stroke(PdfColors.OUTLINE, 0.6f))
        if ((yr - first.year) % every == 0) drawText(yr.toString(), x(LocalDate.of(yr, 7, 1)), plot.bottom + 11f, yp)
    }
    val dot = fill(color)
    if (connect) {
        val p = stroke(color, 0.7f)
        for (i in 1 until days.size) drawLine(x(days[i - 1]), y(values[i - 1].toDouble()), x(days[i]), y(values[i].toDouble()), p)
    }
    days.forEachIndexed { i, d -> drawCircle(x(d), y(values[i].toDouble()), if (connect) 1.6f else 2.2f, dot) }
    if (line != null && line.size > 1) {
        val p = stroke(PdfColors.INK, 1.2f)
        for (i in 1 until line.size) drawLine(x(days[i - 1]), y(line[i - 1]), x(days[i]), y(line[i]), p)
    }
}

/** Horizontal bars with labels on the left and values on the right. */
internal fun Canvas.hbars(box: RectF, s: PdfStyle, labels: List<String>, values: List<Int>, color: Int, scaleMax: Int? = null, labelWidth: Float? = null) {
    if (values.isEmpty()) return
    val lp = s.paint(8f, PdfColors.INK_SOFT, align = Paint.Align.RIGHT)
    val vp = s.paint(7.5f, PdfColors.MUTED)
    val labelW = labelWidth ?: min(box.width() * 0.42f, labels.maxOf { lp.measureText(it) } + 6f)
    val barL = box.left + labelW
    val barR = box.right - 22f
    val row = box.height() / values.size
    val top = (scaleMax ?: values.max()).toFloat()
    values.forEachIndexed { i, v ->
        val cy = box.top + row * (i + 0.5f)
        drawText(ellipsize(labels[i], lp, labelW - 6f), barL - 6f, cy + 3f, lp)
        val w = if (top == 0f) 0f else v / top * (barR - barL)
        drawRect(barL, cy - min(5f, row * 0.35f), barL + w, cy + min(5f, row * 0.35f), fill(color))
        drawText(v.toString(), barL + w + 4f, cy + 3f, vp)
    }
}

/** Rows × columns of shares (0..1, null = nothing logged), darker = more often. */
internal fun Canvas.heatmap(box: RectF, s: PdfStyle, rows: List<String>, cols: List<String>, shares: List<List<Double?>>, scaleMax: Double) {
    val lp = s.paint(8f, PdfColors.INK_SOFT, align = Paint.Align.RIGHT)
    val cp = s.paint(7f, PdfColors.MUTED, align = Paint.Align.CENTER)
    val labelW = min(box.width() * 0.32f, rows.maxOf { lp.measureText(it) } + 8f)
    val gridL = box.left + labelW
    val cellW = (box.right - gridL) / cols.size
    val cellH = min(26f, (box.height() - 14f) / rows.size)
    rows.forEachIndexed { r, label ->
        val top = box.top + r * cellH
        drawText(ellipsize(label, lp, labelW - 8f), gridL - 6f, top + cellH / 2 + 3f, lp)
        shares[r].forEachIndexed { c, v ->
            val color = if (v == null) PdfColors.EMPTY else PdfColors.heat(if (scaleMax <= 0.0) 0.0 else v / scaleMax)
            drawRect(gridL + c * cellW + 1f, top + 1f, gridL + (c + 1) * cellW - 1f, top + cellH - 1f, fill(color))
        }
    }
    val bottom = box.top + rows.size * cellH
    cols.forEachIndexed { c, l -> drawText(l, gridL + cellW * (c + 0.5f), bottom + 10f, cp) }
}

/** One strip per year, one thin mark per day of period coloured by flow. */
internal fun Canvas.yearStrips(box: RectF, s: PdfStyle, years: List<YearDays>, months: List<String>) {
    val lp = s.paint(8f, PdfColors.INK_SOFT, align = Paint.Align.RIGHT)
    val labelW = 30f
    val stripL = box.left + labelW
    val stripW = box.right - stripL
    val row = min(30f, (box.height() - 14f) / years.size)
    val h = row * 0.7f
    years.forEachIndexed { i, yd ->
        val top = box.top + i * row
        drawText(yd.year.toString(), stripL - 6f, top + h / 2 + 3f, lp)
        drawRect(stripL, top, stripL + stripW, top + h, fill(PdfColors.EMPTY))
        val dayW = stripW / 366f
        for ((doy, f) in yd.flow) {
            val x = stripL + (doy - 1) * dayW
            drawRect(x, top, x + max(dayW, 0.8f), top + h, fill(PdfColors.flow(f)))
        }
    }
    val mp = s.paint(7f, PdfColors.MUTED, align = Paint.Align.CENTER)
    val bottom = box.top + years.size * row
    months.forEachIndexed { m, l -> drawText(l, stripL + stripW * (m + 0.5f) / 12f, bottom + 8f, mp) }
}

/** Colour scale of the heatmap: white to accent, 0 % to [maxShare]. */
internal fun Canvas.heatLegend(x: Float, y: Float, width: Float, s: PdfStyle, maxShare: Double) {
    val steps = 40
    val w = width / steps
    for (i in 0 until steps) drawRect(x + i * w, y, x + (i + 1) * w + 0.5f, y + 8f, fill(PdfColors.heat(i / (steps - 1.0))))
    drawRect(x, y, x + width, y + 8f, stroke(PdfColors.OUTLINE, 0.5f))
    val p = s.paint(7.5f, PdfColors.MUTED)
    drawText("0 %", x, y + 18f, p)
    drawText("${(maxShare * 100).toInt()} %", x + width, y + 18f, s.paint(7.5f, PdfColors.MUTED, align = Paint.Align.RIGHT))
}

/** Bars per cycle length (one slot per day from the shortest to the longest), labels every 5 days, median dashed. */
internal fun Canvas.histogram(box: RectF, s: PdfStyle, lengths: List<Int>, median: Int?, medianLabel: String?) {
    val lo = lengths.min()
    val hi = lengths.max()
    val counts = (lo..hi).map { l -> lengths.count { it == l } }
    val ticks = axisTicks(counts.max())
    val plot = RectF(box.left + 24f, box.top + 14f, box.right, box.bottom - 16f)
    val top = ticks.last().toFloat()
    yAxis(plot, s, ticks)
    val slot = plot.width() / counts.size
    counts.forEachIndexed { i, c ->
        val x0 = plot.left + slot * i
        drawRect(x0 + slot * 0.12f, plot.bottom - c / top * plot.height(), x0 + slot * 0.88f, plot.bottom, fill(PdfColors.FERTILE))
    }
    val lp = s.paint(7.5f, PdfColors.MUTED, align = Paint.Align.CENTER)
    for (l in lo..hi) if (l % 5 == 0) drawText(l.toString(), plot.left + slot * (l - lo + 0.5f), plot.bottom + 11f, lp)
    if (median != null && medianLabel != null) {
        val mx = plot.left + slot * (median - lo + 0.5f)
        val dash = stroke(PdfColors.INK, 0.9f).apply { pathEffect = android.graphics.DashPathEffect(floatArrayOf(3f, 2f), 0f) }
        drawLine(mx, plot.top - 6f, mx, plot.bottom, dash)
        drawText(medianLabel, mx + 4f, plot.top - 2f, s.paint(7.5f, PdfColors.INK))
    }
}

/** One box per year: whiskers shortest–longest, box between the quartiles, a line at the median. */
internal fun Canvas.boxPlots(box: RectF, s: PdfStyle, boxes: List<YearBox>) {
    val ticks = rangeTicks(boxes.minOf { it.min }, boxes.maxOf { it.max })
    val plot = RectF(box.left + 24f, box.top + 10f, box.right, box.bottom - 16f)
    val y0 = ticks.first().toFloat()
    val span = (ticks.last() - ticks.first()).toFloat()
    fun y(v: Double) = plot.bottom - ((v - y0) / span).toFloat() * plot.height()
    yAxis(plot, s, ticks)
    val slot = plot.width() / boxes.size
    val bw = min(16f, slot * 0.6f)
    val whisker = stroke(PdfColors.MUTED, 0.7f)
    for ((i, b) in boxes.withIndex()) {
        val cx = plot.left + slot * (i + 0.5f)
        drawLine(cx, y(b.min.toDouble()), cx, y(b.q1), whisker)
        drawLine(cx, y(b.q3), cx, y(b.max.toDouble()), whisker)
        drawLine(cx - bw / 4, y(b.min.toDouble()), cx + bw / 4, y(b.min.toDouble()), whisker)
        drawLine(cx - bw / 4, y(b.max.toDouble()), cx + bw / 4, y(b.max.toDouble()), whisker)
        val r = RectF(cx - bw / 2, y(b.q3), cx + bw / 2, y(b.q1))
        drawRect(r, fill(PdfColors.LIGHT))
        drawRect(r, stroke(PdfColors.ACCENT, 0.7f))
        drawLine(r.left, y(b.median), r.right, y(b.median), stroke(PdfColors.ACCENT, 1.6f))
    }
    xLabels(plot, s, boxes.map { it.year.toString().takeLast(2).let { y -> "’$y" } })
}

/** 100 % bars per year: positive (green, bottom), neutral, negative; the positive share written above. */
internal fun Canvas.valenceBars(box: RectF, s: PdfStyle, years: List<Valence>) {
    val plot = RectF(box.left + 24f, box.top + 14f, box.right, box.bottom - 16f)
    yAxis(plot, s, listOf(0, 25, 50, 75, 100))
    val slot = plot.width() / years.size
    val bw = min(28f, slot * 0.7f)
    val vp = s.paint(7.5f, PdfColors.INK_SOFT, align = Paint.Align.CENTER)
    for ((i, v) in years.withIndex()) {
        val total = (v.positive + v.neutral + v.negative).toFloat()
        if (total == 0f) continue
        val cx = plot.left + slot * (i + 0.5f)
        var base = plot.bottom
        for ((n, c) in listOf(v.positive to PdfColors.FERTILE, v.neutral to PdfColors.OUTLINE, v.negative to PdfColors.LIGHT)) {
            val h = n / total * plot.height()
            drawRect(cx - bw / 2, base - h, cx + bw / 2, base, fill(c))
            base -= h
        }
        drawText("${(v.positive * 100 / total).toInt()} %", cx, plot.top - 3f, vp)
    }
    xLabels(plot, s, years.map { it.year.toString() })
}
