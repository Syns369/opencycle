// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import androidx.compose.material3.Text
import io.github.syns369.opencycle.core.model.DayEntry
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.core.predict.Prediction
import io.github.syns369.opencycle.core.predict.cycleStarts
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette
import io.github.syns369.opencycle.ui.theme.TitleFont

/** What the ring shows, in 0-based day offsets from the start of the current cycle. */
data class RingSegments(
    val length: Int,
    val period: List<IntRange>,
    val fertile: IntRange?,
    val predicted: IntRange?,
    val cycleDay: Int,
)

/** No predicted arc while late. Drawn length is max(usedLength, cycleDay) so a late cycle fills the ring. Ranges are clipped to it. */
fun ringSegments(f: Prediction.Forecast, entries: Collection<DayEntry>): RingSegments {
    val start = cycleStarts(entries).last()
    val length = max(f.usedLength, f.cycleDay)
    fun clip(from: Long, to: Long): IntRange? {
        val a = max(0L, from).toInt()
        val b = min((length - 1).toLong(), to).toInt()
        return if (a <= b && from < length) a..b else null
    }
    val days = entries.filter { (it.flow ?: Flow.NONE) >= Flow.LIGHT }
        .map { ChronoUnit.DAYS.between(start, LocalDate.ofEpochDay(it.date)) }
        .filter { it in 0 until length }.distinct().sorted()
    val runs = mutableListOf<IntRange>()
    for (d in days.map { it.toInt() }) {
        val last = runs.lastOrNull()
        if (last != null && last.last + 1 == d) runs[runs.lastIndex] = last.first..d else runs += d..d
    }
    fun off(d: LocalDate) = ChronoUnit.DAYS.between(start, d)
    return RingSegments(
        length = length,
        period = runs,
        fertile = clip(off(f.fertile.start), off(f.fertile.end)),
        predicted = if (f.lateDays > 0) null else clip(off(f.next.start), off(f.next.end)),
        cycleDay = f.cycleDay,
    )
}

/**
 * Theme colours the ring draws with, read during composition and handed to the draw lambda.
 * Reading [Palette] from inside the draw lambda left the ring light after a switch to dark mode with the app open.
 */
private data class RingColors(
    val disc: List<Color>, val track: List<Color>, val accent: Color, val shadow: Color, val card: Color, val ink: Color,
)

@Composable
private fun ringColors() = RingColors(Palette.RingDisc, Palette.RingTrack, Palette.Accent, Palette.Shadow, Palette.Card, Palette.Ink)

private fun periodStops(accent: Color) = arrayOf(0.45f to Color(0xFFE0607E), 0.75f to accent)
private val FertileStops = arrayOf(0f to Color(0xFF9ED3BE), 0.6f to Color(0xFF5E9F8A), 1f to Color(0xFF3F7F6C))

/** 300 dp ring drawn on a 300-unit grid (stroke 22, radius 120) and scaled to the canvas. */
@Composable
fun CycleRing(
    segments: RingSegments?,
    dayLabel: String,
    status: String?,
    statusColor: Color,
    description: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier.size(300.dp).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        val colors = ringColors()
        Canvas(Modifier.size(300.dp)) { drawRing(segments, colors) }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (segments != null) {
                Text(dayLabel, color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 14.sp)
                Text(
                    segments.cycleDay.toString(),
                    color = Palette.Ink,
                    fontFamily = TitleFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 72.sp,
                    letterSpacing = (-2).sp,
                    lineHeight = 72.sp,
                )
                if (status != null) {
                    Text(status, color = statusColor, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
        }
    }
}

private fun DrawScope.drawRing(seg: RingSegments?, colors: RingColors) {
    val k = size.width / 300f
    val c = Offset(150f * k, 150f * k)
    val r = 120f * k
    val sw = 22f * k
    // Core disc: oc-core is cx 50% cy 42% r 60% of the 208-unit disc box.
    drawCircle(
        Brush.radialGradient(
            0f to colors.disc[0], 0.7f to colors.disc[1], 1f to colors.disc[2],
            center = Offset(c.x, (46f + 0.42f * 208f) * k), radius = 0.6f * 208f * k,
        ),
        radius = 104f * k, center = c,
    )
    val box = Offset(c.x - r, c.y - r)
    val boxSize = Size(2 * r, 2 * r)
    // The mockup draws the ring rotated -90 deg, so its object-box gradients turn with it:
    // (0,0)->(1,1) runs bottom-left to top-right, (0,0)->(0,1) runs left to right.
    val diagStart = Offset(30f * k, 270f * k)
    val diagEnd = Offset(270f * k, 30f * k)
    drawArc(
        Brush.linearGradient(0f to colors.track[0], 1f to colors.track[1], start = diagStart, end = diagEnd),
        0f, 360f, false, box, boxSize, style = Stroke(sw),
    )
    if (seg == null) return
    val perDay = 360f / seg.length
    // Round caps stick out by half the stroke; pull the ends in so arcs keep their day span.
    val capDeg = (sw / 2f / r) * (180f / PI.toFloat())
    fun arc(range: IntRange, brush: Brush, alpha: Float = 1f) {
        val start = -90f + range.first * perDay
        val sweep = (range.last - range.first + 1) * perDay
        val inset = min(capDeg, sweep / 2f - 0.25f).coerceAtLeast(0f)
        drawArc(
            brush, start + inset, max(0.5f, sweep - 2 * inset), false, box, boxSize,
            alpha = alpha, style = Stroke(sw, cap = StrokeCap.Round),
        )
    }
    seg.predicted?.let { arc(it, SolidColor(colors.accent), 0.3f) }
    seg.fertile?.let { arc(it, Brush.linearGradient(*FertileStops, start = diagStart, end = diagEnd)) }
    for (run in seg.period) {
        arc(run, Brush.linearGradient(*periodStops(colors.accent), start = Offset(30f * k, 0f), end = Offset(270f * k, 0f)))
    }
    // Today marker: card-coloured disc with a soft shadow and an ink dot.
    val a = ((seg.cycleDay - 0.5f) / seg.length) * 2f * PI.toFloat() - PI.toFloat() / 2f
    val m = Offset(c.x + r * cos(a), c.y + r * sin(a))
    for ((grow, alpha) in listOf(4f to 0.05f, 3f to 0.06f, 2f to 0.08f, 1f to 0.1f)) {
        drawCircle(colors.shadow.copy(alpha = alpha), (13f + grow) * k, m + Offset(0f, 2f * k))
    }
    drawCircle(colors.card, 13f * k, m)
    drawCircle(colors.ink, 7f * k, m)
}
