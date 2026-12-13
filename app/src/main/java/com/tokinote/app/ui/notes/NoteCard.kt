package com.tokinote.app.ui.notes

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tokinote.app.R
import com.tokinote.app.data.Label
import com.tokinote.app.data.Note
import com.tokinote.app.ui.pressScale
import com.tokinote.app.ui.theme.LocalCardShape
import com.tokinote.app.ui.theme.labelInk
import com.tokinote.app.ui.theme.labelTint

/**
 * Keep 风格卡片：有图时图片在顶部铺满，没有图时整个图片容器都不渲染，
 * 文字直接从卡片顶部开始，避免纯文本卡片出现空白占位。
 *
 * 设计重构第三阶段色板校准：普通卡 surfaceContainer（深
 * #1C1C1E / 浅 #F2F2F4，与纯黑 / 纯白页底拉开一阶），
 * 置顶卡再高一阶 surfaceContainerHigh；图片占位
 * surfaceContainerHighest。按压走卡片档 pressScale 0.95。
 * 正文粗细仍按用户字重设置（bodyWeight），不被全局 Bold 覆盖。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCard(
    note: Note,
    labels: List<Label>,
    showTime: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    onLongPress: (Rect) -> Unit,
) {
    val shape = LocalCardShape.current
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val imagePath = note.media.firstOrNull()
    val image = imagePath?.let { rememberImage(it) }
    val noteLabels = labels.filter { it.id in note.labelIds }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { bounds = it.boundsInRoot() }
            .clip(shape)
            .combinedClickable(
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (bounds != Rect.Zero) onLongPress(bounds)
                },
            )
            .pressScale(interaction, pressedScale = 0.95f),
        shape = shape,
        color = if (note.pinned) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
    ) {
        Column {
            if (imagePath != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(if (compact) 1.12f else 1.55f)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                ) {
                    if (image != null) {
                        Image(
                            bitmap = image,
                            contentDescription = null,
                            modifier = Modifier.fillMaxWidth().aspectRatio(if (compact) 1.12f else 1.55f),
                            contentScale = ContentScale.Crop,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(
                    start = if (compact) 14.dp else 18.dp,
                    end = if (compact) 14.dp else 18.dp,
                    top = if (compact) 13.dp else 16.dp,
                    bottom = if (compact) 14.dp else 18.dp,
                ),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = note.title.ifBlank { stringResource(R.string.note_untitled) },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = if (compact) 19.sp else 25.sp,
                            lineHeight = if (compact) 23.sp else 29.sp,
                            letterSpacing = (-0.4).sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (note.pinned) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }

                if (note.body.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = note.body,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = if (compact) 13.sp else 15.sp,
                            lineHeight = if (compact) 19.sp else 21.sp,
                            fontWeight = note.bodyWeight.toFontWeight(),
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (compact) 3 else 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = buildString {
                            append(note.journalDate.dayLabel())
                            if (showTime) {
                                append("  ")
                                append(note.updatedAt.timeLabel())
                            }
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            letterSpacing = 0.25.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    noteLabels.take(if (compact) 2 else 3).forEach { label ->
                        Text(
                            text = label.name,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                letterSpacing = 0.2.sp,
                            ),
                            color = labelInk(label.colorIndex),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(labelTint(label.colorIndex))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .widthIn(max = if (compact) 62.dp else 78.dp),
                        )
                    }
                }
            }
        }
    }
}
