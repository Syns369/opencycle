// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.log

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.openclue.R
import org.openclue.core.model.Flow
import org.openclue.ui.theme.BodyFont
import org.openclue.ui.theme.Palette

/** Resource string looked up by key (`cat_<id>`, `opt_<id>_<option>`); falls back to the key text. */
@Composable
fun stringByKey(key: String): String {
    val context = LocalContext.current
    val id = context.resources.getIdentifier(key, "string", context.packageName)
    return if (id != 0) context.getString(id) else key
}

private class FlowChoice(val flow: Flow, val label: Int, val dot: Dp)

private val FlowChoices = listOf(
    FlowChoice(Flow.NONE, R.string.log_flow_none, 10.dp),
    FlowChoice(Flow.SPOTTING, R.string.log_flow_spotting, 8.dp),
    FlowChoice(Flow.LIGHT, R.string.log_flow_light, 12.dp),
    FlowChoice(Flow.MEDIUM, R.string.log_flow_medium, 16.dp),
    FlowChoice(Flow.HEAVY, R.string.log_flow_heavy, 20.dp),
)

/** Five equal columns, 4 dp apart; tapping the selected one clears it. */
@Composable
fun FlowButtons(selected: Flow?, onSelect: (Flow?) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (c in FlowChoices) {
            val on = selected == c.flow
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 72.dp)
                    .background(if (on) Palette.AccentTint else Palette.Card, RoundedCornerShape(14.dp))
                    .border(1.5.dp, if (on) Palette.Accent else Palette.Line, RoundedCornerShape(14.dp))
                    .selectable(selected = on, role = Role.RadioButton) { onSelect(if (on) null else c.flow) }
                    .padding(vertical = 10.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                    val dot = Modifier.size(c.dot)
                    if (c.flow == Flow.NONE) {
                        Box(dot.border(1.5.dp, Palette.InkMuted, CircleShape))
                    } else {
                        Box(dot.background(Palette.Accent, CircleShape))
                    }
                }
                Text(
                    stringResource(c.label),
                    color = if (on) Palette.AccentDeep else Palette.InkSoft,
                    fontFamily = BodyFont,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 10.sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Multi-select chips for one category. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagChips(
    options: List<String>,
    label: @Composable (String) -> String,
    selected: List<String>,
    onToggle: (String) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (o in options) {
            val on = o in selected
            Box(
                Modifier
                    .heightIn(min = 44.dp)
                    .background(if (on) Palette.AccentTint else Palette.Chip, RoundedCornerShape(22.dp))
                    .border(BorderStroke(1.5.dp, if (on) Palette.Accent else Palette.Chip), RoundedCornerShape(22.dp))
                    .selectable(selected = on, role = Role.Checkbox) { onToggle(o) }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(o),
                    color = if (on) Palette.AccentDeep else Palette.Ink,
                    fontFamily = BodyFont,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 15.sp,
                )
            }
        }
    }
}
