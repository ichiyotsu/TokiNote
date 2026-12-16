package com.tokinote.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokinote.app.ui.Dest
import com.tokinote.app.ui.TokiMotion
import com.tokinote.app.ui.pressScale
import com.tokinote.app.ui.theme.tokiPillColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/** 底栏条目：目标页 + Rounded 实心图标 + 名称字符串资源（长按标签与无障碍朗读）。 */
data class NavBarEntry(val dest: Dest, val icon: ImageVector, val labelRes: Int)

/**
 * 底部悬浮胶囊（纯图标无文字，设计重构第一阶段按 TokiMusic 现行
 * 底栏重写）：条目由调用方以 [entries] 传入（不再写死），图标用
 * Rounded 实心单套，选中态只靠 lens 指示器底色（tokiPillColor）
 * 表达，图标着色恒为 onSurface；[action] 是胶囊旁的独立圆钮
 * （见 NavActionButton），与胶囊间隔 8dp。玻璃由调用方以
 * [glass] 传入（chrome 玻璃，兄弟浮层结构见下）。
 *
 * Narrow-window capsule, TokiStudio 0.1.10 structure.
 *
 * Size animation and clipping are separated: the glass lives on a
 * matchParentSize sibling (the ONLY regular child — the item row — is what
 * sizes the capsule; two matchParentSize children would collapse it to 0,
 * the 0.1.7 vanishing-bar bug). The clip guard sits on the item row: it
 * clips to the row width plus an 8dp slack into the gap before the side
 * button, never on the outer box (clipping the glass box would blacken
 * its edge mid-animation).
 *
 * Glass: frost only, no thick stroke（实色预设与 3dp primary
 * 描边已整套删除，只剩玻璃一条外观路径）。
 *
 * 选中指示器是独立透镜层（lens）：单中心 Animatable 平移落位
 * （框形恒定、不做果冻拉伸变形），按下 lift 浮起（等比放大
 * 1.08、图标按接近度放大到 1.16、lift 250/0、最短保持
 * 0.22s）；按住拖动跨 tab 跟手、松手落位触发 onSelect，普通
 * 点按仍直接选。透镜是胶囊玻璃内的 pillColor 底，玻璃
 * matchParentSize sibling 结构不动。
 */
@Composable
fun FloatingNavBar(
    current: Dest,
    onSelect: (Dest) -> Unit,
    modifier: Modifier = Modifier,
    glass: Modifier = Modifier,
    entries: List<NavBarEntry>,
    action: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(percent = 50)
    val inset = 8.dp
    val density = LocalDensity.current
    // 条目等分：单项名义 64dp、高 56dp，窄屏按可用宽收缩不溢出。
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val fixedWidthDp = if (action == null) 40f else 112f
    val itemWidth = ((screenWidthDp - fixedWidthDp) / entries.size.coerceAtLeast(1))
        .coerceIn(32f, 64f).dp
    val itemWidthPx = with(density) { itemWidth.toPx() }
    // 当前页不在胶囊条目内时 selectedIndex = -1，指示器淡出（停在上次
    // 位置），不钳制到 0 跳回首项。
    val selectedIndex = entries.indexOfFirst { it.dest == current }
    var lastSelectedIndex by remember { mutableIntStateOf(selectedIndex.coerceAtLeast(0)) }
    LaunchedEffect(selectedIndex) {
        if (selectedIndex >= 0) lastSelectedIndex = selectedIndex
    }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val pillColor = tokiPillColor()

    // 指示器单中心 Animatable（2026-12-11 乱跳修复）：旧双边缘
    // 实现每个 move 事件 scope.launch 新的 snap/animate，协程启动
    // 顺序与事件顺序脱钩，旧动画后启动把边缘拉回；flex 又对速度
    // 求导放大噪声，两者叠加即真机乱跳。新实现：中心一条
    // Animatable，拖拽在手势协程内顺序 snapTo 跟手，落位由单一
    // effect spring（中断保速）；果冻拉伸由中心速度在绘制期派生
    // （clamp 上限），无额外状态、无求导。
    val centerAnim = remember { Animatable((lastSelectedIndex + 0.5f) * itemWidthPx) }
    val liftAnim = remember { Animatable(0f) }
    val indicatorAlpha = remember { Animatable(if (selectedIndex >= 0) 1f else 0f) }
    var dragging by remember { mutableStateOf(false) }
    var dragCenterPx by remember { mutableFloatStateOf(0f) }
    val liftGen = remember { mutableIntStateOf(0) }
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentHaptic by rememberUpdatedState(haptic)

    // 宽度变化（旋转/分屏）时按比例重锚中心，不跳位。
    var prevItemWidthPx by remember { mutableFloatStateOf(itemWidthPx) }
    LaunchedEffect(itemWidthPx) {
        if (prevItemWidthPx > 0f && prevItemWidthPx != itemWidthPx) {
            centerAnim.snapTo(centerAnim.value * itemWidthPx / prevItemWidthPx)
        }
        prevItemWidthPx = itemWidthPx
    }
    // 落位：单一 effect 驱动，selected/dragging 变化时旧动画被
    // effect 重启干净取消，animateTo 保留当前速度不跳变。
    LaunchedEffect(selectedIndex, dragging, itemWidthPx) {
        if (!dragging && selectedIndex >= 0) {
            centerAnim.animateTo((selectedIndex + 0.5f) * itemWidthPx, TokiMotion.lensLeadingEdge())
        }
    }
    LaunchedEffect(selectedIndex) {
        indicatorAlpha.animateTo(if (selectedIndex >= 0) 1f else 0f, TokiMotion.fade())
    }

    val lensGesture = Modifier.pointerInput(itemWidthPx) {
        val firstCenter = 0.5f * itemWidthPx
        val lastCenter = (entries.size - 0.5f) * itemWidthPx
        awaitPointerEventScope {
            while (true) {
                val downEvent = awaitPointerEvent(PointerEventPass.Initial)
                val down = downEvent.changes.firstOrNull { it.changedToDown() } ?: continue
                val downTime = down.uptimeMillis
                var upTime = downTime
                val startX = down.position.x
                var lastX = startX
                var drag = false
                var nearest = currentSelected.coerceAtLeast(0)
                val gen = ++liftGen.intValue
                scope.launch { liftAnim.animateTo(1f, TokiMotion.lensLift()) }
                var finished = false
                var canceled = false
                while (!finished) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null) {
                        finished = true
                        canceled = true
                        break
                    }
                    upTime = change.uptimeMillis
                    if (!change.pressed) {
                        finished = true
                        canceled = !change.changedToUp()
                    } else {
                        lastX = change.position.x
                        if (!drag && abs(lastX - startX) > viewConfiguration.touchSlop) {
                            drag = true
                            dragging = true
                        }
                        if (drag) {
                            change.consume()
                            // 手势协程内顺序 snap：中心 1:1 跟手，
                            // 不 launch 新协程，无竞态。
                            dragCenterPx = lastX.coerceIn(firstCenter, lastCenter)
                            val idx = (dragCenterPx / itemWidthPx).toInt()
                                .coerceIn(0, entries.lastIndex)
                            if (idx != nearest) {
                                nearest = idx
                                currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                }
                if (drag) {
                    val idx = (dragCenterPx / itemWidthPx).toInt()
                        .coerceIn(0, entries.lastIndex)
                    scope.launch { centerAnim.snapTo(dragCenterPx) }
                    dragging = false
                    if (!canceled && idx != currentSelected) {
                        currentHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentOnSelect(entries[idx].dest)
                    }
                    // 同项松手：dragging 转 false 触发落位 effect 回中心。
                }
                val heldMs = upTime - downTime
                scope.launch {
                    val remain = TokiMotion.LENS_LIFT_MIN_HOLD_MS - heldMs
                    if (remain > 0) delay(remain)
                    if (liftGen.intValue == gen) {
                        liftAnim.animateTo(0f, TokiMotion.lensLift())
                    }
                }
            }
        }
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
    Box(
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .clip(shape)
                .then(glass),
        )
        Row(
            // 2026-12-12 第 1 项：不再给 Row 挂 clipRect 裁剪守卫——
            // 长按 lift 时选择框纵向放大到 56×1.08、横向果冻拉伸，
            // 旧裁剪（行高 + 左右 8dp slack）会把框的上下/侧边吃掉
            // 一部分。选择框改到本 Box 顶层渲染（见 Row 之后的
            // frame 层），底色层也不再被裁。
            modifier = Modifier.padding(horizontal = inset, vertical = inset),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.then(lensGesture)) {
                // 指示器层（图标之下）：pillColor 底 + 高光描边；
                // 位置/拉伸/lift/透明度全走 graphicsLayer 绘制期读。
                Box(
                    Modifier
                        .size(width = itemWidth, height = 56.dp)
                        .align(Alignment.CenterStart)
                        .graphicsLayer {
                            // 2026-12-13 第 10 项：选中框跨项移动取消果冻
                            // 拉伸/椭圆变形——框形恒定、只平移落位（拖拽
                            // 跟手同理不变形）；等比 lift 放大保留。
                            val liftScale = 1f + 0.08f * liftAnim.value
                            translationX = (if (dragging) dragCenterPx else centerAnim.value) - itemWidthPx / 2f
                            scaleX = liftScale
                            scaleY = liftScale
                            alpha = indicatorAlpha.value
                            shadowElevation = with(density) { 10.dp.toPx() } * liftAnim.value
                            this.shape = RoundedCornerShape(percent = 50)
                            clip = false
                        }
                        .background(pillColor, RoundedCornerShape(percent = 50)),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    entries.forEachIndexed { index, entry ->
                        NavItem(
                            entry = entry,
                            selected = index == selectedIndex,
                            onSelect = onSelect,
                            itemWidth = itemWidth,
                            centerAnim = centerAnim,
                            dragCenterPx = if (dragging) dragCenterPx else null,
                            liftAnim = liftAnim,
                            itemCenterPx = (index + 0.5f) * itemWidthPx,
                            itemWidthPx = itemWidthPx,
                        )
                    }
                }
            }
        }
        // 2026-12-12 第 1 项：长按选择框顶层渲染——与指示器底色
        // 同几何同变换（中心/lift/透明度），但画在图标与胶囊
        // 边框之上、不被任何 clip 裁切，长按时框完整可见。
        // 2026-12-13 第 10 项：去掉选中框边框与果冻拉伸，只留
        // lift 高光底色；框形恒定平移。不挡图标、不接指针。
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = inset)
                .size(width = itemWidth, height = 56.dp)
                .zIndex(2f)
                .graphicsLayer {
                    val liftScale = 1f + 0.08f * liftAnim.value
                    translationX = (if (dragging) dragCenterPx else centerAnim.value) - itemWidthPx / 2f
                    scaleX = liftScale
                    scaleY = liftScale
                    alpha = indicatorAlpha.value
                }
                .background(
                    Color.White.copy(alpha = 0.10f * liftAnim.value),
                    RoundedCornerShape(percent = 50),
                ),
        )
    }
    action?.invoke()
    }
}

/**
 * 底栏旁的独立圆形玻璃按钮：胶囊外右侧、与胶囊间隔 8dp 的一颗
 * 独立按钮，56dp 圆，玻璃与胶囊同一层 [glass]。支持长按：有
 * 长按菜单时菜单自己占用长按，名称提示不再一起弹出；无长按
 * 菜单时长按在上方弹出名称标签。图标恒 onSurface。
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NavActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    glass: Modifier = Modifier,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    selected: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val tooltipState = rememberTooltipState()
    // 布局和命中都锁在 56dp 圆里。模糊和按压缩放不能画出这个圆，
    // 否则动画过程中会盖住旁边的胶囊。可见间距仍由外层 8dp 决定。
    Box(modifier.requiredSize(56.dp).clipToBounds()) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            tooltip = { PlainTooltip { Text(contentDescription) } },
            state = tooltipState,
            // 已有长按菜单时，菜单自己占用长按，名称提示不再一起弹出。
            enableUserInput = onLongClick == null,
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .then(glass)
                    .then(if (selected) Modifier.background(tokiPillColor(), CircleShape) else Modifier)
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = ripple(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onClick()
                        },
                        onLongClick = onLongClick?.let { action ->
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                action()
                            }
                        },
                    )
                    .pressScale(interaction),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/**
 * 导航项：纯图标，无文字标签。选中底色已移交 lens 透镜层（本项不再
 * 自绘 pill），图标着色恒为 onSurface（深色方案白、浅色方案墨色，
 * 0.1.21 第 7 项）；宽 64dp、高 56dp，图标 24dp。按下反馈由 lens
 * lift 承担：透镜下图标按与透镜中心的接近度放大到 1.16（拖动跨
 * tab 时放大权重随透镜平滑交接），故本项不再挂 pressScale / ripple。
 */
@Composable
private fun NavItem(
    entry: NavBarEntry,
    selected: Boolean,
    onSelect: (Dest) -> Unit,
    itemWidth: Dp,
    centerAnim: Animatable<Float, *>,
    dragCenterPx: Float? = null,
    liftAnim: Animatable<Float, *>,
    itemCenterPx: Float,
    itemWidthPx: Float,
) {
    val haptic = LocalHapticFeedback.current
    val iconTint = MaterialTheme.colorScheme.onSurface
    // 胶囊本体是纯图标，它唯一会渲染出来的文字就是长按标签
    // （在上方弹出，页名即无障碍朗读文本）。
    TokiLongPressLabel(entryLabel(entry)) {
        Box(
            modifier = Modifier
                .size(width = itemWidth, height = 56.dp)
                .semantics { this.selected = selected }
                .clickable(indication = null, interactionSource = null) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelect(entry.dest)
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                entry.icon,
                contentDescription = entryLabel(entry),
                tint = iconTint,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        val centerNow = dragCenterPx ?: centerAnim.value
                        val proximity =
                            (1f - abs(centerNow - itemCenterPx) / itemWidthPx).coerceIn(0f, 1f)
                        val s = 1f + (TokiMotion.LENS_LIFT_CONTENT_SCALE - 1f) * liftAnim.value * proximity
                        scaleX = s
                        scaleY = s
                    },
            )
        }
    }
}

@Composable
private fun entryLabel(entry: NavBarEntry): String = stringResource(entry.labelRes)
