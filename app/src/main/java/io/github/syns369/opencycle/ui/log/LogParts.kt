// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.core.model.Flow
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette

private class FlowChoice(val flow: Flow, val label: Int, val dot: Dp)

private val FlowChoices = listOf(
    FlowChoice(Flow.NONE, R.string.log_flow_none, 14.dp),
    FlowChoice(Flow.SPOTTING, R.string.log_flow_spotting, 6.dp),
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
            val shape = RoundedCornerShape(14.dp)
            Column(
                Modifier
                    .weight(1f)
                    .height(64.dp)
                    .background(if (on) Palette.AccentTint else Palette.Card, shape)
                    .border(if (on) 2.dp else 1.dp, if (on) Palette.Accent else Palette.Outline, shape)
                    .clip(shape)
                    .selectable(selected = on, role = Role.RadioButton) { onSelect(if (on) null else c.flow) }
                    .padding(horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                    val dot = Modifier.size(c.dot)
                    if (c.flow == Flow.NONE) {
                        Box(dot.border(1.5.dp, Palette.DotEmpty, CircleShape))
                    } else {
                        Box(dot.background(Palette.Accent, CircleShape))
                    }
                }
                Text(
                    stringResource(c.label),
                    color = if (on) Palette.AccentDeep else Palette.Ink,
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
            val shape = RoundedCornerShape(20.dp)
            Box(
                Modifier
                    .height(40.dp)
                    .background(if (on) Palette.Ink else Palette.Card, shape)
                    .border(1.dp, if (on) Palette.Ink else Palette.Outline, shape)
                    .clip(shape)
                    .selectable(selected = on, role = Role.Checkbox) { onToggle(o) }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(o),
                    color = if (on) Palette.OnInk else Palette.Ink,
                    fontFamily = BodyFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                )
            }
        }
    }
}
