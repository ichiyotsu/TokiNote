package com.tokinote.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// 主色家族（Matcha 绿，取自 Tomato 的 Material 3 Expressive tokens）：
// 设计重构后中性面改走下方 TokiUI for Music 固定色板，这里只保留
// primary / tertiary 等主色系数值供 Theme 的固定色板与预设引用。
// 旧的中性面常量（backgroundLight 等）保留兼容，不再决定页面底色。
val primaryLight = Color(0xFF4C662B)
val onPrimaryLight = Color(0xFFFFFFFF)
val primaryContainerLight = Color(0xFFCDEDA3)
val onPrimaryContainerLight = Color(0xFF354E16)
val secondaryLight = Color(0xFF586249)
val onSecondaryLight = Color(0xFFFFFFFF)
val secondaryContainerLight = Color(0xFFDCE7C8)
val onSecondaryContainerLight = Color(0xFF404A33)
val tertiaryLight = Color(0xFF386663)
val onTertiaryLight = Color(0xFFFFFFFF)
val tertiaryContainerLight = Color(0xFFBCECE7)
val onTertiaryContainerLight = Color(0xFF1F4E4B)
val errorLight = Color(0xFFBA1A1A)
val onErrorLight = Color(0xFFFFFFFF)
val errorContainerLight = Color(0xFFFFDAD6)
val onErrorContainerLight = Color(0xFF93000A)
val backgroundLight = Color(0xFFF9FAEF)
val onBackgroundLight = Color(0xFF1A1C16)
val surfaceLight = Color(0xFFF9FAEF)
val onSurfaceLight = Color(0xFF1A1C16)
val surfaceVariantLight = Color(0xFFE1E4D5)
val onSurfaceVariantLight = Color(0xFF44483D)
val outlineLight = Color(0xFF75796C)
val outlineVariantLight = Color(0xFFC5C8BA)
val scrimLight = Color(0xFF000000)
val inverseSurfaceLight = Color(0xFF2F312A)
val inverseOnSurfaceLight = Color(0xFFF1F2E6)
val inversePrimaryLight = Color(0xFFB1D18A)
val surfaceDimLight = Color(0xFFDADBD0)
val surfaceBrightLight = Color(0xFFF9FAEF)
val surfaceContainerLowestLight = Color(0xFFFFFFFF)
val surfaceContainerLowLight = Color(0xFFF3F4E9)
val surfaceContainerLight = Color(0xFFEEEFE3)
val surfaceContainerHighLight = Color(0xFFE8E9DE)
val surfaceContainerHighestLight = Color(0xFFE2E3D8)

val primaryDark = Color(0xFFB1D18A)
val onPrimaryDark = Color(0xFF1F3701)
val primaryContainerDark = Color(0xFF354E16)
val onPrimaryContainerDark = Color(0xFFCDEDA3)
val secondaryDark = Color(0xFFBFCBAD)
val onSecondaryDark = Color(0xFF2A331E)
val secondaryContainerDark = Color(0xFF404A33)
val onSecondaryContainerDark = Color(0xFFDCE7C8)
val tertiaryDark = Color(0xFFA0D0CB)
val onTertiaryDark = Color(0xFF003735)
val tertiaryContainerDark = Color(0xFF1F4E4B)
val onTertiaryContainerDark = Color(0xFFBCECE7)
val errorDark = Color(0xFFFFB4AB)
val onErrorDark = Color(0xFF690005)
val errorContainerDark = Color(0xFF93000A)
val onErrorContainerDark = Color(0xFFFFDAD6)
val backgroundDark = Color(0xFF12140E)
val onBackgroundDark = Color(0xFFE2E3D8)
val surfaceDark = Color(0xFF12140E)
val onSurfaceDark = Color(0xFFE2E3D8)
val surfaceVariantDark = Color(0xFF44483D)
val onSurfaceVariantDark = Color(0xFFC5C8BA)
val outlineDark = Color(0xFF8F9285)
val outlineVariantDark = Color(0xFF44483D)
val scrimDark = Color(0xFF000000)
val inverseSurfaceDark = Color(0xFFE2E3D8)
val inverseOnSurfaceDark = Color(0xFF2F312A)
val inversePrimaryDark = Color(0xFF4C662B)
val surfaceDimDark = Color(0xFF12140E)
val surfaceBrightDark = Color(0xFF383A32)
val surfaceContainerLowestDark = Color(0xFF0C0F09)
val surfaceContainerLowDark = Color(0xFF1A1C16)
val surfaceContainerDark = Color(0xFF1E201A)
val surfaceContainerHighDark = Color(0xFF282B24)
val surfaceContainerHighestDark = Color(0xFF33362E)

/**
 * TokiUI for Music 固定色板（设计重构第一阶段）：深浅成对的中性面，
 * 数值与 TokiMusic 现行 TokiMusicColors 一致。固定色板只提供中性面
 * （页底 / 卡片 / surfaceContainer 阶梯 / pill / 次级 / 错误），
 * primary 与 tertiary 仍由用户的 colorPreset 决定（默认 Matcha 绿）。
 */
// 深色：纯黑页底、卡片 #1C1C1E、高一阶 #2C2C2E、pill 灰紫 #54545F。
val TokiBlack: Color = Color(0xFF000000)
val TokiCard: Color = Color(0xFF1C1C1E)
val TokiSurfaceHigh: Color = Color(0xFF2C2C2E)
/** 选中 tab 的 pill：比底栏玻璃浅的灰紫，选中态靠它 + 图标形状区分。 */
val TokiPill: Color = Color(0xFF54545F)
/** 深色次级文本。 */
val TokiSecondary: Color = Color(0xFF8E8E93)
/** 错误 / 退出红，深浅模式同值。 */
val TokiErrorRed: Color = Color(0xFFFF3B30)

// 浅色：纯白页底、墨色正文、卡片 #F2F2F4、高一阶 #E9E9ED、pill 浅灰紫。
/** 浅色正文墨色（与深色卡片 #1C1C1E 同值，深底浅字 / 浅底深字成对）。 */
val TokiInk: Color = Color(0xFF1C1C1E)
/** 浅色卡片色（深色 TokiCard 的浅色对应）。 */
val TokiCardLight: Color = Color(0xFFF2F2F4)
/** 浅色高一阶表面（深色 TokiSurfaceHigh 的浅色对应）。 */
val TokiSurfaceHighLight: Color = Color(0xFFE9E9ED)
/** 浅色选中 pill：浅灰紫，压在白色玻璃底栏上能分清选中态。 */
val TokiPillLight: Color = Color(0xFFD9D6E2)
/** 浅色次级文本：深色 #8E8E93 在白底上太浅，压深一档。 */
val TokiSecondaryLight: Color = Color(0xFF6E6E73)

/** 底栏选中 pill 色（按当前明暗取）：深色 #54545F / 浅色 #D9D6E2。 */
@Composable
fun tokiPillColor(): Color = if (LocalDarkTheme.current) TokiPill else TokiPillLight

/**
 * Note card tints, in the spirit of Google Keep's paper colors but harmonised with the
 * olive seed. Index 0 is the default (untinted) paper.
 */
data class NoteTint(val light: Color, val dark: Color)

val NoteTints = listOf(
    NoteTint(Color(0xFFF3F4E9), Color(0xFF23261D)),
    NoteTint(Color(0xFFFFF2D1), Color(0xFF3B3220)),
    NoteTint(Color(0xFFE3F1FF), Color(0xFF1E2C3A)),
    NoteTint(Color(0xFFE8E5FF), Color(0xFF2A2740)),
    NoteTint(Color(0xFFFFE4E1), Color(0xFF3B2422)),
    NoteTint(Color(0xFFE9F6E6), Color(0xFF1F2E1D)),
    NoteTint(Color(0xFFFFF0E0), Color(0xFF382A1C)),
    NoteTint(Color(0xFFF0F0EC), Color(0xFF2B2B27)),
)

/** 标签底色：8 个柔和的纸色，跟随深浅色主题，并与当前主色轻微调和。 */
val LabelTints = listOf(
    NoteTint(Color(0xFFDDEFE2), Color(0xFF20342A)),
    NoteTint(Color(0xFFD8E9FA), Color(0xFF1D2D3D)),
    NoteTint(Color(0xFFE8E0FA), Color(0xFF2C2541)),
    NoteTint(Color(0xFFFBE3D6), Color(0xFF3B2920)),
    NoteTint(Color(0xFFFADDE4), Color(0xFF3C232C)),
    NoteTint(Color(0xFFF7EFCF), Color(0xFF36311D)),
    NoteTint(Color(0xFFE3EBD7), Color(0xFF2A3423)),
    NoteTint(Color(0xFFE8E8E4), Color(0xFF2F2F2C)),
)

@Composable
fun labelTint(index: Int): Color {
    val dark = LocalDarkTheme.current
    val base = LabelTints[((index % LabelTints.size) + LabelTints.size) % LabelTints.size]
    val color = if (dark) base.dark else base.light
    return lerp(color, androidx.compose.material3.MaterialTheme.colorScheme.primary, 0.08f)
}

/** 标签描边 / 文字：保留标签色相，同时保证在卡片上的可读性。 */
@Composable
fun labelInk(index: Int): Color {
    val dark = LocalDarkTheme.current
    val base = labelTint(index)
    val onSurface = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    return lerp(base, onSurface, if (dark) 0.62f else 0.34f)
}
