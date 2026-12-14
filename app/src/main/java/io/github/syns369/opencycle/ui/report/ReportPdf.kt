// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.report

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.core.report.FullReport
import io.github.syns369.opencycle.core.report.MedicalReport
import io.github.syns369.opencycle.core.report.PeriodBar
import io.github.syns369.opencycle.core.stats.Alert
import io.github.syns369.opencycle.core.stats.Phase
import io.github.syns369.opencycle.ui.log.categoryLabel
import io.github.syns369.opencycle.ui.log.optionLabel

enum class ReportKind { MEDICAL, FULL }

/* A4 portrait in PostScript points. */
private const val PAGE_W = 595
private const val PAGE_H = 842
private const val MARGIN = 40f
private const val CONTENT_TOP = 108f
private const val CONTENT_BOTTOM = 790f
private const val RIGHT = PAGE_W - MARGIN
private const val WIDTH = PAGE_W - 2 * MARGIN

/** Minimum days of sleep or mood logs for the full report's last page. */
internal const val SLEEP_MOOD_MIN_DAYS = 10

/** Options shown per chart on that page, within the 8 series colours (the 8th is "Other"). */
internal const val SLEEP_MOOD_OPTIONS = 7

/** Collects pages, then writes them with "page n / total" footers. */
private class Pages(private val res: Resources, val s: PdfStyle, private val period: String) {
    private val pages = mutableListOf<(Canvas) -> Unit>()

    fun page(title: String, subtitle: String, body: Canvas.() -> Unit) {
        pages += { c ->
            c.drawColor(PdfColors.BACKGROUND)
            c.drawText(title, MARGIN, 70f, s.paint(20f, face = s.title))
            c.drawText(ellipsize(subtitle, s.paint(9.5f), WIDTH), MARGIN, 88f, s.paint(9.5f, PdfColors.MUTED))
            c.body()
        }
    }

    fun write(out: OutputStream) {
        val doc = PdfDocument()
        try {
            val foot = s.paint(7.5f, PdfColors.MUTED)
            val footRight = s.paint(7.5f, PdfColors.MUTED, align = Paint.Align.RIGHT)
            pages.forEachIndexed { i, draw ->
                val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, i + 1).create())
                draw(page.canvas)
                page.canvas.drawText(res.getString(R.string.report_footer, period), MARGIN, PAGE_H - 24f, foot)
                page.canvas.drawText(res.getString(R.string.report_page, i + 1, pages.size), RIGHT, PAGE_H - 24f, footRight)
                doc.finishPage(page)
            }
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }
}

private fun locale(res: Resources): Locale = res.configuration.locales[0]
private fun longDate(res: Resources, d: LocalDate) = d.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale(res)))
private fun shortDate(res: Resources, d: LocalDate) = d.format(DateTimeFormatter.ofPattern("d/M", locale(res)))
private fun monthYear(res: Resources, d: LocalDate) = d.format(DateTimeFormatter.ofPattern("MMM yy", locale(res)))
private fun days(res: Resources, n: Int?) = n?.let { res.getString(R.string.report_days, it) } ?: "—"
private fun dayRange(res: Resources, a: Int?, b: Int?) = if (a == null || b == null) "—" else res.getString(R.string.report_days_range, a, b)

private fun Canvas.section(s: PdfStyle, text: String, y: Float): Float {
    drawText(text, MARGIN, y + 11f, s.paint(11.5f, face = s.bodyBold))
    return y + 20f
}

private fun Canvas.note(s: PdfStyle, text: String, y: Float): Float =
    paragraph(text, MARGIN, y, WIDTH, s.paint(8.5f, PdfColors.MUTED)) + 6f

private val FLOW_ORDER = listOf(Flow.LIGHT, Flow.MEDIUM, Flow.HEAVY, Flow.SPOTTING)
private fun flowLegend(res: Resources) = listOf(
    PdfColors.LIGHT to res.getString(R.string.log_flow_light),
    PdfColors.MEDIUM to res.getString(R.string.log_flow_medium),
    PdfColors.HEAVY to res.getString(R.string.log_flow_heavy),
    PdfColors.SPOTTING to res.getString(R.string.log_flow_spotting),
)
private val FLOW_COLORS = FLOW_ORDER.map { PdfColors.flow(it) }
private fun PeriodBar.stack() = intArrayOf(light, medium, heavy, spotting)

private fun alertText(a: Alert) = when (a) {
    Alert.IRREGULAR -> R.string.stats_alert_irregular
    Alert.FEW_PERIODS -> R.string.stats_alert_few_periods
    Alert.PROLONGED -> R.string.stats_alert_prolonged
    Alert.SPOTTING -> R.string.stats_alert_spotting
}

private fun phaseText(p: Phase) = when (p) {
    Phase.PERIOD -> R.string.stats_phase_period
    Phase.MID -> R.string.stats_phase_mid
    Phase.PREMENSTRUAL -> R.string.stats_phase_premenstrual
}

/** "Pain: cramps". */
private fun symptomName(res: Resources, tag: String, option: String) =
    "${categoryLabel(res, tag)} : ${optionLabel(res, tag, option)}".let { if (locale(res).language == "fr") it else it.replace(" : ", ": ") }

/** The 2-page report for a medical appointment. [alertsDisabled] says why no alert would be listed. */
fun writeMedicalPdf(out: OutputStream, r: MedicalReport, res: Resources, made: LocalDate, alertsDisabled: Boolean) {
    val s = PdfStyle(res)
    val p = Pages(res, s, res.getString(R.string.report_range, longDate(res, r.from), longDate(res, r.to)))
    val sub = "${res.getString(R.string.report_med_sub)} · ${res.getString(R.string.report_made, longDate(res, made))}"
    p.page(res.getString(R.string.report_med_title), sub) {
        val f = r.figures
        tiles(RectF(MARGIN, CONTENT_TOP, RIGHT, CONTENT_TOP + 130f), s, listOf(
            days(res, f.medianCycle) to res.getString(R.string.stats_tile_cycle),
            dayRange(res, f.shortest, f.longest) to res.getString(R.string.stats_tile_range),
            days(res, f.medianPeriod) to res.getString(R.string.stats_tile_period),
            f.cycles.toString() to res.getString(R.string.report_tile_cycles),
            days(res, f.spread) to res.getString(R.string.report_tile_spread),
            f.outside24to38.toString() to res.getString(R.string.report_tile_outside),
        ))
        var y = section(s, res.getString(R.string.report_cycle_bars), CONTENT_TOP + 150f)
        val chart = RectF(MARGIN, y, RIGHT, y + 220f)
        if (r.cycles.isEmpty()) noData(chart, s, res.getString(R.string.report_no_data))
        else bars(chart, s, r.cycles.map { monthYear(res, it.start) }, r.cycles.map { it.length }, PdfColors.ACCENT, 24..38)
        y = note(s, res.getString(R.string.report_band_note), chart.bottom + 6f)
        y = section(s, res.getString(R.string.stats_alerts), y + 10f)
        val text = s.paint(10f, PdfColors.INK_SOFT)
        when {
            alertsDisabled -> paragraph(res.getString(R.string.report_alerts_off), MARGIN, y, WIDTH, text)
            r.alerts.isEmpty() -> paragraph(res.getString(R.string.stats_no_alert_body), MARGIN, y, WIDTH, text)
            else -> {
                for (a in Alert.entries.filter { it in r.alerts }) y = paragraph("•  " + res.getString(alertText(a)), MARGIN, y, WIDTH, text) + 4f
                note(s, res.getString(R.string.stats_alert_hint), y + 2f)
            }
        }
    }
    p.page(res.getString(R.string.report_med_title2), res.getString(R.string.report_med_sub2)) {
        var y = section(s, res.getString(R.string.report_period_bars), CONTENT_TOP)
        y = legend(MARGIN, y + 6f, s, flowLegend(res)) + 4f
        val chart = RectF(MARGIN, y, RIGHT, y + 230f)
        if (r.periods.isEmpty()) noData(chart, s, res.getString(R.string.report_no_data))
        else stacked(chart, s, r.periods.map { shortDate(res, it.start) }, r.periods.map { it.stack() }, FLOW_COLORS)
        y = section(s, res.getString(R.string.report_symptoms), chart.bottom + 22f)
        if (r.symptoms.isEmpty()) {
            noData(RectF(MARGIN, y, RIGHT, y + 60f), s, res.getString(R.string.report_no_data))
        } else {
            val head = s.paint(8.5f, PdfColors.MUTED)
            val cell = s.paint(10f)
            val c2 = MARGIN + WIDTH * 0.48f
            val c3 = MARGIN + WIDTH * 0.78f
            drawText(res.getString(R.string.stats_col_symptom), MARGIN, y + 8f, head)
            drawText(res.getString(R.string.stats_col_when), c2, y + 8f, head)
            drawText(res.getString(R.string.stats_col_frequency), c3, y + 8f, head)
            y += 14f
            for (sy in r.symptoms) {
                drawLine(MARGIN, y, RIGHT, y, stroke(PdfColors.LINE, 0.6f))
                val (n, m) = sy.display()
                drawText(ellipsize(symptomName(res, sy.tag, sy.value), cell, c2 - MARGIN - 8f), MARGIN, y + 16f, cell)
                drawText(ellipsize(res.getString(phaseText(sy.phase)), cell, c3 - c2 - 8f), c2, y + 16f, cell)
                drawText(res.getString(R.string.report_cycles_out_of, n, m), c3, y + 16f, cell)
                y += 24f
            }
            note(s, res.getString(R.string.report_symptoms_note), y + 4f)
        }
    }
    p.write(out)
}

/** The full report, whole history: 6 pages, 7 with sleep and mood, more when categories overflow. */
fun writeFullPdf(out: OutputStream, r: FullReport, res: Resources, made: LocalDate) {
    val s = PdfStyle(res)
    val range = res.getString(R.string.report_range, longDate(res, r.from), longDate(res, r.to))
    val p = Pages(res, s, range)
    val noData = res.getString(R.string.report_no_data)
    val f = r.figures

    p.page(res.getString(R.string.report_full_title), res.getString(R.string.report_full_sub, range) + " · " +
        res.getString(R.string.report_made, longDate(res, made))) {
        tiles(RectF(MARGIN, CONTENT_TOP, RIGHT, CONTENT_TOP + 130f), s, listOf(
            r.daysLogged.toString() to res.getString(R.string.report_tile_days),
            f.cycles.toString() to res.getString(R.string.report_tile_cycles),
            days(res, f.medianCycle) to res.getString(R.string.stats_tile_cycle),
            days(res, f.medianPeriod) to res.getString(R.string.stats_tile_period),
            dayRange(res, f.shortest, f.longest) to res.getString(R.string.stats_tile_range),
            r.periodDays.toString() to res.getString(R.string.report_tile_period_days),
        ))
        var y = section(s, res.getString(R.string.report_days_per_year), CONTENT_TOP + 150f)
        val chart = RectF(MARGIN, y, RIGHT, y + 230f)
        if (r.daysPerYear.isEmpty()) noData(chart, s, noData)
        else bars(chart, s, r.daysPerYear.map { it.first.toString() }, r.daysPerYear.map { it.second }, PdfColors.ACCENT)
        y = section(s, res.getString(R.string.report_method_title), chart.bottom + 30f)
        paragraph(res.getString(R.string.report_method), MARGIN, y, WIDTH, s.paint(9.5f, PdfColors.INK_SOFT))
    }

    p.page(res.getString(R.string.report_lengths_title), res.getString(R.string.report_lengths_sub)) {
        val top = RectF(MARGIN, CONTENT_TOP, RIGHT, CONTENT_TOP + 280f)
        if (r.cycles.size < 2) noData(top, s, noData)
        else timeline(top, s, r.cycles.map { it.start }, r.cycles.map { it.length }, r.cycles.map { it.rollingMedian }, 24..38, PdfColors.ACCENT)
        note(s, res.getString(R.string.report_band_note), top.bottom + 6f)
        val half = (WIDTH - 20f) / 2
        var y = section(s, res.getString(R.string.report_lengths_dist), top.bottom + 40f)
        val left = RectF(MARGIN, y, MARGIN + half, y + 240f)
        if (r.cycles.isEmpty()) noData(left, s, noData)
        else histogram(left, s, r.cycles.map { it.length }, f.medianCycle, f.medianCycle?.let { res.getString(R.string.report_median, it) })
        drawText(res.getString(R.string.report_lengths_year), MARGIN + half + 20f, y - 9f, s.paint(11.5f, face = s.bodyBold))
        val right = RectF(MARGIN + half + 20f, y, RIGHT, y + 240f)
        if (r.yearBoxes.isEmpty()) noData(right, s, noData) else boxPlots(right, s, r.yearBoxes)
    }

    p.page(res.getString(R.string.report_periods_title), res.getString(R.string.report_periods_sub)) {
        var y = section(s, res.getString(R.string.report_periods_year), CONTENT_TOP)
        y = legend(MARGIN, y + 6f, s, flowLegend(res)) + 4f
        val top = RectF(MARGIN, y, RIGHT, y + 260f)
        if (r.intensity.isEmpty()) noData(top, s, noData)
        else stacked(top, s, r.intensity.map { it.year.toString() }, r.intensity.map { intArrayOf(it.light, it.medium, it.heavy, it.spotting) }, FLOW_COLORS)
        y = section(s, res.getString(R.string.report_periods_length), top.bottom + 24f)
        val bottom = RectF(MARGIN, y, RIGHT, y + 220f)
        if (r.periods.size < 2) noData(bottom, s, noData)
        else timeline(bottom, s, r.periods.map { it.start }, r.periods.map { it.length }, null, null, PdfColors.MEDIUM, connect = true)
    }

    // Most logged symptoms: two columns of small bar charts, continued on new pages when needed.
    val title = res.getString(R.string.report_symptoms_title)
    val boxes = r.categories.map { c -> c to (22f + 13f * c.top.size) }
    val shared = r.categories.maxOfOrNull { c -> c.top.maxOfOrNull { it.days } ?: 0 } ?: 0
    var start = 0
    var first = true
    do {
        val colW = (WIDTH - 24f) / 2
        val placed = mutableListOf<Triple<Int, RectF, Int>>() // category index, box, column
        val colY = floatArrayOf(CONTENT_TOP, CONTENT_TOP)
        var i = start
        while (i < boxes.size) {
            val h = boxes[i].second
            val col = if (colY[0] <= colY[1]) 0 else 1
            if (colY[col] + h > CONTENT_BOTTOM) break
            val x = MARGIN + col * (colW + 24f)
            placed += Triple(i, RectF(x, colY[col], x + colW, colY[col] + h), col)
            colY[col] += h + 10f
            i++
        }
        if (placed.isEmpty() && i < boxes.size) i++ // a single box taller than a page: skip it rather than loop
        val pageTitle = if (first) title else res.getString(R.string.report_continued, title)
        val slice = placed.toList()
        p.page(pageTitle, res.getString(R.string.report_symptoms_sub)) {
            if (r.categories.isEmpty()) noData(RectF(MARGIN, CONTENT_TOP, RIGHT, CONTENT_TOP + 80f), s, noData)
            for ((idx, box, _) in slice) {
                val c = boxes[idx].first
                val head = s.paint(10.5f, face = s.bodyBold)
                drawText(ellipsize(categoryLabel(res, c.tag), head, box.width()), box.left, box.top + 9f, head)
                hbars(RectF(box.left, box.top + 14f, box.right, box.bottom), s,
                    c.top.map { optionLabel(res, c.tag, it.option) }, c.top.map { it.days }, PdfColors.SERIES[idx % PdfColors.SERIES.size],
                    scaleMax = shared, labelWidth = box.width() * 0.36f)
            }
        }
        first = false
        start = i
    } while (start < boxes.size)

    p.page(res.getString(R.string.report_heatmap_title), res.getString(R.string.report_heatmap_sub)) {
        val h = r.heatmap
        val box = RectF(MARGIN, CONTENT_TOP + 10f, RIGHT, CONTENT_TOP + 10f + 26f * maxOf(1, h.rows.size) + 14f)
        if (h.rows.isEmpty()) noData(RectF(MARGIN, CONTENT_TOP, RIGHT, CONTENT_TOP + 80f), s, noData) else {
            val cols = (0 until 10).map { "${it * 3 + 1}–${it * 3 + 3}" } + "31+"
            val maxShare = h.shares.flatten().filterNotNull().maxOrNull() ?: 0.0
            heatmap(box, s, h.rows.mapIndexed { i, (t, o) -> "${symptomName(res, t, o)} (${h.rowTotals[i]})" }, cols, h.shares, maxShare)
            val y = box.bottom + 8f
            drawText(res.getString(R.string.report_heatmap_axis), MARGIN + WIDTH / 2, y + 6f, s.paint(8.5f, PdfColors.MUTED, align = Paint.Align.CENTER))
            heatLegend(MARGIN + WIDTH / 2 - 90f, y + 18f, 180f, s, maxShare)
            note(s, res.getString(R.string.report_heatmap_note), y + 48f)
        }
    }

    p.page(res.getString(R.string.report_calendar_title), res.getString(R.string.report_calendar_sub)) {
        val y = legend(MARGIN, CONTENT_TOP + 4f, s, flowLegend(res)) + 10f
        if (r.calendar.isEmpty()) noData(RectF(MARGIN, y, RIGHT, y + 80f), s, noData)
        else yearStrips(RectF(MARGIN, y, RIGHT, CONTENT_BOTTOM - 20f), s, r.calendar,
            (1..12).map { java.time.Month.of(it).getDisplayName(TextStyle.SHORT, locale(res)) })
    }

    val sleepDays = r.sleep.sumOf { it.second.values.sum() }
    val moodDays = r.mood.sumOf { it.second.values.sum() }
    if (sleepDays + moodDays >= SLEEP_MOOD_MIN_DAYS) {
        p.page(res.getString(R.string.report_sleep_title), res.getString(R.string.report_sleep_sub)) {
            var y = section(s, res.getString(R.string.report_sleep), CONTENT_TOP)
            val sleepOptions = r.sleep.flatMap { it.second.keys }.distinct()
            val sleepColor = { o: String -> when (o) { "bad" -> PdfColors.MEDIUM; "ok" -> PdfColors.OUTLINE; "good" -> PdfColors.FERTILE; else -> PdfColors.SERIES[3] } }
            y = legend(MARGIN, y + 6f, s, sleepOptions.map { sleepColor(it) to optionLabel(res, "sleep", it) }) + 4f
            val sleepBox = RectF(MARGIN, y, RIGHT, y + 190f)
            if (r.sleep.isEmpty()) noData(sleepBox, s, noData)
            else stacked(sleepBox, s, r.sleep.map { it.first.toString() }, r.sleep.map { (_, m) -> sleepOptions.map { m[it] ?: 0 }.toIntArray() }, sleepOptions.map(sleepColor))
            y = section(s, res.getString(R.string.report_mood_valence), sleepBox.bottom + 24f)
            y = legend(MARGIN, y + 6f, s, listOf(
                PdfColors.FERTILE to res.getString(R.string.report_positive),
                PdfColors.OUTLINE to res.getString(R.string.report_neutral),
                PdfColors.LIGHT to res.getString(R.string.report_negative),
            )) + 4f
            val valBox = RectF(MARGIN, y, RIGHT, y + 170f)
            if (r.moodValence.all { it.positive + it.neutral + it.negative == 0 }) noData(valBox, s, noData) else valenceBars(valBox, s, r.moodValence)
        }
    }
    p.write(out)
}
