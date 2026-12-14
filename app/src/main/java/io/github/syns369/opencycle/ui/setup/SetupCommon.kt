// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.setup

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.ui.AppIcons
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette

/**
 * Header geometry shared by every wizard page, so the badge, title and body sit at the same y on all of them
 * and the horizontal slide never reads as vertical movement. Page-specific controls go below the body text.
 */
internal object SetupLayout {
    const val TOP_BAR_DP = 56
    const val PAGE_TOP_DP = 12
    const val PAGE_SIDE_DP = 24
    const val PAGE_BOTTOM_DP = 16
    const val BADGE_DP = 56
    const val BADGE_TO_TITLE_DP = 16
    const val TITLE_TO_BODY_DP = 12
    const val BADGE_TOP_DP = TOP_BAR_DP + PAGE_TOP_DP

    /** Button slots: a primary and a secondary are always reserved, so the area below the page never changes height. */
    const val PRIMARY_DP = 56
    const val SECONDARY_DP = 48
    const val ACTION_GAP_DP = 6
    const val ACTIONS_DP = PRIMARY_DP + ACTION_GAP_DP + SECONDARY_DP
}

/** What the current page wants in the pinned button area; set by [SetupPage], drawn by [SetupFrame]. */
internal class SetupHost {
    var step by mutableStateOf(SetupStep.WELCOME)
    var actions: (@Composable ColumnScope.() -> Unit)? by mutableStateOf(null)
}

private val LocalSetupHost = staticCompositionLocalOf { SetupHost() }

/**
 * Wizard frame, fixed while pages animate: top bar (56 dp, back arrow in a 48 dp button whose icon edge lines up
 * with the 24 dp content margin), the animated page, the page dots and the pinned buttons.
 */
@Composable
internal fun SetupFrame(state: SetupState, onBack: () -> Unit, page: @Composable (SetupStep) -> Unit) {
    val host = remember { SetupHost() }
    host.step = state.step
    Column(Modifier.fillMaxSize().background(Palette.Background).systemBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(SetupLayout.TOP_BAR_DP.dp).padding(start = 12.dp), contentAlignment = Alignment.CenterStart) {
            if (state.showBackArrow) {
                IconButton(onClick = onBack, Modifier.size(48.dp)) {
                    Icon(AppIcons.Back, stringResource(R.string.restore_back), Modifier.size(24.dp), tint = Palette.Ink)
                }
            }
        }
        CompositionLocalProvider(LocalSetupHost provides host) {
            AnimatedContent(
                targetState = state.step,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.TopStart,
                transitionSpec = {
                    // Fade-through only: the user found the horizontal slide made pages look like
                    // they moved up and down. Old page fades out, then the new one fades in.
                    (fadeIn(tween(PAGE_MS / 2, delayMillis = PAGE_MS / 2, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(PAGE_MS / 2, easing = FastOutSlowInEasing))) using SizeTransform(clip = false) { _, _ -> snap() }
                },
                label = "setupPage",
            ) { step -> page(step) }
        }
        PageDots(state.pageIndex)
        Spacer(Modifier.height(20.dp))
        // Fixed height with the primary slot first: a page without a secondary button leaves its slot empty
        // (nothing to see or focus), so the dots and the weighted page area keep the same size on every page.
        Column(
            Modifier.fillMaxWidth().height(SetupLayout.ACTIONS_DP.dp).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(SetupLayout.ACTION_GAP_DP.dp),
        ) { host.actions?.invoke(this) }
        Spacer(Modifier.height(24.dp))
    }
}

internal const val PAGE_MS = 300

/**
 * One page: [content] top-aligned, 32 dp under the top bar (scrolls when taller). Its [actions] are shown in the
 * frame's pinned area rather than inside the page, so they do not move with the transition.
 */
@Composable
internal fun SetupPage(
    step: SetupStep,
    actions: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val host = LocalSetupHost.current
    // During a transition the leaving page recomposes too: only the page for the current step may publish.
    if (step == host.step) SideEffect { host.actions = actions }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = SetupLayout.PAGE_SIDE_DP.dp, end = SetupLayout.PAGE_SIDE_DP.dp, top = SetupLayout.PAGE_TOP_DP.dp, bottom = SetupLayout.PAGE_BOTTOM_DP.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        content = content,
    )
}

/** Badge (56 dp accent-tinted circle), title (30 sp, as Bienvenue.dc.html) and optional body (16 sp), left-aligned. */
@Composable
internal fun SetupHeader(title: String, body: String? = null, badge: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.size(SetupLayout.BADGE_DP.dp).background(Palette.AccentTint, CircleShape), contentAlignment = Alignment.Center) { badge() }
        Spacer(Modifier.height(SetupLayout.BADGE_TO_TITLE_DP.dp))
        Text(title, style = MaterialTheme.typography.headlineLarge)
        if (body != null) {
            Spacer(Modifier.height(SetupLayout.TITLE_TO_BODY_DP.dp))
            Text(body, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp), color = Palette.InkSoft)
        }
    }
}

@Composable
internal fun SetupHeader(title: String, body: String? = null, icon: ImageVector) =
    SetupHeader(title, body) { Icon(icon, null, Modifier.size(32.dp), tint = Palette.AccentDeep) }

internal const val SETUP_PAGES = 5

@Composable
private fun PageDots(current: Int) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(SETUP_PAGES) { i ->
            val width by animateDpAsState(if (i == current) 24.dp else 8.dp, tween(PAGE_MS, easing = FastOutSlowInEasing), label = "dotWidth")
            val color by animateColorAsState(if (i == current) Palette.Accent else Palette.Outline, tween(PAGE_MS, easing = FastOutSlowInEasing), label = "dotColor")
            Box(Modifier.height(8.dp).width(width).background(color, RoundedCornerShape(4.dp)))
        }
    }
}

@Composable
internal fun SetupPrimaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(SetupLayout.PRIMARY_DP.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Palette.Accent, contentColor = Color.White),
    ) { Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, fontFamily = BodyFont) }
}

/** Secondary action as the mockup's text link: 15 sp medium, accent text, 48 dp tall, no outline. */
@Composable
internal fun SetupSecondaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(SetupLayout.SECONDARY_DP.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = Palette.AccentText),
    ) { Text(text, fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 15.sp) }
}

/**
 * A secondary action that must read as a button: mockup's AssistantSauvegardes (like "Copier"): white pill, 1 dp outline,
 * ink text, leading icon. Pressed, it turns to the accent tint (pink fill, accent outline, deep accent text).
 * In a scrolling page Android shows the press only after ~100 ms, so a quick tap would never show it: the tap also
 * holds the tint for a moment before [onClick] runs (the folder picker would otherwise cover it at once).
 * [selected] keeps the tint (a folder is chosen; [text] is then its name). [description] replaces [text] for TalkBack.
 */
@Composable
internal fun SetupOutlinedButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean = false,
    description: String? = null,
    onClick: () -> Unit,
) {
    val interaction = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    var flash by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val on = pressed || flash || selected
    androidx.compose.material3.OutlinedButton(
        onClick = {
            if (!flash) scope.launch {
                flash = true
                kotlinx.coroutines.delay(180)
                onClick()
                kotlinx.coroutines.delay(400)
                flash = false
            }
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (on) Palette.Accent else Palette.Outline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (on) Palette.AccentTint else Palette.Card,
            contentColor = if (on) Palette.AccentDeep else Palette.Ink,
        ),
        interactionSource = interaction,
    ) {
        androidx.compose.material3.Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
        Text(
            text,
            modifier = if (description != null) Modifier.semantics { contentDescription = description } else Modifier,
            fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun SetupCard(minHeight: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().heightIn(min = minHeight).background(Palette.Card, RoundedCornerShape(18.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

/** Mockup AssistantAccueil: small outlined pill (40 dp, 48 dp touch target) with a globe and the current language. */
@Composable
internal fun LanguagePill(name: String, description: String, onClick: () -> Unit) {
    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp).padding(vertical = 4.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Palette.Outline),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Palette.Card, contentColor = Palette.Ink),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
    ) {
        androidx.compose.material3.Icon(io.github.syns369.opencycle.ui.AppIcons.Globe, contentDescription = null, modifier = Modifier.size(18.dp))
        androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
        Text(name, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}
