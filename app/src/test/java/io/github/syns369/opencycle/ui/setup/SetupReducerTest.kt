// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.setup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.syns369.opencycle.ui.setup.SetupAction.Back
import io.github.syns369.opencycle.ui.setup.SetupAction.Next
import io.github.syns369.opencycle.ui.setup.SetupAction.OpenRestore
import io.github.syns369.opencycle.ui.setup.SetupAction.Restored
import io.github.syns369.opencycle.ui.setup.SetupAction.Skip
import io.github.syns369.opencycle.ui.setup.SetupStep.BACKUPS
import io.github.syns369.opencycle.ui.setup.SetupStep.DONE
import io.github.syns369.opencycle.ui.setup.SetupStep.IMPORT
import io.github.syns369.opencycle.ui.setup.SetupStep.PHRASE
import io.github.syns369.opencycle.ui.setup.SetupStep.WELCOME

class SetupReducerTest {
    private fun run(start: SetupState, vararg actions: SetupAction) = actions.fold(start) { s, a -> setupReducer(s, a) }

    @Test
    fun startsAtWelcome() {
        assertEquals(SetupState(WELCOME), SetupState())
    }

    @Test
    fun fullPathNext() {
        val s = run(SetupState(), Next, Next, Next, Next)
        assertEquals(DONE, s.step)
        assertFalse(s.restored)
    }

    @Test
    fun skipActsLikeNextOnBackupsAndImport() {
        assertEquals(IMPORT, run(SetupState(BACKUPS), Skip).step)
        assertEquals(DONE, run(SetupState(IMPORT), Skip).step)
    }

    @Test
    fun nextAndSkipStayOnDone() {
        assertEquals(DONE, run(SetupState(DONE), Next, Skip).step)
    }

    @Test
    fun backWalksTheStepsInReverse() {
        assertEquals(IMPORT, setupReducer(SetupState(DONE), Back).step)
        assertEquals(BACKUPS, setupReducer(SetupState(IMPORT), Back).step)
        assertEquals(PHRASE, setupReducer(SetupState(BACKUPS), Back).step)
        assertEquals(WELCOME, setupReducer(SetupState(PHRASE), Back).step)
    }

    @Test
    fun backFromWelcomeLeavesStateAndCannotGoBack() {
        val s = SetupState(WELCOME)
        assertEquals(s, setupReducer(s, Back))
        assertFalse(s.canGoBack)
        assertTrue(SetupState(PHRASE).canGoBack)
    }

    @Test
    fun restoreOpensAndBackClosesTheRestoreScreen() {
        val open = setupReducer(SetupState(), OpenRestore)
        assertTrue(open.restoring)
        assertEquals(WELCOME, open.step)
        assertTrue(open.canGoBack)
        assertEquals(SetupState(), setupReducer(open, Back))
    }

    @Test
    fun restoreOnlyOpensFromWelcome() {
        assertEquals(SetupState(BACKUPS), setupReducer(SetupState(BACKUPS), OpenRestore))
    }

    @Test
    fun restoredJumpsToBackupsAndSkipsPhraseAndImport() {
        val s = run(SetupState(), OpenRestore, Restored)
        assertEquals(SetupState(BACKUPS, restored = true), s)
        assertEquals(DONE, setupReducer(s, Next).step)
        assertEquals(DONE, setupReducer(s, Skip).step)
    }

    @Test
    fun restoredPathBackNeverReachesPhraseOrImport() {
        val atBackups = SetupState(BACKUPS, restored = true)
        assertFalse(atBackups.canGoBack)
        assertEquals(atBackups, setupReducer(atBackups, Back))
        assertEquals(BACKUPS, setupReducer(SetupState(DONE, restored = true), Back).step)
    }

    @Test
    fun restoredIgnoredOutsideTheRestoreScreen() {
        assertEquals(SetupState(PHRASE), setupReducer(SetupState(PHRASE), Restored))
    }

    @Test
    fun pageIndicator() {
        assertEquals(listOf(0, 1, 2, 3, 4), listOf(WELCOME, PHRASE, BACKUPS, IMPORT, DONE).map { SetupState(it).pageIndex })
        assertEquals(4, SetupState(DONE, restored = true).pageIndex)
    }

    @Test
    fun backArrowOnMiddlePagesOnly() {
        assertFalse(SetupState(WELCOME).showBackArrow)
        assertTrue(SetupState(PHRASE).showBackArrow)
        assertTrue(SetupState(BACKUPS).showBackArrow)
        assertFalse(SetupState(BACKUPS, restored = true).showBackArrow)
        assertTrue(SetupState(IMPORT).showBackArrow)
        assertTrue(SetupState(DONE).showBackArrow)
    }

    @Test
    fun encodesAndDecodesForSavedState() {
        for (s in listOf(SetupState(), SetupState(WELCOME, restoring = true), SetupState(BACKUPS, restored = true), SetupState(DONE))) {
            assertEquals(s, SetupState.decode(s.encode()))
        }
        assertEquals(SetupState(), SetupState.decode("garbage"))
        assertEquals(SetupState(), SetupState.decode(null))
    }
}
