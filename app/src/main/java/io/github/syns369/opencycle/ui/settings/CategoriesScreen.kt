// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.data.clueOptionsOf
import io.github.syns369.opencycle.core.model.CategoryCheck
import io.github.syns369.opencycle.core.model.defaultCategories
import io.github.syns369.opencycle.ui.AppIcons
import io.github.syns369.opencycle.ui.AppViewModel
import io.github.syns369.opencycle.ui.log.categoryLabel
import io.github.syns369.opencycle.ui.log.optionLabel
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette

@Composable
fun CategoriesScreen(vm: AppViewModel, sv: SettingsViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsState()
    var name by rememberSaveable { mutableStateOf("") }
    var options by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<CategoryCheck.Error?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxSize().background(Palette.Background).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { Icon(AppIcons.Back, stringResource(R.string.log_back), Modifier.size(24.dp), tint = Palette.Ink) }
            ScreenTitle(stringResource(R.string.categories_title))
        }

        SectionTitle(stringResource(R.string.categories_builtin))
        SettingsCard {
            defaultCategories.forEachIndexed { i, c ->
                if (i > 0) RowDivider()
                SettingsSwitchRow(categoryLabel(c.id), null, c.id !in settings.hiddenCategories) { sv.setCategoryVisible(c.id, it) }
            }
        }

        if (settings.customOptions.values.any { it.isNotEmpty() } || settings.customCategories.keys.any { clueOptionsOf(it, settings).isNotEmpty() }) {
            SettingsCard {
                SettingsSwitchRow(stringResource(R.string.categories_clue), stringResource(R.string.categories_clue_sub), settings.clueOptionsShown) { sv.setClueOptionsShown(it) }
            }
        }

        SectionTitle(stringResource(R.string.categories_custom))
        SettingsCard {
            if (settings.customCategories.isEmpty()) {
                SettingsRow(stringResource(R.string.categories_custom_none))
            }
            settings.customCategories.entries.forEachIndexed { i, (label, opts) ->
                if (i > 0) RowDivider()
                SettingsRow(categoryLabel(label), opts.map { optionLabel(label, it) }.joinToString(", ")) {
                    Box(
                        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { deleting = label }.padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            stringResource(R.string.categories_delete, categoryLabel(label)),
                            color = Palette.AccentText, fontFamily = BodyFont, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        SectionTitle(stringResource(R.string.categories_add))
        Column(
            Modifier.fillMaxWidth().background(Palette.Card, RoundedCornerShape(18.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                name, { name = it; error = null },
                label = { Text(stringResource(R.string.categories_name)) },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                isError = error == CategoryCheck.Error.BLANK_NAME || error == CategoryCheck.Error.NAME_TAKEN,
            )
            OutlinedTextField(
                options, { options = it; error = null },
                label = { Text(stringResource(R.string.categories_options)) },
                modifier = Modifier.fillMaxWidth(),
                isError = error == CategoryCheck.Error.NO_OPTIONS,
            )
            error?.let {
                Text(
                    stringResource(
                        when (it) {
                            CategoryCheck.Error.BLANK_NAME -> R.string.categories_err_blank
                            CategoryCheck.Error.NAME_TAKEN -> R.string.categories_err_taken
                            CategoryCheck.Error.NO_OPTIONS -> R.string.categories_err_options
                        },
                    ),
                    color = Palette.Error, fontFamily = BodyFont, fontSize = 14.sp,
                )
            }
            Button(
                onClick = {
                    when (val r = sv.addCustomCategory(name, options)) {
                        is CategoryCheck.Ok -> { name = ""; options = ""; error = null }
                        is CategoryCheck.Error -> error = r
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Accent, contentColor = Color.White),
            ) { Text(stringResource(R.string.categories_add_button), fontFamily = BodyFont, fontWeight = FontWeight.SemiBold) }
        }
    }
    deleting?.let { label ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.categories_delete_title, categoryLabel(label))) },
            text = { Text(stringResource(R.string.categories_delete_text)) },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    sv.deleteCustomCategory(label)
                }) { Text(stringResource(R.string.categories_delete_confirm), color = Palette.AccentText) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.common_cancel), color = Palette.InkSoft) }
            },
        )
    }
}
