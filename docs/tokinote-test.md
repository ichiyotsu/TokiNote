# TokiNoteTest：文档预览首轮

- 分支：TokiNoteTest，继承原 Test 的 Android 界面。安装名 TokiNoteTest，包名 com.tokinote.test，与正式版并存、数据独立。Windows、iOS 和正式发布不变。
- 设置 → 数据 → 导入，选择 PDF、DOCX 或 DOC。原文件复制进应用私有目录，笔记出现在「导入」分组。原文件最多 100 MiB。
- 打开导入笔记，点文件卡片。PDF 在应用内分页，DOCX 在应用内查看正文并导入为可编辑笔记；原版式、图片和旧版 DOC 可交给系统中的其他文档应用。
- 预览使用本地文件，不上传文档。JSON 备份目前只保留文件引用，不含本地文件；跨设备恢复时保留原件。
- 构建与测试：JAVA_HOME 指向 JDK 21，Android SDK 安装 API 37，执行 ./gradlew testDebugUnitTest assembleDebug。Debug APK 是独立的 TokiNoteTest Preview（com.tokinote.test.preview），可和旧测试版、正式版并存。正式发布不得使用 Debug 签名。
- 验收建议：断网分别导入两页 PDF、含中英文和换行的 DOCX、一个 DOC；重启后检查原件可打开，PDF 翻页返回正常，损坏文件不会生成空笔记，无安装文档应用时不会崩溃。

## GitHub 测试发布

推送 TokiNoteTest 分支触发单元测试与 Debug 构建，APK 放在 GitHub Actions 工件。要正式发布测试包，先配置专用的 TOKINOTE_TEST_KEYSTORE_BASE64、TOKINOTE_TEST_KEYSTORE_PASSWORD、TOKINOTE_TEST_KEY_ALIAS、TOKINOTE_TEST_KEY_PASSWORD，以及公开证书指纹变量 TOKINOTE_TEST_CERT_SHA256；不要复用正式钥匙或临时 Debug 钥匙。确认上一版测试签名兼容后，给该分支已验收的提交打形如 tokinote-test-261202 的标签。流程检查来源分支、版本、包名、展示名和签名，再创建独立 Android prerelease；失败不发布，不改 Latest。本轮测试包不从 App 内更新。
