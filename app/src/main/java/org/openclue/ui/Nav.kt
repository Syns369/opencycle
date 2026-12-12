// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.openclue.R
import org.openclue.ui.onboarding.RestoreScreen
import org.openclue.ui.onboarding.WelcomeScreen
import org.openclue.ui.theme.BodyFont
import org.openclue.ui.theme.Palette

object Routes {
    const val HOME = "home"
    const val LOG = "log/{epochDay}"
    const val CALENDAR = "calendar"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val WELCOME = "welcome"
    const val RESTORE = "restore"

    fun log(epochDay: Long) = "log/$epochDay"
}

private class Tab(val route: String, val label: Int, val icon: ImageVector)

private val Tabs = listOf(
    Tab(Routes.HOME, R.string.nav_today, AppIcons.Today),
    Tab(Routes.CALENDAR, R.string.nav_calendar, AppIcons.Calendar),
    Tab(Routes.STATS, R.string.nav_stats, AppIcons.Stats),
    Tab(Routes.SETTINGS, R.string.nav_settings, AppIcons.Settings),
)

@Composable
fun OpenClueNav(vm: AppViewModel) {
    val start by vm.startDestination.collectAsState()
    val startRoute = start
    if (startRoute == null) {
        // Plain splash while the vault state is read.
        Box(Modifier.fillMaxSize().background(Palette.Background))
        return
    }
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    Scaffold(
        containerColor = Palette.Background,
        bottomBar = { if (Tabs.any { it.route == current }) BottomBar(nav, current) },
    ) { padding ->
        NavHost(nav, startDestination = startRoute, modifier = Modifier.padding(padding)) {
            composable(Routes.WELCOME) {
                WelcomeScreen(
                    vm,
                    onContinue = {
                        nav.navigate(Routes.SETTINGS) { popUpTo(Routes.WELCOME) { inclusive = true } }
                    },
                    onRestore = { nav.navigate(Routes.RESTORE) },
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
            composable(Routes.HOME) { Placeholder(R.string.nav_today) }
            composable(Routes.CALENDAR) { Placeholder(R.string.nav_calendar) }
            composable(Routes.STATS) { Placeholder(R.string.nav_stats) }
            composable(Routes.SETTINGS) { Placeholder(R.string.nav_settings) }
            composable(Routes.LOG, arguments = listOf(navArgument("epochDay") { type = NavType.LongType })) {
                Placeholder(R.string.log_title)
            }
        }
    }
}

@Composable
private fun BottomBar(nav: NavHostController, current: String?) {
    Column(Modifier.fillMaxWidth().background(Palette.Card).navigationBarsPadding()) {
        HorizontalDivider(color = Palette.Line)
        Row(Modifier.fillMaxWidth().height(72.dp)) {
            for (tab in Tabs) {
                val selected = tab.route == current
                val tint = if (selected) Palette.AccentText else Palette.InkMuted
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .selectable(selected = selected, role = Role.Tab) {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Icon(tab.icon, null, Modifier.size(22.dp), tint = tint)
                    Text(
                        stringResource(tab.label),
                        color = tint,
                        fontFamily = BodyFont,
                        fontSize = androidx.compose.ui.unit.TextUnit(12f, androidx.compose.ui.unit.TextUnitType.Sp),
                        fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Normal,
                    )
                }
            }
        }
    }
}

/** Stands in until the real screens of Tasks 8-10 replace it. */
@Composable
private fun Placeholder(title: Int) {
    Box(Modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.Center) {
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
    }
}
