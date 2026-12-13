package com.tokinote.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tokinote.app.R
import com.tokinote.app.data.Note
import com.tokinote.app.ui.components.ExpressiveTopBar
import com.tokinote.app.ui.components.SegmentedListItem
import com.tokinote.app.ui.components.TokiDialog
import com.tokinote.app.ui.components.TokiLongPressLabel

/**
 * 归档 / 回收站共用列表；归档不可编辑，回收站保留 14 天。
 * 标题栏统一 ExpressiveTopBar（副标题保留），列表改 Gboard
 * 分组行（整列一组、2dp 缝、组内细分隔线），行尾恢复 /
 * 删除图标钮；删除先经 TokiDialog 确认（destructive）。
 * 本页不接收外壳 contentPadding，状态栏 / 导航栏内边距自理。
 */
@Composable
fun ArchiveListScreen(
    title: String,
    subtitle: String,
    notes: List<Note>,
    onBack: () -> Unit,
    onRestore: (String) -> Unit,
    onDelete: (String) -> Unit,
    deleteLabel: String,
) {
    var pendingDelete by remember { mutableStateOf<Note?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        ExpressiveTopBar(
            title = title,
            subtitle = subtitle,
            onBack = onBack,
            modifier = Modifier.statusBarsPadding(),
        )

        if (notes.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.archive_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            itemsIndexed(notes, key = { _, note -> note.id }) { index, note ->
                SegmentedListItem(
                    title = note.title.ifBlank { stringResource(R.string.note_untitled) },
                    subtitle = note.body.takeIf { it.isNotBlank() },
                    icon = null,
                    index = index,
                    count = notes.size,
                    onClick = {},
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TokiLongPressLabel(
                                stringResource(R.string.archive_restore),
                            ) {
                                IconButton(onClick = { onRestore(note.id) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Restore,
                                        contentDescription = stringResource(
                                            R.string.archive_restore,
                                        ),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            TokiLongPressLabel(deleteLabel) {
                                IconButton(onClick = { pendingDelete = note }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = deleteLabel,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    },
                )
            }
        }
    }

    pendingDelete?.let { note ->
        TokiDialog(
            title = deleteLabel,
            onDismiss = { pendingDelete = null },
            icon = Icons.Filled.Delete,
            confirmText = deleteLabel,
            onConfirm = {
                pendingDelete = null
                onDelete(note.id)
            },
            confirmDestructive = true,
        ) {
            Text(
                text = note.title.ifBlank { stringResource(R.string.note_untitled) },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
