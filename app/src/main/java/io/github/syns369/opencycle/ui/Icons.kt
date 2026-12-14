// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

private fun stroked(name: String, vararg paths: String, autoMirror: Boolean = false, width: Float = 2f): ImageVector {
    val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = autoMirror)
    for (d in paths) {
        b.addPath(
            pathData = PathParser().parsePathString(d).toNodes(),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    return b.build()
}

object AppIcons {
    val Today = stroked("today", "M12 4a8 8 0 1 0 0 16a8 8 0 1 0 0-16", "M15 12a3 3 0 1 0-6 0a3 3 0 1 0 6 0")
    val Calendar = stroked(
        "calendar",
        "M6 5h12a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z",
        "M4 10h16", "M9 3v4", "M15 3v4",
    )
    val Stats = stroked("stats", "M5 20V11", "M12 20V5", "M19 20v-6")
    val Settings = stroked(
        "settings",
        "M15 12a3 3 0 1 0-6 0a3 3 0 1 0 6 0",
        "M12 3v3", "M12 18v3", "M3 12h3", "M18 12h3",
        "M5.6 5.6l2.1 2.1", "M16.3 16.3l2.1 2.1", "M5.6 18.4l2.1-2.1", "M16.3 7.7l2.1-2.1",
    )
    val Copy = stroked(
        "copy",
        "M11 9h7a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2h-7a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2z",
        "M5 15V5a1 1 0 0 1 1-1h10",
    )
    /** Printer from Bienvenue.dc.html (stroke 1.8; the paper-tray dot is a tiny ring). */
    val Print = stroked(
        "print",
        "M7 8V4.5A1.5 1.5 0 0 1 8.5 3h7A1.5 1.5 0 0 1 17 4.5V8",
        "M7 17H5.5A2.5 2.5 0 0 1 3 14.5v-4A2.5 2.5 0 0 1 5.5 8h13a2.5 2.5 0 0 1 2.5 2.5v4a2.5 2.5 0 0 1-2.5 2.5H17",
        "M8.5 13h7a1.5 1.5 0 0 1 1.5 1.5v5a1.5 1.5 0 0 1-1.5 1.5h-7A1.5 1.5 0 0 1 7 19.5v-5A1.5 1.5 0 0 1 8.5 13z",
        "M17.5 10.6a0.4 0.4 0 1 0 0 0.8a0.4 0.4 0 1 0 0-0.8",
        width = 1.8f,
    )
    val Back = stroked("back", "M15 5l-7 7l7 7", autoMirror = true, width = 2.2f)
    val Forward = stroked("forward", "M9 5l7 7l-7 7", autoMirror = true, width = 2.2f)
    val Check = stroked("check", "M5 12l5 5L20 7", width = 2.5f)
    val CheckCircle = stroked("check_circle", "M21 12a9 9 0 1 0-18 0a9 9 0 1 0 18 0", "M8 12l3 3l5-6")
    val Key = stroked(
        "key",
        "M11 15.5a3.5 3.5 0 1 0-7 0a3.5 3.5 0 1 0 7 0", "M10 13l9-9", "M16 7l3 3", "M13.5 9.5l2 2",
    )
    val Globe = stroked("globe", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0", "M3 12h18", "M12 3a14 14 0 0 1 0 18a14 14 0 0 1 0-18z")
    val Folder = stroked("folder", "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z")
    val Import = stroked("import", "M12 4v11", "M7 10.5l5 5l5-5", "M5 20h14")
    val Plus = stroked("plus", "M12 5v14", "M5 12h14", width = 2.2f)
    /** Shield with a check at stroke 2 (Settings backup card). */
    val ShieldThin = stroked("shield-thin", "M12 3l7 3v6c0 4.5-3 7.5-7 9-4-1.5-7-4.5-7-9V6z", "M9 12l2 2 4-4")
    /** Padlock (Settings privacy footer). */
    val Lock = stroked("lock", "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2z", "M8 11V8a4 4 0 0 1 8 0v3")
    /** Shield with a check (backup status on Home). */
    val Shield = stroked("shield", "M12 3l7 3v6c0 4.5-3 7.5-7 9-4-1.5-7-4.5-7-9V6z", "M9 12l2 2 4-4", width = 2.2f)
}
