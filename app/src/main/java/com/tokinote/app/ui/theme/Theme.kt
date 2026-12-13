package com.tokinote.app.ui.theme

import android.os.Build
import android.graphics.Typeface
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.tokinote.app.data.AppFont
import com.tokinote.app.data.ColorPreset
import java.io.File

/**
 * 配色选择（设计重构第一阶段，对齐 TokiUI for Music）：
 * 默认走固定色板——中性面（页底 / 卡片 / surfaceContainer 阶梯 /
 * pill / 次级 / 错误）深浅成对，数值与 TokiMusic 现行
 * tokiMusicColorScheme / tokiMusicLightColorScheme 的中性阶梯一致；
 * primary / tertiary 仍由 colorPreset 决定（默认 Matcha 绿，见
 * [ColorScheme.withPreset]），即固定色板提供中性面、预设提供主色。
 * dynamicColor 打开时仍走系统动态取色（用户设置保留，不叠预设）；
 * amoled 深色仍纯黑（与新色板本就一致，保留逻辑）；themeMode 的
 * System / Light / Dark 由调用方折算成 [TokiNoteTheme] 的 darkTheme。
 */

/**
 * 固定深色 ColorScheme：背景 / 表面纯黑，卡片走 surfaceContainer
 * 阶梯（Lowest 黑 → Low #0E0E10 → Container #1C1C1E →
 * High #2C2C2E → Highest #3D3D4E），主色为 Matcha 绿家族，
 * 错误色为 #FF3B30。两档面板的恒深色内容也用这一套
 * （见 Glass.kt 的 TokiDarkSheetTheme）。
 */
fun tokiNoteDarkColorScheme(): ColorScheme = darkColorScheme(
    primary = primaryDark, onPrimary = onPrimaryDark,
    primaryContainer = primaryContainerDark, onPrimaryContainer = onPrimaryContainerDark,
    inversePrimary = inversePrimaryDark,
    secondary = TokiSecondary, onSecondary = Color.Black,
    secondaryContainer = TokiSurfaceHigh, onSecondaryContainer = Color.White,
    tertiary = tertiaryDark, onTertiary = onTertiaryDark,
    tertiaryContainer = tertiaryContainerDark, onTertiaryContainer = onTertiaryContainerDark,
    background = TokiBlack, onBackground = Color.White,
    surface = TokiBlack, onSurface = Color.White,
    surfaceVariant = TokiCard, onSurfaceVariant = TokiSecondary,
    surfaceDim = TokiBlack, surfaceBright = TokiSurfaceHigh,
    surfaceContainerLowest = TokiBlack, surfaceContainerLow = Color(0xFF0E0E10),
    surfaceContainer = TokiCard, surfaceContainerHigh = TokiSurfaceHigh,
    surfaceContainerHighest = Color(0xFF3D3D4E),
    inverseSurface = Color.White, inverseOnSurface = Color.Black,
    error = TokiErrorRed, onError = Color.White,
    errorContainer = Color(0xFF5A1A18), onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF55555E), outlineVariant = TokiSurfaceHigh, scrim = Color.Black,
    surfaceTint = primaryDark,
    primaryFixed = primaryContainerDark, primaryFixedDim = primaryDark,
    onPrimaryFixed = onPrimaryContainerDark, onPrimaryFixedVariant = onPrimaryContainerDark,
    secondaryFixed = TokiSurfaceHigh, secondaryFixedDim = TokiCard,
    onSecondaryFixed = Color.White, onSecondaryFixedVariant = TokiSecondary,
    tertiaryFixed = tertiaryContainerDark, tertiaryFixedDim = tertiaryDark,
    onTertiaryFixed = onTertiaryContainerDark, onTertiaryFixedVariant = onTertiaryContainerDark,
)

/**
 * 固定浅色 ColorScheme：与深色逐角色成对——背景 / 表面纯白
 * （对应纯黑），卡片走 surfaceContainer 阶梯（Lowest 白 →
 * Low #F7F7F9 → Container #F2F2F4 → High #E9E9ED →
 * Highest #DEDEE5），正文墨色 #1C1C1E，次级文本 #6E6E73，
 * 主色仍为 Matcha 绿家族，错误色仍为 #FF3B30。
 */
fun tokiNoteLightColorScheme(): ColorScheme = lightColorScheme(
    primary = primaryLight, onPrimary = onPrimaryLight,
    primaryContainer = primaryContainerLight, onPrimaryContainer = onPrimaryContainerLight,
    inversePrimary = inversePrimaryLight,
    secondary = TokiSecondaryLight, onSecondary = Color.White,
    secondaryContainer = TokiSurfaceHighLight, onSecondaryContainer = TokiInk,
    tertiary = tertiaryLight, onTertiary = onTertiaryLight,
    tertiaryContainer = tertiaryContainerLight, onTertiaryContainer = onTertiaryContainerLight,
    background = Color.White, onBackground = TokiInk,
    surface = Color.White, onSurface = TokiInk,
    surfaceVariant = TokiCardLight, onSurfaceVariant = TokiSecondaryLight,
    surfaceDim = Color(0xFFDDDDE2), surfaceBright = Color.White,
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF7F7F9),
    surfaceContainer = TokiCardLight, surfaceContainerHigh = TokiSurfaceHighLight,
    surfaceContainerHighest = Color(0xFFDEDEE5),
    inverseSurface = TokiInk, inverseOnSurface = Color.White,
    error = TokiErrorRed, onError = Color.White,
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF5A1A18),
    outline = Color(0xFFC6C6C8), outlineVariant = Color(0xFFE3E3E8), scrim = Color.Black,
    surfaceTint = primaryLight,
    primaryFixed = primaryContainerLight, primaryFixedDim = primaryLight,
    onPrimaryFixed = onPrimaryContainerLight, onPrimaryFixedVariant = onPrimaryContainerLight,
    secondaryFixed = TokiSurfaceHighLight, secondaryFixedDim = TokiCardLight,
    onSecondaryFixed = TokiInk, onSecondaryFixedVariant = TokiSecondaryLight,
    tertiaryFixed = tertiaryContainerLight, tertiaryFixedDim = tertiaryLight,
    onTertiaryFixed = onTertiaryContainerLight, onTertiaryFixedVariant = onTertiaryContainerLight,
)

/** 兼容旧引用名：即固定色板深 / 浅两套。 */
val darkScheme: ColorScheme = tokiNoteDarkColorScheme()
val lightScheme: ColorScheme = tokiNoteLightColorScheme()

val LocalDarkTheme = staticCompositionLocalOf { false }
val LocalCardShape = staticCompositionLocalOf<Shape> { ExpressiveCardShape }
val LocalChipShape = staticCompositionLocalOf<Shape> { ExpressiveChipShape }
val LocalFabShape = staticCompositionLocalOf<Shape> { ExpressiveFabShape }
val LocalIslandShape = staticCompositionLocalOf<Shape> { ExpressiveIslandShape }
val LocalSheetShape = staticCompositionLocalOf<Shape> { ExpressiveSheetShape }

/**
 * 全 App 页面底色：纯页底色（深黑 / 浅白），不再做 surface 家族的
 * 纵向台阶渐变。保留 Brush 签名，调用方 background(brush) 不变；
 * 动态取色时取动态方案的 background。
 */
@Composable
fun tokiPageBackground(): Brush {
    val background = androidx.compose.material3.MaterialTheme.colorScheme.background
    return Brush.verticalGradient(listOf(background, background))
}

/**
 * AMOLED 纯黑：新固定色板深色页底本就是纯黑，这里只把
 * surfaceContainer 阶梯再压一档（卡片仍可辨），逻辑保留给
 * 用户的 amoled 设置。
 */
private fun ColorScheme.trueBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0C),
    surfaceContainer = Color(0xFF141416),
    surfaceContainerHigh = Color(0xFF1F1F22),
    surfaceContainerHighest = Color(0xFF2C2C30),
)

/**
 * 主色预设：只换 primary / tertiary 家族，中性面保持固定色板
 * 不动。Matcha 即固定色板自带的主色，不做任何改动。
 */
private fun ColorScheme.withPreset(preset: ColorPreset, dark: Boolean): ColorScheme = when (preset) {
    ColorPreset.Matcha -> this
    ColorPreset.Blue -> if (dark) {
        copy(
            primary = Color(0xFFA6C8FF),
            onPrimary = Color(0xFF002F52),
            primaryContainer = Color(0xFF1E3F63),
            onPrimaryContainer = Color(0xFFCFE4FF),
            tertiary = Color(0xFF9FCBFF),
            surfaceTint = Color(0xFFA6C8FF),
        )
    } else {
        copy(
            primary = Color(0xFF2E5D8C),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFCFE4FF),
            onPrimaryContainer = Color(0xFF0B2E4F),
            tertiary = Color(0xFF3A6491),
            surfaceTint = Color(0xFF2E5D8C),
        )
    }

    ColorPreset.Purple -> if (dark) {
        copy(
            primary = Color(0xFFD5BBFF),
            onPrimary = Color(0xFF2F1A4A),
            primaryContainer = Color(0xFF4A3168),
            onPrimaryContainer = Color(0xFFEADDFF),
            tertiary = Color(0xFFE3B7FF),
            surfaceTint = Color(0xFFD5BBFF),
        )
    } else {
        copy(
            primary = Color(0xFF6A4C93),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFEADDFF),
            onPrimaryContainer = Color(0xFF3A2552),
            tertiary = Color(0xFF7B4E9E),
            surfaceTint = Color(0xFF6A4C93),
        )
    }

    ColorPreset.Orange -> if (dark) {
        copy(
            primary = Color(0xFFFFB870),
            onPrimary = Color(0xFF4A2A00),
            primaryContainer = Color(0xFF663D0E),
            onPrimaryContainer = Color(0xFFFFDCC2),
            tertiary = Color(0xFFFFB4A0),
            surfaceTint = Color(0xFFFFB870),
        )
    } else {
        copy(
            primary = Color(0xFF9A5B12),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFFDCC2),
            onPrimaryContainer = Color(0xFF4A2A00),
            tertiary = Color(0xFFA8452E),
            surfaceTint = Color(0xFF9A5B12),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TokiNoteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    font: AppFont = AppFont.Auto,
    customFontPath: String = "",
    dynamicColor: Boolean = false,
    amoled: Boolean = false,
    colorPreset: ColorPreset = ColorPreset.Matcha,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    // 先碰一下玻璃能力对象，确保任何 Haze 节点创建前能力判定已就绪。
    TokiBlurCapability.canSampleInWindow
    val base = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> tokiNoteDarkColorScheme()
        else -> tokiNoteLightColorScheme()
    }
    // 动态取色时不叠主色预设；固定色板时预设只换主色家族。
    val preset = if (dynamicColor) base else base.withPreset(colorPreset, darkTheme)
    val scheme = if (amoled && darkTheme) preset.trueBlack() else preset
    val typography = TokiTypography.withFont(resolveFontFamily(context, font, customFontPath))

    CompositionLocalProvider(
        LocalDarkTheme provides darkTheme,
        // MaterialExpressiveTheme 不提供 LocalContentColor：裸 Text()
        // 会默认黑色、在深底上消失。根部统一提供 onBackground。
        LocalContentColor provides scheme.onBackground,
        LocalCardShape provides ExpressiveCardShape,
        LocalChipShape provides ExpressiveChipShape,
        LocalFabShape provides ExpressiveFabShape,
        LocalIslandShape provides ExpressiveIslandShape,
        LocalSheetShape provides ExpressiveSheetShape,
    ) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = if (reduceMotion) MotionScheme.standard() else MotionScheme.expressive(),
            typography = typography,
            shapes = TokiShapes,
            content = content,
        )
    }
}

/** 字体预设解析；自定义字体从应用私有目录读取，失败时回退到 Google Sans。 */
private fun resolveFontFamily(
    context: android.content.Context,
    font: AppFont,
    customFontPath: String,
): FontFamily {
    val fallback = GoogleSansFlex
    return when (font) {
        AppFont.Auto -> fallback
        AppFont.Samsung -> SamsungSans
        AppFont.Md3e -> GoogleSansFlex
        AppFont.PingFang -> systemFontFamily("PingFang SC")
        AppFont.Custom -> runCatching {
            val file = File(customFontPath)
            if (file.isFile && file.length() > 0) FontFamily(Font(file)) else fallback
        }.getOrDefault(fallback)
    }
}

private fun systemFontFamily(name: String): FontFamily =
    FontFamily(Typeface.create(name, Typeface.NORMAL))
