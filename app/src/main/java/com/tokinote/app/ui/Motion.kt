package com.tokinote.app.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min

/**
 * 统一的动效开关。MainActivity 依据「减弱动效」设置提供值，
 * 所有转场、按压反馈都读这里，关掉后直接落到终态。
 */
val LocalMotionEnabled = staticCompositionLocalOf { true }

/**
 * 全局 Motion 令牌（设计重构第一阶段，移植 TokiMusic 现行 token 表）。
 *
 * 令牌语言为 Cirro 的 spring(durationMs, bounce) 命名法：bounce ≥ 0
 * 时 dampingRatio = 1 − bounce（欠阻尼带弹），bounce < 0 时
 * dampingRatio = 1 / (1 + bounce)（过阻尼）；stiffness =
 * (2π / (durationMs/1000))²。全局节奏：位移用弹簧、透明度用
 * tween；进场带一点回弹、退场 150ms FastOutLinearIn 快速收走；
 * 颜色 tween 400（大色面 500）、遮罩 tween 200。全局主力
 * 300/0.1、小控件 250/0.1、大表面进场 400/0.15。
 *
 * 命名规格都是泛型函数：同一规格要喂 Float / IntOffset 等不同
 * 通道，写成 val 只能绑一种类型。调用形如 TokiMotion.standard()，
 * 多数调用点可由上下文推断类型。
 *
 * 与旧 token 的关系：旧 Int 时长 standard / quick / expressive /
 * slow 已改名为 standardMs / quickMs / expressiveMs / slowMs
 * （数值不变），避免与新 standard() 函数冲突；旧 spring val
 * spatial / emphasized / overshoot 与 emphasizedEasing 保留，
 * 现有调用点（GroupDrawer / JournalEditorScreen / ProfileSheet）
 * 不断，后续阶段再逐步迁到新 token。
 */
object TokiMotion {

    /** bounce → dampingRatio（先 clamp 到 [-0.99999, 1]，Cirro 口径）。 */
    fun cirroDamping(bounce: Float): Float {
        val b = bounce.coerceIn(-0.99999f, 1f)
        return if (b >= 0f) 1f - b else 1f / (1f + b)
    }

    /** durationMs → stiffness：(2π / (durationMs/1000))²。 */
    fun cirroStiffness(durationMs: Int): Float {
        val omega = (2.0 * PI / (durationMs / 1000.0)).toFloat()
        return omega * omega
    }

    /** Cirro spring(durationMs, bounce)：全表统一入口。 */
    fun <T> cirroSpring(durationMs: Int, bounce: Float): SpringSpec<T> =
        spring(dampingRatio = cirroDamping(bounce), stiffness = cirroStiffness(durationMs))

    // ---- 全局主力档 ----

    /** 全局主力（300/0.1）：一般位移、bounds 形变、展开收起。 */
    fun <T> standard(): SpringSpec<T> = cirroSpring(300, 0.1f)

    /** 小控件（250/0.1）：segmented 指示器、chip 落位等。 */
    fun <T> smallControl(): SpringSpec<T> = cirroSpring(250, 0.1f)

    /** segmented 指示器（250/0.1），[smallControl] 的语义别名。 */
    fun <T> segmented(): SpringSpec<T> = smallControl()

    /** 跟手平滑（80/0.15）：swipe-back / scrub 的贴合通道。 */
    fun <T> follow(): SpringSpec<T> = cirroSpring(80, 0.15f)

    // ---- 进弹簧、出 tween（面板 / 菜单 / 全屏层） ----

    /** 大表面进场（400/0.15）：sheet / 全屏层 / 停靠面板欠阻尼弹簧进。 */
    fun <T> surfaceEnter(): SpringSpec<T> = cirroSpring(400, 0.15f)

    /** 菜单进场（300/0.15）：菜单量级比大表面快一档。 */
    fun <T> menuEnter(): SpringSpec<T> = cirroSpring(300, 0.15f)

    /** 菜单退场（250/0）：菜单是少数退场也用弹簧的组件，但 bounce 归零。 */
    fun <T> menuExit(): SpringSpec<T> = cirroSpring(250, 0f)

    /** 小弹窗进 / 退（250/-0.1）：过阻尼 1.111、无回弹，比 sheet 更快更稳。 */
    fun <T> dialog(): SpringSpec<T> = cirroSpring(250, -0.1f)

    /** 附属层退场 tween 150ms FastOutLinearIn(0.4,0,1,1)：进弹簧、出 tween。 */
    fun <T> exitTween(): TweenSpec<T> =
        tween(durationMillis = 150, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f))

    /** 遮罩 tween 200ms FastOutSlowIn（scrim alpha 目标 0.4 全弹窗统一）。 */
    fun <T> scrimTween(): TweenSpec<T> = fade(200)

    /** scrim 目标 alpha（全弹窗 / 面板统一 0.4）。 */
    const val SCRIM_ALPHA = 0.4f

    /** 颜色 tween 400ms：主题色 / 容器色过渡不用弹簧。 */
    fun <T> colorTween(): TweenSpec<T> = fade(400)

    /** 大色面颜色 tween 500ms：整页背景主题色。 */
    fun <T> colorTweenLarge(): TweenSpec<T> = fade(500)

    /** 淡入淡出 tween（透明度通道专用）：默认 200ms FastOutSlowIn。 */
    fun <T> fade(durationMs: Int = FADE_MS): TweenSpec<T> =
        tween(durationMillis = durationMs, easing = FastOutSlowInEasing)

    const val FADE_MS = 200
    const val FADE_FAST_MS = 120
    const val FADE_SLOW_MS = 320

    // ---- 页面转场 ----

    /** 详情 push 主通道（375/0）：略慢于普通页 350/0。 */
    fun <T> push(): SpringSpec<T> = cirroSpring(375, 0f)

    /** 详情 pop 主通道（350/0.1）：轻微回弹落位。 */
    fun <T> pop(): SpringSpec<T> = cirroSpring(350, 0.1f)

    /** Caller 矩形通道 push（350/0）：sharedBounds 边界扩张。 */
    fun <T> heroPush(): SpringSpec<T> = cirroSpring(350, 0f)

    /** Caller 矩形通道 pop（350/0.1）：sharedBounds 边界收回。 */
    fun <T> heroPop(): SpringSpec<T> = cirroSpring(350, 0.1f)

    /** Caller 父页缩放目标（1 − 0.08 = 0.92）与遮罩 alpha（0.6）。 */
    const val CALLER_PARENT_SCALE = 0.92f
    const val CALLER_SCRIM_ALPHA = 0.6f

    /** tab 切换（380/0.15）：方向横滑的 spring 等价，方向感保留。 */
    fun <T> tabSwitch(): SpringSpec<T> = cirroSpring(380, 0.15f)

    // ---- 底栏指示器：lens 平移 + lift 质感 ----

    /** 领先边 / 落位（300/0.15）：指示器中心落位弹簧。 */
    fun <T> lensLeadingEdge(): SpringSpec<T> = cirroSpring(300, 0.15f)

    /** trailing 边（400/0.15）：拖尾边缘慢一档跟上。 */
    fun <T> lensTrailingEdge(): SpringSpec<T> = cirroSpring(400, 0.15f)

    /** 拖拽跟随边（200/0）：按住拖动时非领先边跟随手指。 */
    fun <T> lensDragFollow(): SpringSpec<T> = cirroSpring(200, 0f)

    /** lens lift（250/0）：按下浮起 / 松手落下。 */
    fun <T> lensLift(): SpringSpec<T> = cirroSpring(250, 0f)

    /** lift 最短保持 0.22s：快点按也完整浮起一次，不闪。 */
    const val LENS_LIFT_MIN_HOLD_MS = 220L

    /** lift 时 lens 下内容（图标）的放大倍率（1.16）。 */
    const val LENS_LIFT_CONTENT_SCALE = 1.16f

    // ---- 玻璃件按压（膨胀 + 高光） ----

    /**
     * 玻璃件按压（363/0.5）：按下膨胀而非 Material 式缩小，
     * 松手带回弹 settle。
     */
    fun <T> press(): SpringSpec<T> = cirroSpring(363, 0.5f)

    /** pressRebound 松手回弹（281/0.55）。 */
    fun <T> pressReboundRelease(): SpringSpec<T> = cirroSpring(281, 0.55f)

    /** 按压膨胀目标 scale 基线。 */
    const val PRESS_EXPAND_SCALE = 1.06f

    /** 按压高光峰值 alpha。 */
    const val PRESS_HIGHLIGHT_ALPHA = 0.12f

    /** 高光快入（100/0）。 */
    fun <T> highlightIn(): SpringSpec<T> = cirroSpring(100, 0f)

    /** 高光慢出（500/0）：消散比出现慢五倍，玻璃余光感。 */
    fun <T> highlightOut(): SpringSpec<T> = cirroSpring(500, 0f)

    // ---- 内容按压分档（缩放 + DimIndication 压暗） ----

    /** 卡片档按下 scale 0.95：进 500/0.25、出 400/0.15、最短保持 100ms。 */
    const val PRESS_CARD_SCALE = 0.95f
    const val PRESS_CARD_MIN_HOLD_MS = 100L
    fun <T> pressCardIn(): SpringSpec<T> = cirroSpring(500, 0.25f)
    fun <T> pressCardOut(): SpringSpec<T> = cirroSpring(400, 0.15f)

    /** 通用档按下 scale 0.85：进 400/0.05、出 400/0.4、最短保持 150ms（松开更弹）。 */
    const val PRESS_GENERIC_SCALE = 0.85f
    const val PRESS_GENERIC_MIN_HOLD_MS = 150L
    fun <T> pressGenericIn(): SpringSpec<T> = cirroSpring(400, 0.05f)
    fun <T> pressGenericOut(): SpringSpec<T> = cirroSpring(400, 0.4f)

    /** 大按钮档按下 scale 0.968：进 450/0.2、出 400/0.15、最短保持 80ms。 */
    const val PRESS_BIG_BUTTON_SCALE = 0.968f
    const val PRESS_BIG_BUTTON_MIN_HOLD_MS = 80L
    fun <T> pressBigButtonIn(): SpringSpec<T> = cirroSpring(450, 0.2f)
    fun <T> pressBigButtonOut(): SpringSpec<T> = cirroSpring(400, 0.15f)

    /** DimIndication 压暗 alpha：行 0.1 / 卡 0.05（无 ripple，均匀压暗）。 */
    const val DIM_ALPHA_ROW = 0.1f
    const val DIM_ALPHA_CARD = 0.05f

    /** DimIndication 按下 tween 150ms FastOutSlowIn。 */
    fun <T> dimIn(): TweenSpec<T> = fade(150)

    /** DimIndication 松开 tween 200ms 淡出（取消同参）。 */
    fun <T> dimOut(): TweenSpec<T> = fade(200)

    // ---- Switch / Slider thumb（1.5× + lift + 速度形变） ----

    /** thumb 按下放大倍率 1.5×，lift 最短保持 220ms。 */
    const val THUMB_PRESS_SCALE = 1.5f
    const val THUMB_LIFT_MIN_HOLD_MS = 220L

    /** thumb 浮起 / 落下（250/0，与 lens lift 同钟）。 */
    fun <T> thumbLift(): SpringSpec<T> = cirroSpring(250, 0f)

    // ---- 兼容旧 token（数值不变，后续阶段逐步迁移） ----

    /** 旧空间位移弹簧（带一点回弹），保留给现有调用点。 */
    val spatial = spring<Float>(dampingRatio = 0.82f, stiffness = 380f)

    /** 旧强调弹簧，保留给 GroupDrawer / JournalEditorScreen / ProfileSheet。 */
    val emphasized = spring<Float>(dampingRatio = 0.62f, stiffness = 420f)

    /** 旧过冲弹簧，保留兼容。 */
    val overshoot = spring<Float>(dampingRatio = 0.5f, stiffness = 460f)

    /** Material 3 emphasized decelerate，用于展开 / 悬浮窗。 */
    val emphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** 旧 Int 时长改名（原 quick / standard / expressive / slow）。 */
    const val quickMs = 140
    const val standardMs = 220
    const val expressiveMs = 340
    const val slowMs = 520
}

// ---------------------------------------------------------------------
// 纯函数：内容 alpha 窗口、swipe-back 投影、lens 边缘、橡皮筋、
// 大标题迟滞、thumb 速度形变。机制与数值随 token 表一并移植。
// ---------------------------------------------------------------------

/** easeOutCubic：横向先到位。入参 clamp 到 [0,1]。 */
fun easeOutCubic(p: Float): Float {
    val t = p.coerceIn(0f, 1f)
    val inv = 1f - t
    return 1f - inv * inv * inv
}

/** easeInCubic：先慢后快。入参 clamp 到 [0,1]。 */
fun easeInCubic(p: Float): Float {
    val t = p.coerceIn(0f, 1f)
    return t * t * t
}

/** smoothstep：3t²−2t³，入参 clamp 到 [0,1]。 */
fun smoothstep(p: Float): Float {
    val t = p.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/** 窗口 alpha：进度 p 在 [start, end] 内 smoothstep 0→1，窗口外钳制。 */
fun windowAlpha(p: Float, start: Float, end: Float): Float {
    if (end <= start) return if (p >= end) 1f else 0f
    return smoothstep((p - start) / (end - start))
}

/** Swipe-back 判定阈值（屏宽分数）：min(187.5 / 屏宽dp, 0.5)。 */
fun swipeBackThreshold(screenWidthDp: Float): Float =
    if (screenWidthDp <= 0f) 0.5f else min(187.5f / screenWidthDp, 0.5f)

/**
 * Swipe-back 松手投影判定：投影终点 = 当前拖动分数 + 速度分数 × 0.099
 * （iOS 投影系数），越过 [swipeBackThreshold] 即 pop。[fraction] 为已拖
 * 距离占屏宽比例（右拖为正），[velocityDpPerSec] 右拖为正。
 */
fun swipeBackShouldPop(
    fraction: Float,
    velocityDpPerSec: Float,
    screenWidthDp: Float,
): Boolean {
    if (screenWidthDp <= 0f) return false
    val projected = fraction + (velocityDpPerSec / screenWidthDp) * 0.099f
    return projected > swipeBackThreshold(screenWidthDp)
}

/** Lens 双边缘目标：选中项 [index] 的左右边缘 px（项宽 [itemWidthPx] 等分）。 */
fun lensEdgeTargets(index: Int, itemWidthPx: Float): Pair<Float, Float> =
    (index * itemWidthPx) to ((index + 1) * itemWidthPx)

/** 领先边判定：目标在当前右侧时右边缘领先（300/0.15 快），反之互换。 */
fun lensLeadingIsRight(fromIndex: Int, toIndex: Int, dragVelocityPxPerSec: Float = 0f): Boolean =
    if (toIndex != fromIndex) toIndex > fromIndex else dragVelocityPxPerSec >= 0f

/** iOS 橡皮筋：f(x) = (x·d·c) / (d + c·|x|)，c 默认 0.55。符号保持。 */
fun rubberBand(offset: Float, dimension: Float, coeff: Float = 0.55f): Float {
    if (dimension <= 0f) return 0f
    return (offset * dimension * coeff) / (dimension + coeff * abs(offset))
}

/**
 * 大标题折叠双断点迟滞：滚动距离 ≥56dp 触发折叠，回到 <24dp 才
 * 展开，中间带保持原状态——临界点来回滚不抖。
 */
fun titleCollapsedHysteresis(collapsed: Boolean, scrollDp: Float): Boolean = when {
    !collapsed && scrollDp >= 56f -> true
    collapsed && scrollDp < 24f -> false
    else -> collapsed
}

/** Thumb 速度形变：横向速度拉长、纵向压扁，±20% 封顶。 */
fun thumbVelocityDeform(velocityFraction: Float): Pair<Float, Float> {
    val f = (0.2f * velocityFraction).coerceIn(-0.2f, 0.2f)
    return (1f + f) to (1f - f)
}

/**
 * 按压反馈（玻璃件分档）：传入与 clickable 共用的 [InteractionSource]。
 * 新口径是按下膨胀 + 高光、松手回弹 settle（[TokiMotion.press]），
 * 不再是 Material 式缩小；旧 [pressedScale] 参数保留签名，按
 * expandScale = 1 + (1 − pressedScale) × 0.75 映射成膨胀量
 * （默认 0.96 → 1.03，0.92 → 1.06 即 PRESS_EXPAND_SCALE 基线）。
 * 减弱动效（[LocalMotionEnabled] 关）时直接落终态、无高光。
 */
@Composable
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f,
): Modifier {
    val enabled = LocalMotionEnabled.current
    val pressed by interactionSource.collectIsPressedAsState()
    val expandScale = 1f + (1f - pressedScale) * 0.75f
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) expandScale else 1f,
        animationSpec = TokiMotion.press(),
        label = "pressScale",
    )
    val highlight by animateFloatAsState(
        targetValue = if (enabled && pressed) TokiMotion.PRESS_HIGHLIGHT_ALPHA else 0f,
        animationSpec = if (pressed) TokiMotion.highlightIn() else TokiMotion.highlightOut(),
        label = "pressHighlight",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            // 0.1.7 教训：按压缩放的 graphicsLayer clip 会把动画中超调的
            // 内容切掉，这里只缩放不裁剪，裁剪由调用方的形状负责。
            clip = false
        }
        .drawWithContent {
            drawContent()
            if (highlight > 0.001f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = highlight),
                            Color.Transparent,
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = maxOf(size.width, size.height) * 0.75f,
                    ),
                )
            }
        }
}
