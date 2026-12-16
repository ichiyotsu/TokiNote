package com.tokinote.app.ui.notes

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tokinote.app.R
import com.tokinote.app.data.Label
import com.tokinote.app.data.Note
import com.tokinote.app.ui.components.TokiFloatingBottomSheet
import com.tokinote.app.ui.components.TokiLongPressLabel
import com.tokinote.app.ui.pressScale
import com.tokinote.app.ui.theme.LocalCardShape
import com.tokinote.app.ui.theme.labelInk
import com.tokinote.app.ui.theme.labelTint

/** Long-press note preview in the shared inset bottom sheet. */
@Suppress("UNUSED_PARAMETER") // Preserve sourceBounds for callers that still capture the card anchor.
@Composable
fun NotePreviewOverlay(
    note: Note,
    labels: List<Label>,
    sourceBounds: Rect?,
    onDismiss: () -> Unit,
    onOpen: (String) -> Unit,
    onArchive: (String) -> Unit,
    onTrash: (String) -> Unit,
) {
    val cardShape = LocalCardShape.current
    val noteLabels = labels.filter { it.id in note.labelIds }

    TokiFloatingBottomSheet(onDismiss = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 22.dp),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = note.title.ifBlank { stringResource(R.string.note_untitled) },
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            letterSpacing = (-0.5).sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    val closeInteraction = remember { MutableInteractionSource() }
                    TokiLongPressLabel(
                        stringResource(R.string.action_close),
                        below = true,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable(
                                    interactionSource = closeInteraction,
                                    indication = null,
                                    onClick = onDismiss,
                                )
                                .pressScale(closeInteraction),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append(note.journalDate.dayLabel())
                        append("  ")
                        append(note.updatedAt.timeLabel())
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (noteLabels.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        noteLabels.take(3).forEach { label ->
                            Text(
                                text = label.name,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = labelInk(label.colorIndex),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(labelTint(label.colorIndex))
                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = note.body.ifBlank { stringResource(R.string.editor_hint) },
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 8,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = { onOpen(note.id) },
                        shape = CircleShape,
                    ) {
                        Text(stringResource(R.string.preview_open))
                    }
                    TextButton(onClick = { onArchive(note.id) }) {
                        Text(stringResource(R.string.preview_archive))
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { onTrash(note.id) }) {
                        Text(
                            text = stringResource(R.string.preview_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}
