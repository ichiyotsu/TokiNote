package com.tokinote.app.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tokinote.app.R
import com.tokinote.app.data.Note
import com.tokinote.app.data.NoteGroup

@Composable
fun NotebookGroupsScreen(
    notes: List<Note>,
    groups: List<NoteGroup>,
    contentPadding: PaddingValues,
    onOpen: (String) -> Unit,
    onCreate: (String, Set<String>) -> NoteGroup?,
    onUpdate: (String, String, Set<String>) -> Boolean,
    onDelete: (String) -> Unit,
) {
    val active = remember(notes) { notes.filter { !it.archived && it.deletedAt == null } }
    val activeIds = remember(active) { active.mapTo(mutableSetOf()) { it.id } }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var showEditor by rememberSaveable { mutableStateOf(false) }
    val direction = LocalLayoutDirection.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = contentPadding.calculateStartPadding(direction) + 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            end = contentPadding.calculateEndPadding(direction) + 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilledTonalButton(onClick = { editingId = null; showEditor = true }) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(stringResource(R.string.group_add), Modifier.padding(start = 8.dp))
            }
        }
        if (groups.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.groups_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        }
        items(groups, key = { it.id }) { group ->
            Surface(
                onClick = { onOpen(group.id) },
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Filled.Folder, contentDescription = null)
                    Column(Modifier.weight(1f)) {
                        Text(group.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            stringResource(R.string.group_notes_count, group.noteIds.count { it in activeIds }),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { editingId = group.id; showEditor = true }) {
                        Icon(Icons.Filled.Edit, stringResource(R.string.group_edit))
                    }
                }
            }
        }
    }

    if (showEditor) {
        val storedId = editingId
        NoteGroupSheet(
            group = groups.firstOrNull { it.id == storedId },
            notes = active,
            groups = groups,
            onDismiss = { showEditor = false; editingId = null },
            onSave = { name, ids ->
                if (storedId == null) onCreate(name, ids) else onUpdate(storedId, name, ids)
            },
            onDelete = storedId?.let { id -> { onDelete(id) } },
        )
    }
}
