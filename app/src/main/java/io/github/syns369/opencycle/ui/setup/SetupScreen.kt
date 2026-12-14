// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.setup

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.syns369.opencycle.ui.AppViewModel
import io.github.syns369.opencycle.ui.onboarding.RestoreScreen
import io.github.syns369.opencycle.ui.settings.SettingsViewModel

/**
 * First-launch wizard: one route with its own step stack ([SetupViewModel], saved across process death).
 * System back goes to the previous step; from the first screen it leaves the app.
 */
@Composable
fun SetupScreen(vm: AppViewModel, sv: SettingsViewModel, onFinished: () -> Unit, onExit: () -> Unit) {
    val setup: SetupViewModel = viewModel()
    val state by setup.state.collectAsState()
    BackHandler {
        // After a restore there is nothing to go back to and leaving would skip the end of the setup: stay.
        if (state.canGoBack) setup.dispatch(SetupAction.Back) else if (!state.restored) onExit()
    }
    if (state.restoring) {
        RestoreScreen(vm, onBack = { setup.dispatch(SetupAction.Back) }, onDone = { setup.dispatch(SetupAction.Restored) })
        return
    }
    SetupFrame(state, onBack = { setup.dispatch(SetupAction.Back) }) { step ->
        when (step) {
            SetupStep.WELCOME -> WelcomeStep(
                onStart = { setup.dispatch(SetupAction.Next) },
                onRestore = { setup.dispatch(SetupAction.OpenRestore) },
            )
            SetupStep.PHRASE -> PhraseStep(setup)
            SetupStep.BACKUPS -> BackupStep(vm, sv, onNext = { setup.dispatch(SetupAction.Next) }, onLater = { setup.dispatch(SetupAction.Skip) })
            SetupStep.IMPORT -> ImportStep(setup, sv, onNext = { setup.dispatch(SetupAction.Next) }, onSkip = { setup.dispatch(SetupAction.Skip) })
            SetupStep.DONE -> DoneStep(setup, onFinished)
        }
    }
}
