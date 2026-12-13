package com.tokinote.app.data

enum class ThemeMode {
    System,
    Light,
    Dark,
}

/** 动态取色之外的几套系统预设配色。 */
enum class ColorPreset {
    Matcha,
    Blue,
    Purple,
    Orange,
}

/** 字体预设。Auto 使用 Material 3 Expressive 的 Google Sans。 */
enum class AppFont {
    Auto,
    Samsung,
    Md3e,
    PingFang,
    Custom,
}

/** 用户导入的自定义字体。 */
data class CustomFont(
    val name: String,
    val path: String,
)

/** 专注计时器的时长设置，默认值与 Tomato 一致（25 / 5 / 15 / 4）。 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val font: AppFont = AppFont.Auto,
    val customFontPath: String = "",
    val customFonts: List<CustomFont> = emptyList(),
    /** SAF 授权的 Google Drive / OneDrive 同步文件夹。 */
    val syncFolderUri: String = "",
    /** Test 包默认关动态取色，先展示固定色板；设置里仍可打开。 */
    val dynamicColor: Boolean = false,
    val amoled: Boolean = false,
    val colorPreset: ColorPreset = ColorPreset.Matcha,
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val sessionsBeforeLongBreak: Int = 4,
    val autoStartNext: Boolean = true,
    /** 列表卡片上是否显示具体时间。 */
    val showTime: Boolean = true,
    /** 减弱动效：关闭页面转场、按压回弹等动画。 */
    val reduceMotion: Boolean = false,
    /** release 或 beta：决定检查更新时拉取的通道。 */
    val updateChannel: String = "release",
    /** 个人资料：头像 emoji、用户 ID、名称、邮箱与相册头像路径。 */
    val userId: String = "tokinote",
    val avatarEmoji: String = "🌿",
    val userName: String = "ichiyo tokisaki",
    val userEmail: String = "ichiyo@tokinote.app",
    val avatarPath: String = "",
    /** 可选的专注组件是否启用；组件未安装时始终视为未启用。 */
    val focusComponentEnabled: Boolean = false,
    /** 内置的相册组件是否启用；启用后相册从侧边栏移到到栏，成为独立页面。 */
    val albumComponentEnabled: Boolean = false,
)

/** 一段已完成的专注记录，用于统计。 */
data class FocusSession(
    val endedAt: Long,
    val minutes: Int,
    val breakMinutes: Int = 0,
)
