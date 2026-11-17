# 记一笔 v1.1.2 HANDOFF

## 版本状态

- 版本：`1.1.2 / versionCode 55`
- APK：`记一笔-v1.1.2.apk`
- APK SHA-256：`24b27ed37d2cd858592bb2985e6555db6b5f27ba965cc8d7c8cf052961da61ab`
- certificate SHA-256：`81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- 构建标识：`e68e20e0`
- 构建时间：`2026-11-09 00:07:38 +08:00`
- minSdk 26，targetSdk 35，无 `INTERNET`

## 本次目标

v1.1.2 把“待处理列表”和“结算检查”从提示界面推进到可直接完成的行动界面，同时补上可核对的构建身份和 8 状态主题矩阵。

1. 日历冲突可以在当前上下文直接按调休上班、休息或改记录处理。
2. 漏记日期可以批量确认无出勤，并在误操作后安全撤销。
3. 结算检查按阻断与提示分组和筛选。
4. 关于与隐私可以确认并复制完整构建身份；关于此项目只保留简洁版本号。

## 待处理项与批量操作

- `PendingResolution` 新增 `MAKEUP_WORK / MARK_REST / EDIT_RECORD`。
- `PendingItemEngine` 只对当前周期内的日历冲突生成直接解决动作。
- `PendingItemsSheet` 为冲突项展示操作按钮，并在写入前显示影响说明。
- `MainActivity.resolvePendingItem()` 负责关闭 Sheet、写入日历覆盖或打开编辑器。
- `NoAttendanceBatch` 只创建缺失的 `REST` 记录，最多 62 天，跳过已有、未来和周期外日期。
- `WorkLedgerViewModel.confirmNoAttendance()` 通过 `saveAll()` 事务写入。
- `undoNoAttendance()` 使用 `deleteIfUnchanged()`，避免删除用户随后修改过的记录。
- 完成和撤销结果通过 Snackbar 反馈，分别为成功和冲突提供不同文案。

## 结算检查分组

- `CloseoutCheckFilter` 提供 `ALL / BLOCKERS / ATTENTION`。
- 阻断项与普通提示使用独立分组标题、计数和标签。
- 筛选状态只保留在当前页面，不写入 DataStore，也不改变结算数据。
- 原有单条处理、结算确认和关闭流程保持不变。

## 构建身份

- `app/build.gradle.kts` 注入 `BUILD_TIMESTAMP_UTC` 与 `BUILD_COMMIT_SHORT`。
- `BuildIdentity` 提供 `versionLabel`，并保留 compact、detail 和 copy 文本供关于与隐私及发布验收使用。
- 关于与隐私显示完整构建身份并支持点击复制，便于用户报告“安装后仍像旧版本”的问题。
- 关于此项目只读取 `versionLabel`，不展示 versionCode、构建类型、短提交、时间，也不提供复制入口。
- `tools/release-verify.ps1` 对源码版本、APK 版本、包名、`INTERNET`、构建信息和签名做单一入口验收。

## 主题矩阵

- `ThemeStateMatrixTest` 固定执行 8 种组合：浅色/深色 × 莫奈开/关 × Miuix 开/关。
- 每种组合断言 `settings_search_field` 与 `settings_hero` 不重叠，并输出对应截图。
- 现有 `MiuixOffOnScreenshotTest`、`MiuixMainScreenshotTest`、`DarkThemeScreenshotTest` 继续覆盖收入、周期、提醒、备份、弹窗、三主页和深色关于页。
- 矩阵截图归档到 `docs/github/theme-matrix-v1.1.2/`。

## 关键文件

| 文件 | 作用 |
| --- | --- |
| `domain/CyclePlanningModels.kt` | 待处理动作和解决方式 |
| `domain/PendingItemEngine.kt` | 生成冲突动作 |
| `domain/NoAttendanceBatch.kt` | 批量无出勤记录构造 |
| `ui/PendingItemsSheet.kt` | 冲突操作与批量选择界面 |
| `ui/CycleCloseoutScreen.kt` | 阻断/提示分组和筛选 |
| `ui/BuildIdentity.kt` | 简洁版本号、完整构建信息与复制能力 |
| `ui/ProfileScreens.kt` | 关于与隐私构建身份 |
| `ui/ProjectAboutScreen.kt` | 关于此项目简洁版本展示 |
| `tools/release-verify.ps1` | APK 发布前统一验收 |
| `ui/ThemeStateMatrixTest.kt` | 8 状态主题和布局回归 |

## 测试资产

- `CyclePlanningEngineTest`：冲突动作、周期边界和待处理项行为。
- `NoAttendanceBatchTest`：批量记录过滤、去重、状态和备注。
- `WorkDayRepositoryTest`：批量写入、`deleteIfUnchanged()` 和身份保护。
- `PlanningUiRegressionTest`：冲突动作、批量选择、结算筛选和空状态。
- `ProjectAboutScreenTest`：关于此项目仅显示简洁版本号，并确认复制入口与完整构建元数据不存在。
- `ThemeStateMatrixTest`：8 状态截图和搜索框/主卡片重叠断言。

## 质量门

- `testDebugUnitTest`：456 tests / 92 suites，0 failures，0 errors，0 skipped
- `lintDebug`：No issues found
- `assembleDebug` / `assembleRelease`：成功
- Release APK：1.1.2 / 55，签名通过，无 `INTERNET`

## 后续约束

- 继续保留三页主导航、本地优先、无账号、无云同步和无 `INTERNET`。
- Room v7、备份 schema 7 和 CSV 17 列未经明确需求不要改动。
- 不能宣称未连接真机时的帧率、功耗、触控采样、通知、文件选择器、生物识别或输入法遮挡已经验收。
- 发布新版本前继续完整执行 `testDebugUnitTest lintDebug assembleDebug assembleRelease`，并运行 `tools/release-verify.ps1`。

## 下一步

1. v1.2.0 优先实现休息日已有记录的一键归类、结算前摘要和更细的分组处理。
2. 如引入部分到账，必须先设计支付记录模型并执行 Room v8 / 备份 schema 8 迁移，不塞进备注字段。
3. 真机验收仍是最大缺口，需要在厂商设备上验证系统栏、通知、生物识别、文件选择器和软键盘。
