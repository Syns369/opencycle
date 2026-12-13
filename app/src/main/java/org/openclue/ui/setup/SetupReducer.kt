// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue.ui.setup

enum class SetupStep { WELCOME, PHRASE, BACKUPS, IMPORT, DONE }

sealed interface SetupAction {
    data object Next : SetupAction
    data object Back : SetupAction
    data object Skip : SetupAction

    /** "Restore a backup" on the welcome step. */
    data object OpenRestore : SetupAction

    /** The restore succeeded (only meaningful while the restore screen is open). */
    data object Restored : SetupAction
}

/**
 * Wizard position. [restoring] shows the restore screen on top of WELCOME; [restored] means a backup was
 * restored, so the phrase and Clue-import steps are skipped (the user already has a phrase and data).
 */
data class SetupState(
    val step: SetupStep = SetupStep.WELCOME,
    val restoring: Boolean = false,
    val restored: Boolean = false,
) {
    /** False at the very first screen: system back then leaves the app. */
    val canGoBack: Boolean
        get() = restoring || when (step) {
            SetupStep.WELCOME -> false
            SetupStep.BACKUPS -> !restored
            else -> true
        }

    /** Which dot of the page indicator is current (0..4); skipped pages after a restore keep their dot. */
    val pageIndex: Int
        get() = step.ordinal

    /** Back arrow on the screen: not on the first and last pages, and never where [canGoBack] is false. */
    val showBackArrow: Boolean
        get() = canGoBack && step != SetupStep.WELCOME && step != SetupStep.DONE

    fun encode(): String = "${step.name}|$restoring|$restored"

    companion object {
        fun decode(s: String?): SetupState {
            val p = s?.split("|") ?: return SetupState()
            if (p.size != 3) return SetupState()
            val step = SetupStep.entries.firstOrNull { it.name == p[0] } ?: return SetupState()
            return SetupState(step, p[1] == "true", p[2] == "true")
        }
    }
}

fun setupReducer(state: SetupState, action: SetupAction): SetupState = when (action) {
    SetupAction.Next, SetupAction.Skip -> if (state.restoring) state else forward(state)
    SetupAction.Back -> when {
        state.restoring -> state.copy(restoring = false)
        !state.canGoBack -> state
        else -> backward(state)
    }
    SetupAction.OpenRestore ->
        if (state.step == SetupStep.WELCOME && !state.restoring) state.copy(restoring = true) else state
    SetupAction.Restored ->
        if (state.restoring) SetupState(SetupStep.BACKUPS, restoring = false, restored = true) else state
}

private fun forward(s: SetupState): SetupState = when (s.step) {
    SetupStep.WELCOME -> s.copy(step = SetupStep.PHRASE)
    SetupStep.PHRASE -> s.copy(step = SetupStep.BACKUPS)
    SetupStep.BACKUPS -> s.copy(step = if (s.restored) SetupStep.DONE else SetupStep.IMPORT)
    SetupStep.IMPORT -> s.copy(step = SetupStep.DONE)
    SetupStep.DONE -> s
}

private fun backward(s: SetupState): SetupState = when (s.step) {
    SetupStep.WELCOME -> s
    SetupStep.PHRASE -> s.copy(step = SetupStep.WELCOME)
    SetupStep.BACKUPS -> s.copy(step = SetupStep.PHRASE)
    SetupStep.IMPORT -> s.copy(step = SetupStep.BACKUPS)
    SetupStep.DONE -> s.copy(step = if (s.restored) SetupStep.BACKUPS else SetupStep.IMPORT)
}
