package com.tokinote.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tokinote.app.R
import com.tokinote.app.ui.TokiMotion
import com.tokinote.app.ui.pressScale
import com.tokinote.app.ui.theme.LocalBackdropBlur
import com.tokinote.app.ui.theme.LocalHazeState
import com.tokinote.app.ui.theme.TokiScrollChipBackdrop
import com.tokinote.app.ui.theme.TokiSpacing
import com.tokinote.app.ui.theme.tokiFaintShadow
import dev.chrisbanes.haze.HazeState

/**
 * 全 App 统一的悬浮顶栏（设计重构第一阶段，按 TokiMusic 的
 * OverlayTitleHeader 重写，保留 ExpressiveTopBar 名字）：
 * 标题 headlineMedium Bold 放在玻璃胶囊 chip 里，返回键是
 * 56dp 玻璃圆 chip，两者同一套 chrome 玻璃（32dp 模糊 +
 * 45% veil + 1dp 细描边）、间距固定 12dp，恒带磨砂不随
 * 滚动出现或消失。hazeState 从 LocalHazeState 读，顶栏须位于
 * 内容 hazeSource 根的兄弟浮层（玻璃在 source 子树内会被抑制）。
 *
 * 二级页两段式进出：进入时标题先右移让位（返回槽宽 0→68dp
 * 展开）、返回钮再从左侧弹出；退出时返回钮先弹出去、标题再
 * 移回，时序先后分明，参数走 Motion token。首帧即二级页
 * （onBack 非空）直接落位不播动画。
 *
 * 标题切换时 AnimatedContent 上下淡入淡出；[trailing] 贴右
 * （头像入口等），[leading] 在标题组最左侧；[subtitle] 是
 * Tokinote 的扩展（归档页副标题），在标题 chip 内第二行。
 * 顶部按钮长按标签显示在下方。状态栏内边距由外壳 / 页面负责，
 * 本组件不加 statusBarsPadding。
 */
@Composable
fun ExpressiveTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    // 悬浮件淡阴影强度 0→1（滚动离顶后淡入、回顶淡出）；
    // 返回 / 标题 chip 同步，默认 0 不挂阴影。
    shadowAlpha: Float = 0f,
) {
    val hazeState = LocalHazeState.current
    val content = MaterialTheme.colorScheme.onSurface
    val titleShape = RoundedCornerShape(percent = 50)
    // 两段式进出状态：slotProgress 管标题位移（返回槽宽），
    // chipProgress 管返回钮滑入 / 出与透明度。onBack 变空后
    // 保留最后的回调渲染到退出动画结束。
    val slotProgress = remember { Animatable(if (onBack != null) 1f else 0f) }
    val chipProgress = remember { Animatable(if (onBack != null) 1f else 0f) }
    var backComposed by remember { mutableStateOf(onBack != null) }
    var lastOnBack by remember { mutableStateOf(onBack) }
    if (onBack != null) lastOnBack = onBack
    LaunchedEffect(onBack != null) {
        if (onBack != null) {
            backComposed = true
            if (slotProgress.value < 1f) {
                slotProgress.animateTo(1f, TokiMotion.standard())
            }
            if (chipProgress.value < 1f) {
                chipProgress.animateTo(1f, TokiMotion.menuEnter())
            }
        } else if (backComposed) {
            chipProgress.animateTo(0f, TokiMotion.menuExit())
            slotProgress.animateTo(0f, TokiMotion.standard())
            backComposed = false
            lastOnBack = null
        }
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = TokiSpacing.pageMargin),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 标题组贴左：返回 chip 与标题 chip 固定 12dp 间距；标题
        // chip 只取文字所需宽度（weight fill=false），长标题截断。
        Row(
            Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(TokiSpacing.md))
            }
            if (backComposed && lastOnBack != null) {
                // 槽宽随 slotProgress 展开 / 收回，标题被推右 / 移回；
                // 返回钮在槽内随 chipProgress 从左侧弹出 / 弹回。
                Box(
                    Modifier
                        .width((68f * slotProgress.value).coerceIn(0f, 76f).dp)
                        .clipToBounds(),
                ) {
                    Box(
                        Modifier.graphicsLayer {
                            translationX = -(1f - chipProgress.value) * 68.dp.toPx()
                            alpha = chipProgress.value.coerceIn(0f, 1f)
                        },
                    ) {
                        TokiScrollBackChip(onClick = lastOnBack!!, hazeState = hazeState, shadowAlpha = shadowAlpha)
                    }
                }
            }
            Box(
                Modifier
                    .weight(1f, fill = false)
                    .heightIn(min = 56.dp)
                    .tokiFaintShadow(shadowAlpha, titleShape)
                    .clip(titleShape),
                contentAlignment = Alignment.CenterStart,
            ) {
                TokiScrollChipBackdrop(
                    shape = titleShape,
                    hazeState = hazeState,
                    modifier = Modifier.matchParentSize(),
                )
                // 标题（与副标题）切换：上下淡入淡出，位移走
                // standard 弹簧、透明度走 fade tween。
                AnimatedContent(
                    targetState = title to subtitle,
                    transitionSpec = {
                        (fadeIn(TokiMotion.fade()) + slideInVertically(TokiMotion.standard()) { it / 4 }) togetherWith
                            (fadeOut(TokiMotion.fade()) + slideOutVertically(TokiMotion.standard()) { -it / 4 })
                    },
                    label = "headerTitle",
                ) { (currentTitle, currentSubtitle) ->
                    Column(
                        modifier = Modifier.padding(horizontal = TokiSpacing.titleGlyphInset),
                    ) {
                        Text(
                            currentTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!currentSubtitle.isNullOrBlank()) {
                            Text(
                                currentSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        if (trailing != null) {
            // trailing 组贴右：与标题组之间至少留 12dp，其余空间
            // 由 SpaceBetween 分配。
            Box(Modifier.padding(start = TokiSpacing.md)) {
                trailing()
            }
        }
    }
}

/**
 * 返回键自己的 56dp 玻璃圆 chip，与标题胶囊同高同配方，恒带
 * 磨砂。长按标签在下方。hazeState 默认读 LocalHazeState，
 * 调用方也可以显式传入。
 */
@Composable
fun TokiScrollBackChip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdropBlur: Boolean = LocalBackdropBlur.current,
    hazeState: HazeState? = LocalHazeState.current,
    shadowAlpha: Float = 0f,
) {
    val interaction = remember { MutableInteractionSource() }
    val content = MaterialTheme.colorScheme.onSurface
    TokiLongPressLabel(stringResource(R.string.action_back), modifier, below = true) {
        Box(
            Modifier
                .size(56.dp)
                .tokiFaintShadow(shadowAlpha, CircleShape)
                .clip(CircleShape)
                .clickable(interactionSource = interaction, indication = ripple()) { onClick() }
                .pressScale(interaction),
            contentAlignment = Alignment.Center,
        ) {
            TokiScrollChipBackdrop(
                shape = CircleShape,
                backdropBlur = backdropBlur,
                hazeState = hazeState,
                modifier = Modifier.matchParentSize(),
            )
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                tint = content,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
