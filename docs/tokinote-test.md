# TokiNoteTest：文档预览首轮

- 分支：TokiNoteTest，继承原 Test 的 Android 界面。安装名 TokiNoteTest，包名 com.tokinote.test.next，与正式版并存、数据独立。Windows、iOS 和正式发布不变。
- 设置 → 数据 → 导入，选择 PDF、DOCX 或 DOC。原文件复制进应用私有目录，笔记出现在「导入」分组。原文件最多 100 MiB。
- 打开导入笔记，点文件卡片。PDF 在应用内分页，DOCX 在应用内查看正文并导入为可编辑笔记；原版式、图片和旧版 DOC 可交给系统中的其他文档应用。
- 预览使用本地文件，不上传文档。JSON 备份目前只保留文件引用，不含本地文件；跨设备恢复时保留原件。
- 构建与测试：JAVA_HOME 指向 JDK 21，Android SDK 安装 API 37，执行 ./gradlew testDebugUnitTest assembleDebug。Debug APK 是独立的 TokiNoteTest Preview（com.tokinote.test.next.preview），可和旧测试版、正式版并存。正式发布不得使用 Debug 签名。
- 验收建议：断网分别导入两页 PDF、含中英文和换行的 DOCX、一个 DOC；重启后检查原件可打开，PDF 翻页返回正常，损坏文件不会生成空笔记，无安装文档应用时不会崩溃。

## GitHub 测试发布

- Android 测试包安装名、GitHub Release 标题均为 `TokiNoteTest`；版本与 Git 标签用 `Test.1`、`Test.2`、`Test.3` 顺序递增。APK 名为 `TokiNoteTest-Test.N.apk`。`versionCode = 261201 + N`，随后按同一规则递增。`Test.1` 作为独立签名线首包，与历史预览并存。已发出的旧标签与正式版版本规则不变。
- 推送 `TokiNoteTest` 只跑单测并生成不可安装的未签名候选包。核对测试和签名后，从该分支确认的提交创建 `publish/TokiNoteTest/Test.N`，或手动打 `Test.N` 标签；流程在 APK 的包名、展示名、版本、测试与签名都通过后发布 GitHub prerelease（不设为 Latest）。使用发布分支时，成功后才创建正式的测试标签。
- 公开测试 APK 必须使用 `Test.1` 建立的独立签名，GitHub Actions 使用 `TOKINOTE_TEST_KEYSTORE_BASE64`、`TOKINOTE_TEST_KEYSTORE_PASSWORD`、`TOKINOTE_TEST_KEY_ALIAS` 和 `TOKINOTE_TEST_KEY_PASSWORD`。配置缺失或不匹配时停止发布，不用正式钥匙或 Debug 钥匙代替。
- 本轮测试包不从 App 内更新。规范见 TokiUI 的发布命名约定；其他应用的测试版本序列独立维护。

## 笔记导航与弹层

- 底栏：笔记、分组、统计、设置；启用专注组件时另有专注。设置是页面，头像只打开「我的」。笔记页切换笔记与相册，保留相册文件夹和照片；分组页可新建、编辑和查看分组。
- 已移除时间排序开关，保留原默认顺序。专注页的总结与设置始终同排，空间不足时文字允许换行。
- 应用弹层参考 TokiMusic 的播放器更多页：底部浮出、两侧与底部留边、圆角和磨砂，交互内容与底部分开。保留原生文件选择器及全屏图片/文档查看器。验收时重点检查窄屏、横屏与大号字下的底栏及浮层可达性。


### 发布约定

测试发布标题与标签均为 `Test.N`，APK 名为 `TokiNoteTest.N.apk`。只写测试版提示，不附更新介绍。
确认新 APK 可下载且哈希与签名均无误后，再删除旧测试 Release（保留 Git 标签和正式发布）。
