package com.tokinote.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokinote.app.ui.pressScale
import com.tokinote.app.ui.theme.LocalHazeState
import com.tokinote.app.ui.theme.TokiScrollChipBackdrop
import com.tokinote.app.ui.theme.tokiFaintShadow
import dev.chrisbanes.haze.HazeState

/**
 * 顶栏玻璃圆钮（设计重构第一阶段，与顶栏返回 chip 同一配方）：
 * 默认 56dp 圆、玻璃底（TokiScrollChipBackdrop 同配方：chrome
 * 玻璃 + 1dp outlineVariant 45% 描边）、24dp 图标、pressScale
 * 按压膨胀、长按标签在下方。返回、关闭、更多、设置等顶栏动作
 * 统一使用它；hazeState 默认读 LocalHazeState，按钮须位于内容
 * hazeSource 根的兄弟浮层。
 *
 * [containerColor] 非空时作为玻璃 veil 的色相覆盖（强度仍
 * 45%），如媒体查看页的黑底；[shadowElevation] 保留旧参数名，
 * 内部折算成极淡阴影强度（3dp = 满强度），默认 0 不挂阴影。
 */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    iconSize: Dp = 24.dp,
    shape: Shape = CircleShape,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color? = null,
    shadowElevation: Dp = 0.dp,
    hazeState: HazeState? = LocalHazeState.current,
) {
    val interaction = remember { MutableInteractionSource() }
    TokiLongPressLabel(contentDescription, modifier, below = true) {
        Box(
            Modifier
                .size(size)
                .tokiFaintShadow((shadowElevation / 3.dp).coerceIn(0f, 1f), shape)
                .clip(shape)
                .clickable(interactionSource = interaction, indication = ripple()) { onClick() }
                .pressScale(interaction),
            contentAlignment = Alignment.Center,
        ) {
            TokiScrollChipBackdrop(
                shape = shape,
                hazeState = hazeState,
                modifier = Modifier.matchParentSize(),
                overrideColor = containerColor,
            )
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
