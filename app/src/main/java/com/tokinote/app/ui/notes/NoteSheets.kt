package com.tokinote.app.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tokinote.app.R
import com.tokinote.app.data.Label
import com.tokinote.app.data.Note
import com.tokinote.app.data.TextSize
import com.tokinote.app.data.TextWeight
import com.tokinote.app.ui.components.TokiDialog
import com.tokinote.app.ui.components.segmentedShape
import com.tokinote.app.ui.theme.tokiPillColor

/**
 * 笔记类 sheet 的统一容器：ModalBottomSheet 是独立窗口，
 * 内容源玻璃跨窗口采样不可靠，不强套玻璃，走实色
 * surfaceContainerLow + 顶圆角 28dp（深 #0E0E10 / 浅
 * #F7F7F9，与页底拉开一阶）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetContainer(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            content = content,
        )
    }
}

@Composable
fun SheetTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 12.dp),
    )
}

/**
 * 分组列表行：surfaceContainer 容器底（sheet 的 Low 之上一
 * 阶），非末行底部一道细分隔线从文字左缘起，与
 * SegmentedListItem 同一语言。
 */
@Composable
private fun SheetAction(
    icon: ImageVector,
    label: String,
    shape: Shape,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    divider: Boolean = false,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(16.dp))
            Text(text = label, style = MaterialTheme.typography.titleMedium, color = tint)
        }
        if (divider) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 54.dp)
                    .height(1.dp)
                    .background(
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    ),
            )
        }
    }
}

/** 添加内容：图片 / 文件 / 位置 / 标签。 */
@Composable
fun AttachSheet(
    onDismiss: () -> Unit,
    onPhoto: () -> Unit,
    onFile: () -> Unit,
    onLocation: () -> Unit,
    onTags: () -> Unit,
) {
    SheetContainer(onDismiss = onDismiss) {
        SheetTitle(stringResource(R.string.attach_title))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SheetAction(Icons.Filled.Photo, stringResource(R.string.attach_photo), segmentedShape(0, 4), onPhoto, divider = true)
            SheetAction(Icons.Filled.Description, stringResource(R.string.attach_file), segmentedShape(1, 4), onFile, divider = true)
            SheetAction(Icons.Filled.LocationOn, stringResource(R.string.attach_location), segmentedShape(2, 4), onLocation, divider = true)
            SheetAction(Icons.Filled.Label, stringResource(R.string.attach_tags), segmentedShape(3, 4), onTags)
        }
    }
}

/** 笔记长按菜单。 */
@Composable
fun NoteOptionsSheet(
    note: Note,
    onDismiss: () -> Unit,
    onPin: () -> Unit,
    onDelete: () -> Unit,
) {
    SheetContainer(onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SheetAction(
                icon = Icons.Filled.PushPin,
                label = stringResource(if (note.pinned) R.string.action_unpin else R.string.action_pin),
                shape = segmentedShape(0, 2),
                onClick = onPin,
                divider = true,
            )
            SheetAction(
                icon = Icons.Filled.Delete,
                label = stringResource(R.string.action_delete),
                shape = segmentedShape(1, 2),
                onClick = onDelete,
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun <T> SegmentedOptions(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Surface(
                onClick = { onSelect(value) },
                shape = CircleShape,
                color = if (isSelected) {
                    tokiPillColor()
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                contentColor = if (isSelected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = label, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/** 字号 / 字重（保留原有的字号调整能力）。 */
@Composable
fun FormatSheet(
    note: Note,
    onChange: (Note) -> Unit,
    onDismiss: () -> Unit,
) {
    SheetContainer(onDismiss = onDismiss) {
        SheetTitle(stringResource(R.string.format_title))

        Text(
            text = stringResource(R.string.body_size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, bottom = 6.dp),
        )
        SegmentedOptions(
            options = listOf(
                TextSize.Small to stringResource(R.string.size_small),
                TextSize.Medium to stringResource(R.string.size_medium),
                TextSize.Large to stringResource(R.string.size_large),
            ),
            selected = note.bodySize,
            onSelect = { onChange(note.copy(bodySize = it)) },
        )

        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.format_weight),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, bottom = 6.dp),
        )
        SegmentedOptions(
            options = listOf(
                TextWeight.Normal to stringResource(R.string.weight_normal),
                TextWeight.Medium to stringResource(R.string.weight_medium),
                TextWeight.Bold to stringResource(R.string.weight_bold),
            ),
            selected = note.bodyWeight,
            onSelect = { onChange(note.copy(bodyWeight = it)) },
        )
    }
}

@Composable
fun LabelSheet(
    labels: List<Label>,
    selectedIds: Set<String>,
    onToggle: (String) -> Unit,
    onCreate: (String) -> Label?,
    onDeleteLabel: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newLabel by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Label?>(null) }

    SheetContainer(onDismiss = onDismiss) {
        SheetTitle(stringResource(R.string.labels_title))

        if (labels.isEmpty()) {
            Text(
                text = stringResource(R.string.labels_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            )
        } else Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
        ) {
            labels.forEachIndexed { index, label ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggle(label.id) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = label.id in selectedIds, onCheckedChange = { onToggle(label.id) })
                    Text(
                        text = label.name,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { pendingDelete = label }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.label_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (index < labels.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 56.dp, end = 16.dp)
                            .height(1.dp)
                            .background(
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            ),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = newLabel,
                onValueChange = { newLabel = it },
                singleLine = true,
                label = { Text(stringResource(R.string.label_new_hint)) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    onCreate(newLabel)
                    newLabel = ""
                },
                enabled = newLabel.isNotBlank(),
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = stringResource(R.string.label_add),
                    tint = if (newLabel.isNotBlank()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }

    pendingDelete?.let { label ->
        TokiDialog(
            title = stringResource(R.string.delete_label_title, label.name),
            subtitle = stringResource(R.string.delete_label_body),
            icon = Icons.Filled.Delete,
            confirmText = stringResource(R.string.action_delete),
            confirmDestructive = true,
            onConfirm = {
                onDeleteLabel(label.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}
