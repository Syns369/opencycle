// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import android.text.format.DateUtils
import io.github.syns369.opencycle.R
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.syns369.opencycle.ui.AppIcons
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette
import io.github.syns369.opencycle.ui.theme.TitleFont

/** Uppercase 13 sp label; 8 dp extra space above every section but the first (Reglages.dc.html). */
@Composable
fun SectionTitle(text: String, first: Boolean = false) {
    Text(
        text.uppercase(),
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = if (first) 0.dp else 8.dp),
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

/** 26 sp Bricolage screen title. */
@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, color = Palette.Ink, fontFamily = TitleFont, fontWeight = FontWeight.Bold, fontSize = 26.sp)

/**
 * Backup status: shield, "Last backup: yesterday, 3:12", where the encrypted files go, then a
 * full-width "Back up now" button (48 dp, fully rounded).
 */
@Composable
fun BackupStatusCard(lastOk: Long?, folder: String?, backingUp: Boolean, onBackup: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxWidth().background(Palette.Card, RoundedCornerShape(18.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Icon(AppIcons.ShieldThin, null, Modifier.size(28.dp), tint = Palette.FertileDark)
            Column {
                Text(
                    if (lastOk == null) {
                        stringResource(R.string.settings_last_backup_never)
                    } else {
                        val rel = DateUtils.getRelativeDateTimeString(
                            context, lastOk, DateUtils.DAY_IN_MILLIS, DateUtils.WEEK_IN_MILLIS, 0,
                        ).toString().replaceFirstChar { it.lowercase() }
                        stringResource(R.string.settings_last_backup, rel)
                    },
                    color = Palette.Ink, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                )
                Text(
                    if (folder == null) stringResource(R.string.settings_backup_note) else stringResource(R.string.settings_backup_where, folder),
                    color = Palette.InkMuted, fontFamily = BodyFont, fontSize = 13.sp, lineHeight = 19.5.sp,
                )
            }
        }
        Button(
            onClick = onBackup,
            enabled = !backingUp,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Palette.Accent, contentColor = Color.White,
                disabledContainerColor = Palette.Accent.copy(alpha = 0.6f), disabledContentColor = Color.White,
            ),
        ) {
            if (backingUp) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                Spacer(Modifier.width(10.dp))
            }
            Text(
                stringResource(if (backingUp) R.string.settings_backup_running else R.string.settings_backup_now),
                fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
            )
        }
    }
}

/** Lock icon and the no-internet sentence under the last card. */
@Composable
fun PrivacyFooter(text: String) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(AppIcons.Lock, null, Modifier.padding(top = 2.dp).size(18.dp), tint = Palette.FertileDark)
        Text(text, color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 13.sp, lineHeight = 19.5.sp)
    }
}
