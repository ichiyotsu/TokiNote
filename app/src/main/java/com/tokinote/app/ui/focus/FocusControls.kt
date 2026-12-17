package com.tokinote.app.ui.focus

internal enum class FocusSecondaryAction { StartOpen, SkipBreak, None }

/** Changing the current segment is only offered before its timer starts. */
internal fun focusSecondaryAction(phase: FocusPhase, mode: FocusMode): FocusSecondaryAction = when {
    phase != FocusPhase.Idle -> FocusSecondaryAction.None
    mode == FocusMode.Focus -> FocusSecondaryAction.StartOpen
    else -> FocusSecondaryAction.SkipBreak
}
