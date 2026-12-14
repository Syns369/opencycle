// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.ui.calendar.CalendarScreen
import io.github.syns369.opencycle.ui.home.HomeScreen
import io.github.syns369.opencycle.ui.log.LogScreen
import io.github.syns369.opencycle.ui.onboarding.RestoreScreen
import io.github.syns369.opencycle.ui.setup.SetupScreen
import io.github.syns369.opencycle.ui.settings.ChangePhraseDialog
import io.github.syns369.opencycle.ui.settings.CategoriesScreen
import io.github.syns369.opencycle.ui.settings.PhraseScreen
import io.github.syns369.opencycle.ui.settings.SettingsScreen
import io.github.syns369.opencycle.ui.settings.SettingsViewModel
import io.github.syns369.opencycle.ui.stats.HistoryScreen
import io.github.syns369.opencycle.ui.stats.StatsScreen
import io.github.syns369.opencycle.ui.theme.BodyFont
import io.github.syns369.opencycle.ui.theme.Palette

object Routes {
    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val SETUP = "setup"
    const val RESTORE = "restore"
    const val PHRASE = "phrase"
    const val CATEGORIES = "categories"
    /** Whole history, under the Statistics tab. */
    const val HISTORY = "history"
}

private class Tab(val route: String, val label: Int, val icon: ImageVector)

private val Tabs = listOf(
    Tab(Routes.HOME, R.string.nav_today, AppIcons.Today),
    Tab(Routes.CALENDAR, R.string.nav_calendar, AppIcons.Calendar),
    Tab(Routes.STATS, R.string.nav_stats, AppIcons.Stats),
    Tab(Routes.SETTINGS, R.string.nav_settings, AppIcons.Settings),
)

@Composable
fun OpenCycleNav(vm: AppViewModel) {
    val start by vm.startDestination.collectAsState()
    val startRoute = start
    if (startRoute == null) {
        // Plain splash while the vault state is read.
        Box(Modifier.fillMaxSize().background(Palette.Background))
        return
    }
    val context = LocalContext.current
    val sv: SettingsViewModel = viewModel()
    val nav = rememberNavController()
    var confirmNewPhrase by rememberSaveable { mutableStateOf(false) }
    // The day log is one modal sheet hosted here, driven by state (not a nav destination), so its own
    // enter/exit animation is the only one running.
    var logDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    // Screens under a tab keep that tab selected in the bottom bar.
    val current = if (route == Routes.HISTORY) Routes.STATS else route
    // Insets: the Scaffold consumes none. The bottom bar pads for the navigation bar itself, tab
    // screens pad for the status bar, and screens without a bottom bar pad for both bars.
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = Palette.Background,
        bottomBar = { if (Tabs.any { it.route == current }) BottomBar(nav, current, route) },
    ) { padding ->
        NavHost(nav, startDestination = startRoute, modifier = Modifier.padding(padding)) {
            composable(Routes.SETUP) {
                SetupScreen(
                    vm, sv,
                    onFinished = { nav.navigate(Routes.HOME) { popUpTo(Routes.SETUP) { inclusive = true } } },
                    onExit = { (context as? Activity)?.finish() },
                )
            }
            composable(Routes.RESTORE) {
                RestoreScreen(
                    vm,
                    onBack = { nav.popBackStack() },
                    onDone = {
                        nav.navigate(Routes.HOME) { popUpTo(nav.graph.id) { inclusive = true } }
                    },
                )
            }
            composable(Routes.HOME) {
                HomeScreen(
                    vm,
                    onLog = { logDay = it },
                    onSettings = { nav.openTab(Routes.SETTINGS) },
                    onPhrase = { confirmNewPhrase = true },
                    onRestore = { nav.navigate(Routes.RESTORE) },
                )
            }
            composable(Routes.CALENDAR) { CalendarScreen(vm, onLog = { logDay = it }) }
            composable(Routes.STATS) { StatsScreen(vm, onHistory = { nav.navigate(Routes.HISTORY) }) }
            composable(Routes.HISTORY) { HistoryScreen(vm, onBack = { nav.popBackStack() }) }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    vm, sv,
                    onRestore = { nav.navigate(Routes.RESTORE) },
                    onPhrase = { nav.navigate(Routes.PHRASE) },
                    onCategories = { nav.navigate(Routes.CATEGORIES) },
                )
            }
            composable(Routes.PHRASE) { PhraseScreen(sv, onBack = { nav.popBackStack() }, onSaved = { nav.popBackStack() }) }
            composable(Routes.CATEGORIES) { CategoriesScreen(vm, sv, onBack = { nav.popBackStack() }) }
        }
    }
    logDay?.let { day ->
        LogScreen(
            vm, day,
            onDismissed = { logDay = null },
            onCategories = { nav.navigate(Routes.CATEGORIES) },
        )
    }
    if (confirmNewPhrase) {
        ChangePhraseDialog(
            onConfirm = {
                confirmNewPhrase = false
                sv.changePhrase()
                nav.navigate(Routes.PHRASE)
            },
            onDismiss = { confirmNewPhrase = false },
        )
    }
}

/**
 * Today is the root of the tab stack: it pops back to Home. Every other tab opens on its own base screen:
 * no state is saved or restored, so leaving Statistics from "Your whole history" and coming back shows Statistics.
 */
private fun NavHostController.openTab(route: String) {
    if (route == Routes.HOME) {
        if (!popBackStack(Routes.HOME, inclusive = false)) navigate(Routes.HOME) { launchSingleTop = true }
        return
    }
    navigate(route) {
        popUpTo(Routes.HOME)
        launchSingleTop = true
    }
}

@Composable
private fun BottomBar(nav: NavHostController, current: String?, route: String?) {
    Column(Modifier.fillMaxWidth().background(Palette.Card).navigationBarsPadding()) {
        HorizontalDivider(color = Palette.Line)
        Row(Modifier.fillMaxWidth().height(72.dp)) {
            for (tab in Tabs) {
                val selected = tab.route == current
                val tint = if (selected) Palette.AccentText else Palette.InkMuted
                // Whole cell is the touch target; the press ripple is a pill around the icon only.
                val press = remember { MutableInteractionSource() }
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .selectable(selected = selected, interactionSource = press, indication = null, role = Role.Tab) {
                            // On a screen under this tab, the tab returns to its root.
                            if (selected && route != tab.route) nav.popBackStack(tab.route, inclusive = false) else nav.openTab(tab.route)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    // The 56x32 pill overflows the 22 dp icon slot (requiredSize), so the bar layout stays as in the mockup.
                    Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.requiredSize(width = 56.dp, height = 32.dp).clip(RoundedCornerShape(16.dp)).indication(press, ripple()))
                        Icon(tab.icon, null, Modifier.size(22.dp), tint = tint)
                    }
                    Text(
                        stringResource(tab.label),
                        color = tint,
                        fontFamily = BodyFont,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}
