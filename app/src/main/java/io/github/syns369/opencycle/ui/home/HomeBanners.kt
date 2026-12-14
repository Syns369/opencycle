// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.backup.BackupBanner
import io.github.syns369.opencycle.backup.hasTreePermission
import io.github.syns369.opencycle.data.Settings
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette

/** Whether the folder permission still exists; re-checked every time the app comes back to the front. */
@Composable
fun rememberTreePermission(treeUri: String?): Boolean {
    val context = LocalContext.current
    var ok by remember(treeUri) { mutableStateOf(hasTreePermission(context, treeUri)) }
    LifecycleResumeEffect(treeUri) {
        ok = hasTreePermission(context, treeUri)
        onPauseOrDispose { }
    }
    return ok
}

/** Banners shown above everything else on Home; each opens the screen that fixes it. */
@Composable
fun HomeBanners(
    settings: Settings,
    banner: BackupBanner?,
    unreadable: Boolean,
    onPhrase: () -> Unit,
    onSettings: () -> Unit,
    onRestore: () -> Unit,
) {
    if (unreadable) Banner(stringResource(R.string.banner_unreadable), null, onRestore)
    if (!settings.phraseSaved) {
        Banner(stringResource(R.string.banner_phrase), stringResource(R.string.banner_phrase_sub), onPhrase)
    }
    if (banner != null) {
        Banner(
            stringResource(
                when (banner) {
                    BackupBanner.NO_FOLDER -> R.string.banner_backup_never
                    BackupBanner.NEVER -> R.string.banner_backup_never_folder
                    BackupBanner.STALE -> R.string.banner_backup_stale
                    BackupBanner.NO_ACCESS -> R.string.banner_backup_no_access
                },
            ),
            null, onSettings,
        )
    }
}

@Composable
private fun Banner(title: String, sub: String?, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Palette.AccentTint)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(title, color = Palette.AccentDeep, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        if (sub != null) Text(sub, color = Palette.InkSoft, fontFamily = BodyFont, fontSize = 13.sp)
    }
}
