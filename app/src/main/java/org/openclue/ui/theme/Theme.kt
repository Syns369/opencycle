// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object Palette {
    val Background = Color(0xFFFBF7F3)
    val Ink = Color(0xFF231B22)
    val InkSoft = Color(0xFF4A3F47)
    val InkMuted = Color(0xFF6B5E66)
    val Accent = Color(0xFFB23A5B)
    val AccentText = Color(0xFF9E2F4F)
    val AccentDeep = Color(0xFF7A1F3B)
    val AccentTint = Color(0xFFF8E4EA)
    val Fertile = Color(0xFF6FA493)
    val FertileDark = Color(0xFF4E6B5E)
    val Card = Color.White
    val Chip = Color(0xFFF6EFEA)
    val Line = Color(0xFFEDE4DE)
    val Outline = Color(0xFFDCCFC8)
    val Error = Color(0xFF9E2F4F)
    /** Daily log: "Saved" pill, empty flow dot, text on the selected (Ink) chip. */
    val SavedBg = Color(0xFFE6F0EB)
    val SavedText = Color(0xFF4E6B5E)
    val DotEmpty = Color(0xFFB9A9A2)
    val OnInk = Color.White
    /** Calendar: estimated fertile window band behind the day cells (lighter while provisional). */
    val FertileBand = Color(0xFFDCEBE4)
    val FertileBandProvisional = Color(0xFFEBF3EF)
    /** Statistics: text of the "Regular" pill (on SavedBg). */
    val RegularText = Color(0xFF2F5E4E)
    /** Whole history: shortest–longest range bar and period-length bars (drawn at 80 %). */
    val RangeBar = Color(0xFFE7B9C7)
    val PeriodBar = Color(0xFFE0607E)
}

private val Scheme = lightColorScheme(
    primary = Palette.Accent,
    onPrimary = Color.White,
    secondary = Palette.Fertile,
    onSecondary = Palette.Ink,
    background = Palette.Background,
    onBackground = Palette.Ink,
    surface = Palette.Card,
    onSurface = Palette.Ink,
    surfaceVariant = Palette.Chip,
    onSurfaceVariant = Palette.InkMuted,
    outline = Palette.Outline,
    outlineVariant = Palette.Line,
    error = Palette.Error,
)

@Composable
fun OpenClueTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = AppTypography, content = content)
}
