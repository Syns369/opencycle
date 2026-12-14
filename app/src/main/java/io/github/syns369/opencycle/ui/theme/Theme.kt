// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import io.github.syns369.opencycle.data.ThemeMode
import io.github.syns369.opencycle.data.isDark

/**
 * App colours, light or dark following the phone's setting (mockups: light screens, and *Sombre.dc.html for dark).
 * [dark] is snapshot state set by [OpenCycleTheme], so every reader, draw lambdas included, follows a switch.
 */
object Palette {
    var dark by mutableStateOf(false)

    val Background get() = if (dark) Color(0xFF121212) else Color(0xFFFBF7F3)
    val Ink get() = if (dark) Color(0xFFF2F2F2) else Color(0xFF231B22)
    val InkSoft get() = if (dark) Color(0xFFCACACA) else Color(0xFF4A3F47)
    val InkMuted get() = if (dark) Color(0xFFA3A3A3) else Color(0xFF6B5E66)
    val Accent get() = if (dark) Color(0xFFB23A5B) else Color(0xFFB23A5B)
    val AccentText get() = if (dark) Color(0xFFF08FAA) else Color(0xFF9E2F4F)
    val AccentDeep get() = if (dark) Color(0xFFF6B3C6) else Color(0xFF7A1F3B)
    val AccentTint get() = if (dark) Color(0xFF3A1F28) else Color(0xFFF8E4EA)
    val Fertile get() = if (dark) Color(0xFF6FA493) else Color(0xFF6FA493)
    val FertileDark get() = if (dark) Color(0xFF9CCBB8) else Color(0xFF4E6B5E)
    val Card get() = if (dark) Color(0xFF1E1E1E) else Color.White
    val Chip get() = if (dark) Color(0xFF2A2A2A) else Color(0xFFF6EFEA)
    val Line get() = if (dark) Color(0xFF2C2C2C) else Color(0xFFEDE4DE)
    val Outline get() = if (dark) Color(0xFF3D3D3D) else Color(0xFFDCCFC8)
    val Error get() = if (dark) Color(0xFFF08FAA) else Color(0xFF9E2F4F)
    /** Daily log: "Saved" pill, empty flow dot, text on the selected (Ink) chip. */
    val SavedBg get() = if (dark) Color(0xFF1C2F28) else Color(0xFFE6F0EB)
    val SavedText get() = if (dark) Color(0xFF9CCBB8) else Color(0xFF4E6B5E)
    val DotEmpty get() = if (dark) Color(0xFF6A6A6A) else Color(0xFFB9A9A2)
    val OnInk get() = if (dark) Color(0xFF121212) else Color.White
    /** Calendar: estimated fertile window band behind the day cells (lighter while provisional). */
    val FertileBand get() = if (dark) Color(0xFF1F3A31) else Color(0xFFDCEBE4)
    val FertileBandProvisional get() = if (dark) Color(0xFF1A2C26) else Color(0xFFEBF3EF)
    /** Statistics: text of the "Regular" pill (on SavedBg). */
    val RegularText get() = if (dark) Color(0xFFB5DDCC) else Color(0xFF2F5E4E)
    /** Whole history: shortest–longest range bar and period-length bars (drawn at 80 %). */
    val RangeBar get() = if (dark) Color(0xFF6B3446) else Color(0xFFE7B9C7)
    val PeriodBar get() = if (dark) Color(0xFFE0607E) else Color(0xFFE0607E)
    /** Home ring: track and core-disc gradients, today-marker disc and its shadow. */
    val RingTrack get() = if (dark) listOf(Color(0xFF242424), Color(0xFF333333)) else listOf(Color(0xFFF1E7E2), Color(0xFFE7DAD4))
    val RingDisc get() = if (dark) listOf(Color(0xFF1E1E1E), Color(0xFF232323), Color(0xFF262626)) else listOf(Color.White, Color(0xFFFDF3F0), Color(0xFFF6E6E4))
    val Shadow get() = if (dark) Color.Black else Color(0xFF231B22)
}

private fun scheme(dark: Boolean): ColorScheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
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
    // Dialogs: white card (mockup ReglagesTheme), a lighter grey than the cards in dark.
    surfaceContainerHigh = if (dark) Color(0xFF262626) else Color.White,
)

@Composable
fun OpenCycleTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = isDark(mode, isSystemInDarkTheme())
    // The activity is recreated when the phone switches theme; this write only differs on that first composition.
    if (Palette.dark != dark) Palette.dark = dark
    MaterialTheme(colorScheme = scheme(dark), typography = AppTypography, content = content)
}
