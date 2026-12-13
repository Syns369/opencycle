// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.openclue.ui.AppIcons
import org.openclue.ui.theme.BodyFont
import org.openclue.ui.theme.Palette

@Composable
fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
        color = Palette.InkMuted, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
        letterSpacing = 0.6.sp,
    )
}

/** White rounded card; rows are separated by hairlines. */
@Composable
fun SettingsCard(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Palette.Card)) { content() }
}

@Composable
fun RowDivider() = HorizontalDivider(color = Palette.Line)

/** One row: title + optional subtitle, optional trailing content; clickable when [onClick] is set. */
@Composable
fun SettingsRow(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    val base = Modifier.fillMaxWidth().heightIn(min = 56.dp)
    Row(
        (if (onClick != null) base.clickable(role = Role.Button, onClick = onClick) else base)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 15.sp)
            if (subtitle != null) Text(subtitle, color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 13.sp)
        }
        when {
            trailing != null -> trailing()
            onClick != null -> Icon(AppIcons.Forward, null, Modifier.size(18.dp), tint = Palette.InkMuted)
        }
    }
}

@Composable
fun SettingsSwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    SettingsRow(title, subtitle, onClick = { onChange(!checked) }) {
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = Palette.Accent, checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                uncheckedTrackColor = Palette.Chip, uncheckedBorderColor = Palette.Outline, uncheckedThumbColor = Palette.InkMuted,
            ),
        )
    }
}

@Composable
fun ScreenTitle(text: String) = Text(text, style = MaterialTheme.typography.headlineMedium, color = Palette.Ink)
