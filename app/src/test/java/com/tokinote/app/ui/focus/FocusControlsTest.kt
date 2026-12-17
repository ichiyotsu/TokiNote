package com.tokinote.app.ui.focus

import org.junit.Assert.assertEquals
import org.junit.Test

class FocusControlsTest {
    @Test fun idleFocusOffersOpenTimerAndIdleBreakOffersSkip() {
        assertEquals(FocusSecondaryAction.StartOpen, focusSecondaryAction(FocusPhase.Idle, FocusMode.Focus))
        FocusMode.entries.filter { it != FocusMode.Focus }.forEach { mode ->
            assertEquals(FocusSecondaryAction.SkipBreak, focusSecondaryAction(FocusPhase.Idle, mode))
        }
    }

    @Test fun activeOrPausedSessionsDoNotOfferActionsThatReplaceTheirProgress() {
        FocusMode.entries.forEach { mode ->
            assertEquals(FocusSecondaryAction.None, focusSecondaryAction(FocusPhase.Running, mode))
            assertEquals(FocusSecondaryAction.None, focusSecondaryAction(FocusPhase.Paused, mode))
        }
    }
}
