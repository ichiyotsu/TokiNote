package com.tokinote.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.tokinote.app.R
import com.tokinote.app.ui.TokiMotion

/**
 * 全应用统一弹窗（设计重构第一阶段，移植 TokiMusic 现行机制）：
 * 结构固定——左上角 icon（可省略）→ 标题 → 副标题（可省略）→
 * 正文 → 右下角双按钮（取消 / 确认）。单按钮或带输入的弹窗也
 * 走这个组件（正文区放输入控件，按钮按需只给一个），不留旧
 * AlertDialog 样式孤岛。配色全走主题（surfaceContainerHigh /
 * onSurface / error），深浅模式都成立；在两档面板内使用时由
 * TokiDarkSheetTheme 保证恒深色系。
 *
 * 进场：内容 scale 0.92→1 + fade，dialog() 弹簧 250/-0.1
 * 过阻尼无回弹；遮罩浓度口径 SCRIM_ALPHA 0.4（Dialog 窗口
 * 退场由系统即时卸载、无退场动画通道，不为此自研窗口层，
 * 进场单侧落地）。
 */
@Composable
fun TokiDialog(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    confirmEnabled: Boolean = true,
    dismissText: String? = stringResource(R.string.action_cancel),
    confirmDestructive: Boolean = false,
    content: @Composable () -> Unit = {},
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    Dialog(onDismissRequest = onDismiss) {
        AnimatedVisibility(
            visible = visible,
            enter = scaleIn(TokiMotion.dialog(), initialScale = 0.92f) + fadeIn(TokiMotion.scrimTween()),
            exit = fadeOut(TokiMotion.exitTween()),
        ) {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Column(Modifier.padding(24.dp)) {
                    if (icon != null) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = if (confirmDestructive) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    if (subtitle != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    content()
                    Spacer(Modifier.height(20.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        if (dismissText != null) {
                            TextButton(onClick = onDismiss) { Text(dismissText) }
                        }
                        if (confirmText != null && onConfirm != null) {
                            TextButton(onClick = onConfirm, enabled = confirmEnabled) {
                                Text(
                                    confirmText,
                                    color = if (confirmDestructive) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
