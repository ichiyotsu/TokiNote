package com.tokinote.app.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeFeatureFlags
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * 全局统一玻璃配方（设计重构第一阶段，对齐 TokiUI for Music 现行实现）：
 * 32dp 模糊 + surfaceContainer veil 45% + tint（深色白 30%；浅色
 * 暖深 #2A2622 16% → 白 46%）+ 噪点 0.02 + fallback（深黑 45% /
 * 浅白 72%）。底栏胶囊、悬浮标题、详情 chip、搜索栏等所有玻璃
 * 表面共用这一套，不再有普通档 / 强档之分；主题色玻璃只换 veil
 * 色相，强度仍为 45%。
 *
 * 输入一律 [HazeInput.Sources]（消费内容根 hazeSource 录制的内容），
 * 禁止平台窗口背景采样：目标设备 Android 17.0 达不到该路径的
 * 系统门槛，采样器为 null 时会静默回退成全透明。玻璃 chrome
 * 必须是内容 hazeSource 根的兄弟浮层——hazeBlur 位于 hazeSource
 * 子树内会被防递归抑制，只剩 veil 平涂、没有模糊。
 */
val LocalHazeState = compositionLocalOf<HazeState?> { null }

/** 兼容保留：旧调用方以此开关玻璃；新代码玻璃恒开，只看能力判定。 */
val LocalBackdropBlur = compositionLocalOf { true }

/**
 * 内容源采样是否可能成立（底层是 API 31 的 RenderEffect）。
 * 不启用平台窗口背景采样，理由见文件头注释。
 */
@OptIn(ExperimentalHazeApi::class)
object TokiBlurCapability {
    init {
        HazeFeatureFlags.isPlatformBackdropEnabled = false
    }

    val canSampleInWindow: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
}

object TokiGlassParams {
    /** 全局唯一玻璃配方：32dp 模糊 + veil 45% + 噪点 0.02。 */
    val blurRadius: Dp = 32.dp
    const val veilAlpha: Float = 0.45f
    const val noise: Float = 0.02f
    const val darkTintAlpha: Float = 0.30f

    /**
     * 两档面板专用档：模糊降到全局一半 16dp、底色改黑色且更实
     * （黑 veil 0.80），滑动全程参数恒定不跳变。面板恒黑底，
     * 内容恒走深色系（见 [TokiDarkSheetTheme]），浅色模式也不
     * 出现浅底浅字。面板内按钮底同 16dp 模糊 + veil 0.55。
     */
    val sheetBlurRadius: Dp = 16.dp
    const val sheetBlackVeilAlpha: Float = 0.80f
    const val sheetButtonVeilAlpha: Float = 0.55f

    /**
     * 磨砂 tint：深色一层 30% 白霜；浅色先铺一层很轻的暖色暗罩
     * （#2A2622 16%），再盖 46% 白霜，让浅色玻璃比过透的白更沉。
     */
    fun tints(dark: Boolean): List<HazeColorEffect> = if (dark) {
        listOf(HazeColorEffect.tint(Color.White.copy(alpha = darkTintAlpha)))
    } else {
        listOf(
            HazeColorEffect.tint(Color(0xFF2A2622).copy(alpha = 0.16f)),
            HazeColorEffect.tint(Color.White.copy(alpha = 0.46f)),
        )
    }

    /** 采样不可用时的兜底上色：深黑 45% / 浅白 72%。 */
    fun fallback(dark: Boolean): Color =
        if (dark) Color.Black.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.72f)
}

/** 全 App 共用的模糊样式（全局配方，见 [TokiGlassParams]）。 */
internal fun tokiBlurStyle(dark: Boolean): HazeBlurStyle = HazeBlurStyle {
    blurEnabled(true)
    blurRadius(TokiGlassParams.blurRadius)
    noiseFactor(TokiGlassParams.noise)
    backgroundColor(Color.Transparent)
    colorEffects(TokiGlassParams.tints(dark))
    fallbackColorEffect(HazeColorEffect.tint(TokiGlassParams.fallback(dark)))
}

/**
 * 把当前容器变成一层玻璃：内容源采样（[HazeInput.Sources]）+
 * 全局配方。调用方负责先裁形状，本修饰符不画额外实色背景；
 * 需要 veil 的 chrome 表面用 [tokiChromeGlass]。调用方必须位于
 * hazeSource 子树之外（兄弟浮层），否则模糊被抑制。
 */
@Composable
fun Modifier.tokiGlass(state: HazeState): Modifier {
    val dark = LocalDarkTheme.current
    return hazeBlur(
        input = HazeInput.Sources(state),
        style = tokiBlurStyle(dark),
        // 玻璃件面积小，用全分辨率采样，避免降采样糊成平色。
        performanceMode = HazePerformanceMode.Quality,
    )
}

/** 内容源玻璃：与 [tokiGlass] 同一实现（全局只有一套配方）。 */
@Composable
fun Modifier.tokiContentGlass(state: HazeState): Modifier = tokiGlass(state)

/**
 * 下拉菜单的玻璃：菜单是独立 Popup 窗口，内容源采样直接消费
 * hazeSource 录制的内容根，跨窗口回放到菜单之下。调用方先裁
 * 菜单形状再挂本修饰符；菜单容器自身保持低不透明度。
 */
@Composable
fun Modifier.tokiMenuGlass(state: HazeState): Modifier = tokiGlass(state)

/**
 * 全局玻璃 chrome（底栏同款）：统一模糊 + veil。veilColor 为空走
 * surfaceContainer，主题色玻璃传主题色（只换色相、强度恒 45%）；
 * 个别表面需要更透的磨砂时下调 [veilAlpha]。调用方必须位于
 * hazeSource 子树之外（兄弟浮层）。
 */
@Composable
fun Modifier.tokiChromeGlass(
    state: HazeState,
    veilColor: Color? = null,
    veilAlpha: Float = TokiGlassParams.veilAlpha,
): Modifier {
    val veil = veilColor ?: MaterialTheme.colorScheme.surfaceContainer
    return tokiGlass(state).background(veil.copy(alpha = veilAlpha))
}

/** [tokiChromeGlass] 的函数式入口（条件拼 modifier 时用）。 */
@Composable
fun tokiChromeGlassModifier(
    state: HazeState,
    veilColor: Color? = null,
    veilAlpha: Float = TokiGlassParams.veilAlpha,
): Modifier = Modifier.tokiChromeGlass(state, veilColor, veilAlpha)

/**
 * 兼容旧签名：固定尺寸表面的 chrome。内部统一走 chrome 玻璃
 * （32dp 模糊 + 45% veil）；[backdropBlur] 关或采样不可用时退为
 * 实色 surfaceContainer（不再有 3dp primary 描边的实色预设）。
 */
@Composable
fun tokiChrome(state: HazeState, backdropBlur: Boolean): Modifier {
    return if (backdropBlur && TokiBlurCapability.canSampleInWindow) {
        Modifier.tokiChromeGlass(state)
    } else {
        Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
    }
}

/** 兼容旧签名：尺寸会变的表面的 chrome，与 [tokiChrome] 同一配方。 */
@Composable
fun tokiContentChrome(state: HazeState, backdropBlur: Boolean): Modifier =
    tokiChrome(state, backdropBlur)

/**
 * 旧实色描边常量，仅保留兼容旧引用；新代码不再使用 3dp primary
 * 描边，玻璃件描边统一为 1dp outlineVariant 45%（见
 * [TokiScrollChipBackdrop]）。
 */
object TokiChromeStroke {
    val width: Dp = 3.dp
    val barGap: Dp = 6.dp
}

/**
 * 标题 / 返回 chip 的玻璃底：恒带磨砂，不随滚动出现或消失。
 * 能采样时是与底栏相同的 chrome 玻璃 + 1dp outlineVariant 45%
 * 描边；无 hazeState（或玻璃关 / 采样不可用）时 veil 平涂 +
 * 同一道描边。[overrideColor] 非空时 veil 换该色相（强度仍 45%）。
 * 挂在 matchParentSize 的兄弟层上，内容行是唯一撑尺寸的子项。
 */
@Composable
fun TokiScrollChipBackdrop(
    shape: Shape,
    backdropBlur: Boolean = LocalBackdropBlur.current,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = LocalHazeState.current,
    overrideColor: Color? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val veilColor = overrideColor ?: scheme.surfaceContainer
    val border = Modifier.border(1.dp, scheme.outlineVariant.copy(alpha = 0.45f), shape)
    Box(
        modifier
            .clip(shape)
            .then(
                if (backdropBlur && TokiBlurCapability.canSampleInWindow && hazeState != null) {
                    Modifier.tokiChromeGlass(hazeState, veilColor).then(border)
                } else {
                    Modifier.background(veilColor.copy(alpha = TokiGlassParams.veilAlpha)).then(border)
                },
            ),
    )
}

/** 两档面板玻璃样式：16dp 模糊 + 黑 tint + 黑 fallback。 */
internal fun tokiSheetBlurStyle(): HazeBlurStyle = HazeBlurStyle {
    blurEnabled(true)
    blurRadius(TokiGlassParams.sheetBlurRadius)
    noiseFactor(TokiGlassParams.noise)
    backgroundColor(Color.Transparent)
    colorEffects(listOf(HazeColorEffect.tint(Color.Black.copy(alpha = 0.55f))))
    fallbackColorEffect(HazeColorEffect.tint(Color.Black.copy(alpha = 0.92f)))
}

/**
 * 两档面板本体背景：采样内容根的 16dp 真模糊 + 黑色底
 * （veil 0.80）。参数全程恒定，拖拽 / 撑满期间不随 offset
 * 变化。调用方须在 hazeSource 子树之外。
 */
@Composable
fun Modifier.tokiSheetGlass(state: HazeState): Modifier =
    hazeBlur(
        input = HazeInput.Sources(state),
        style = tokiSheetBlurStyle(),
        performanceMode = HazePerformanceMode.Quality,
    ).background(Color.Black.copy(alpha = TokiGlassParams.sheetBlackVeilAlpha))

/** [tokiSheetGlass] 的函数式入口。 */
@Composable
fun tokiSheetGlassModifier(state: HazeState): Modifier = Modifier.tokiSheetGlass(state)

/**
 * 面板内按钮 / 卡片的玻璃：同 16dp 模糊采样内容根，veil 换
 * [veilColor] 0.55；黑 tint 0.45 压住浅色页背板，保证白字在
 * 深浅模式下都可读（不浅底浅字）。
 */
@Composable
fun Modifier.tokiSheetButtonGlass(state: HazeState, veilColor: Color): Modifier =
    hazeBlur(
        input = HazeInput.Sources(state),
        style = HazeBlurStyle {
            blurEnabled(true)
            blurRadius(TokiGlassParams.sheetBlurRadius)
            noiseFactor(TokiGlassParams.noise)
            backgroundColor(Color.Transparent)
            colorEffects(listOf(HazeColorEffect.tint(Color.Black.copy(alpha = 0.45f))))
            fallbackColorEffect(HazeColorEffect.tint(Color.Black.copy(alpha = 0.85f)))
        },
        performanceMode = HazePerformanceMode.Quality,
    ).background(veilColor.copy(alpha = TokiGlassParams.sheetButtonVeilAlpha))

/**
 * 两档面板内容主题：面板恒黑底，内容恒深色系——Tokinote 自己的
 * 深色固定色板（[tokiNoteDarkColorScheme]，主色家族沿用外层
 * 当前预设）+ LocalDarkTheme=true + 白 LocalContentColor，
 * 深浅应用模式下文字 / 开关 / 卡片都成对可读。字体 / 形状沿用
 * 外层主题，只换色板。面板内弹窗同属深色系，与面板一致。
 */
@Composable
fun TokiDarkSheetTheme(content: @Composable () -> Unit) {
    val outer = MaterialTheme.colorScheme
    val scheme = tokiNoteDarkColorScheme().copy(
        primary = outer.primary,
        onPrimary = outer.onPrimary,
        primaryContainer = outer.primaryContainer,
        onPrimaryContainer = outer.onPrimaryContainer,
        tertiary = outer.tertiary,
        onTertiary = outer.onTertiary,
        tertiaryContainer = outer.tertiaryContainer,
        onTertiaryContainer = outer.onTertiaryContainer,
        surfaceTint = outer.primary,
    )
    CompositionLocalProvider(
        LocalDarkTheme provides true,
        LocalContentColor provides Color.White,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes,
            content = content,
        )
    }
}

/**
 * 极淡阴影边缘：给玻璃件一圈可辨的边缘、不做投影感——3dp
 * elevation + 低 alpha spot / ambient 黑。[alpha] 0→1 平滑驱动
 * （如顶栏随离顶状态淡入、回顶淡出）；alpha=0 时不挂 shadow
 * 节点。须挂在 clip 之前（shadow 按 [shape] 绘制、clip=false
 * 不裁自身）。
 */
fun Modifier.tokiFaintShadow(alpha: Float, shape: Shape): Modifier {
    val a = alpha.coerceIn(0f, 1f)
    if (a <= 0.001f) return this
    return shadow(
        elevation = (3f * a).dp,
        shape = shape,
        clip = false,
        ambientColor = Color.Black.copy(alpha = 0.10f * a),
        spotColor = Color.Black.copy(alpha = 0.16f * a),
    )
}

/** [tokiFaintShadow] 的函数式入口（条件拼 modifier 时用）。 */
fun tokiFaintShadowModifier(alpha: Float, shape: Shape): Modifier =
    Modifier.tokiFaintShadow(alpha, shape)
