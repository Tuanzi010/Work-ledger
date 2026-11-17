# 记一笔 v1.1.7 HANDOFF

## 版本状态

- 版本：`1.1.7 / versionCode 60`
- APK：`记一笔-v1.1.7.apk`
- APK SHA-256：`9791dcdbf9c74b0a54615aac0e986942c0fafe97306f810a12c2e224137f3228`
- certificate SHA-256：`81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- 构建标识：`e68e20e0`
- 构建时间：`2026-11-12 18:15:15 +08:00`
- APK 大小：9,037,438 bytes
- minSdk 26，targetSdk 35，无 `INTERNET`
- Room v7，备份 schema 8，CSV 17 列

## 本次目标

v1.1.7 增加单个工作档案的独立迁移能力。用户不需要为了迁移一份工作而导出整个应用；导入默认创建新档案，只有明确选择替换当前工作时才进入安全点保护流程。

## 实现结构

- `data/ProfileArchive.kt`：版本化单档案模型、嵌套备份编码、完整性元数据和 SHA-256 校验
- `data/ProfileArchiveRepository.kt`：按档案过滤快照、导入新档案、替换当前档案、重映射跨表引用和冲突合并
- `ui/WorkLedgerViewModel.kt`：导出准备、导入预览、确认写入、撤销和错误事件
- `ui/ProfileScreens.kt`：工作档案页导出/导入入口、模式选择 Sheet 和安全点说明
- `MainActivity.kt`：单档案文件打开/保存选择器、大小错误、返回栈和 Snackbar 撤销
- `ProfileArchiveCodecTest.kt`：包格式、校验、损坏文件、边界和安全字段
- `ProfileArchiveRepositoryTest.kt`：档案隔离、新 ID 重映射、替换、冲突合并和幂等
- `ProfileArchiveImportSheetTest.kt`：Material/Miuix 下模式切换和确认点击
- `ProfileArchiveScreenshotTest.kt`：底部面板真实 Dialog 窗口截图

## 数据与安全约定

1. 单档案只包含当前 `profileId` 的业务数据；不包含其他档案或全应用设置。
2. 包格式 schema 为 1，外层包含格式标识、版本、导出时间、档案概要、完整性和 payload SHA-256。
3. payload 复用 `BackupCodec`，因此继续兼容备份 schema 1–8 的字段默认值和校验规则。
4. 导入新建模式为每个实体生成新的档案 ID，并同步重映射模板、日历覆盖、节假日、津贴和结算。
5. 替换模式只清理目标档案，写入前创建完整私有安全点；失败不会删除原数据。
6. 日历与节假日采用非覆盖合并，冲突项保留本机设置；重复导入是幂等的。
7. 不导出 PIN、图案、恢复码、生物识别、最近任务保护或任何密钥材料。

## 测试资产

- `ProfileArchiveCodecTest`：单档案 JSON、完整性、损坏、schema、安全字段和兼容读取
- `ProfileArchiveRepositoryTest`：隔离、重映射、名称冲突、替换安全、日历/节假日合并
- `ProfileArchiveImportSheetTest`：Material 与 Miuix 两种主题模式交互
- `ProfileArchiveScreenshotTest`：`ledger-v117-profile-archive.png` 和 `ledger-v117-profile-archive-miuix.png`

## 质量门

- `testDebugUnitTest`：537 tests / 105 suites，0 failures，0 errors，0 skipped
- `lintDebug`：No issues found
- `assembleDebug` / `assembleRelease`：成功
- `release-verify.ps1`：版本、包名、构建信息、无 `INTERNET` 和签名通过
- APK Signature Scheme v2：通过

## 后续约束

- 下一版为 `v1.1.8 / 61`：三个静态快捷方式、锁屏/草稿保护、性能基线与压力回归。
- 保持 Room v7、备份 schema 8、CSV 17 列和三页导航。
- 不通过删除旧数据或清空 DataStore 来解决兼容问题。
- 没有真实设备时只报告 Robolectric、JVM、Lint 和构建结果。
