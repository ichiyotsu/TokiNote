package com.tokinote.app.ui.notes

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tokinote.app.ui.components.TokiLongPressLabel
import com.tokinote.app.ui.pressScale
import com.tokinote.app.ui.theme.TokiScrollChipBackdrop

/**
 * 顶部玻璃圆钮（设计重构第三阶段，与顶栏返回 chip 同一规格）：
 * 默认 56dp 圆、统一玻璃底（32dp 模糊 + 45% veil + 1dp
 * outlineVariant 45% 描边，见 TokiScrollChipBackdrop）、24dp
 * 图标、pressScale 按压膨胀、长按标签在下方。玻璃采样的
 * hazeState 读 LocalHazeState，按钮须位于内容 hazeSource 根的
 * 兄弟浮层（笔记页由 TimelineScreen 提供本页 hazeState）。
 *
 * [tooltip] 是长按标签，与无障碍文本 [contentDescription] 分开；
 * [containerColor] 非空时作为玻璃 veil 的色相覆盖（强度仍
 * 45%）；[showSurface] 关时不画玻璃底，只剩图标与按压反馈。
 */
@Composable
fun TopActionButton(
    icon: ImageVector,
    contentDescription: String,
    tooltip: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    iconSize: Dp = 24.dp,
    shape: Shape = CircleShape,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color? = null,
    showSurface: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    TokiLongPressLabel(tooltip, modifier, below = true) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .clickable(interactionSource = interaction, indication = ripple()) { onClick() }
                .pressScale(interaction),
            contentAlignment = Alignment.Center,
        ) {
            if (showSurface) {
                // 玻璃层 matchParentSize 兄弟层，内容行撑尺寸；
                // fillMaxSize 会参与测量把钮撑到父级上限。
                TokiScrollChipBackdrop(
                    shape = shape,
                    modifier = Modifier.matchParentSize(),
                    overrideColor = containerColor,
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * 56dp 玻璃圆头像钮，与 AvatarButton 同规格；长按标签文案可
 * 自定义。笔记页页眉已改用 AvatarButton（标签为「设置」），
 * 本组件保留给需要自定义标签的入口。
 */
@Composable
fun TopAvatarButton(
    emoji: String,
    avatarPath: String,
    tooltip: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val image = avatarPath.takeIf { it.isNotBlank() }?.let { rememberImage(it) }
    TokiLongPressLabel(tooltip, modifier, below = true) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = interaction,
                    indication = ripple(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                ) { onClick() }
                .pressScale(interaction),
            contentAlignment = Alignment.Center,
        ) {
            TokiScrollChipBackdrop(
                shape = CircleShape,
                modifier = Modifier.matchParentSize(),
            )
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = tooltip,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Text(
                    text = emoji.ifBlank { "🌿" },
                    fontSize = 26.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
