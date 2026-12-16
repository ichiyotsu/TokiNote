package com.tokinote.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tokinote.app.ui.theme.LocalHazeState
import com.tokinote.app.ui.theme.tokiChromeGlass
import dev.chrisbanes.haze.HazeState

/** Native modal motion and dismissal, with the inset all-corner TokiMusic panel shape. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TokiFloatingBottomSheet(
    onDismiss: () -> Unit,
    canDismiss: Boolean = true,
    hazeState: HazeState? = LocalHazeState.current,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dismissAllowed = rememberUpdatedState(canDismiss)
    val shell = RoundedCornerShape(36.dp)
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = { if (dismissAllowed.value) onDismiss() },
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            confirmValueChange = { it != SheetValue.Hidden || dismissAllowed.value },
        ),
        containerColor = Color.Transparent,
        contentColor = colors.onSurface,
        dragHandle = null,
        scrimColor = Color.Transparent,
    ) {
        Column(
            Modifier.fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                .clip(shell)
                .then(
                    if (hazeState != null) Modifier.tokiChromeGlass(hazeState)
                    else Modifier.background(colors.surfaceContainerHigh),
                ),
        ) {
            Box(Modifier.fillMaxWidth().height(28.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(32.dp, 4.dp).background(
                        colors.onSurfaceVariant.copy(alpha = 0.45f),
                        RoundedCornerShape(2.dp),
                    ),
                )
            }
            content()
        }
    }
}
