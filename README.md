<div align="center">

<img src="docs/readme-hero.gif" alt="TokiNote" width="100%">

<p>
  <a href="https://github.com/ichiyotsu/TokiNote/releases/latest"><img alt="APK 稳定版" src="https://img.shields.io/github/v/release/ichiyotsu/TokiNote?display_name=tag&amp;label=APK&amp;labelColor=555555&amp;color=7461c9&amp;style=flat"></a>
  <a href="https://github.com/ichiyotsu/TokiNote/releases/latest"><img alt="Last update: 2026-11-19" src="https://img.shields.io/badge/Last%20update-2026--11--19-4cbb15?style=flat&amp;labelColor=555555"></a>
  <a href="https://ichiyotsu.github.io/tokipage/software/tokinote/"><img src="https://img.shields.io/badge/Website-TokiPage-3b82f6?labelColor=555555&amp;style=flat" alt="Website: TokiPage"></a>
</p>

</div>

## 特性

- **随手记录**：图文笔记、搜索、置顶、标签与分组，支持归档和回收站。
- **整理相片**：相册分组与图片查看，方便整理和浏览。
- **专注计时**：支持专注、短休息、长休息与正向计时，提供记录和统计。
- **本地优先**：笔记和专注记录保存在设备本地，可导出 JSON 备份。
- **个性化**：支持系统、浅色或深色主题、纯黑与减弱动效。

## 截图

Android 正式版 0.3.9 的实际运行界面（Android 17 / API 37 模拟器，按 Pixel 10 屏幕规格 1080×2424、420 dpi 配置；示例笔记）。

<p align="center"><img src="screenshots/0.3.9/journal.png" width="31%" alt="笔记主页"> <img src="screenshots/0.3.9/editor.png" width="31%" alt="笔记编辑"> <img src="screenshots/0.3.9/settings.png" width="31%" alt="设置"></p>

## 兼容性与使用

- Android 12 及以上。从 [Releases](https://github.com/ichiyotsu/TokiNote/releases/latest) 下载正式 APK；设置 → 组件可启用相册和专注。
- Windows 10 1809 及以上的 x64 设备可下载已有 EXE；iOS / iPadOS 26 及以上有 [0.3.8 未签名版本](https://github.com/ichiyotsu/TokiNote/releases/tag/0.3.8)，需要自行签名。
- 当前优先开发 Android 手机端，其次适配 Android Pad。

## 开发与许可

Android 基于 Kotlin 与 Jetpack Compose，使用 JDK 17 和 Android SDK 37（0.3.9）。

```bash
cd android
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

Windows 工程位于 `windows/`，iOS 工程位于 `ios/`。项目遵循 [GNU GPL v3](LICENSE)。

次版本更新（如 0.1.x → 0.2.0）时复核本页和正式版截图；补丁、Beta 与 Test 的变更见 Releases。
