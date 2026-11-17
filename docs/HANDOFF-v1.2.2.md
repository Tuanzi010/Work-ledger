# 记一笔 v1.2.2 HANDOFF

## 版本状态

- 版本：`1.2.2 / versionCode 65`
- 包名：`com.workledger.app`
- APK：`记一笔-v1.2.2.apk`
- APK 大小：9,089,830 bytes
- 构建标识：`32f401ae`
- 构建时间：`2026-11-17 21:05:30 +08:00`
- APK SHA-256：`896e1437badbe3c3ab60bfa4376942009d99a9717d46353d121631999331cd38`
- 证书 SHA-256：`81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- Room：v7
- 备份 schema：10
- CSV：17 列

## 本版完成

1. 收入模式新增日薪，首次引导与收入设置均为 4 选 1，四套配置分开保存。
2. 日薪按天固定，不随当月计划工作日变化；折算时薪 = 日薪 × 60 ÷ 标准工时分钟。
3. 加班、休息日出勤、法定节假日、固定加班时薪、带薪请假全部按日薪口径计算。
4. 统计、报表、结算、预测、目标、待处理、提醒、小组件与自定义津贴接入日薪模式。
5. 备份 schema 保持 10，新增可选 `dailySalaryCents`；DataStore 新增 `daily_salary_cents`。
6. 结算来源哈希只在日薪生效时纳入日薪，避免升级后历史结算误标过期。
7. 修复收入设置副标题、我的页摘要、恢复预览与结算哈希四处日薪遗漏。

## 关键代码

- `domain/Models.kt`：`IncomeMode.DAILY`、`UserSettings.dailySalaryCents`、`hasIncomeConfigured`、`payCycleSchedule`
- `domain/WorkLedgerMath.kt`：`dailyDerivedHourlyRateCents()`、`salaryDailyRateCents()` 的 `DAILY` 分支
- `domain/CycleCloseoutEngine.kt`：`dailySignature`，仅在 `incomeMode == DAILY` 时参与指纹
- `data/SettingsRepository.kt`：`daily_salary_cents`、`saveSetup`/`saveIncomeSettings` 新参数
- `data/BackupCodec.kt`：`dailySalaryCents` 写入与 `optInt` 读取
- `data/BackupSafety.kt`：恢复预览比对日薪
- `ui/ProfileScreens.kt`：日薪表单、折算时薪行、模式说明、我的页摘要
- `ui/SetupScreen.kt`：第三步日薪输入与模式说明
- `ui/ImportBackupSheet.kt`：日薪恢复预览文案
- `ui/WorkLedgerViewModel.kt`：`completeSetup` / `saveSettings` / `updateIncomeSettings` 透传日薪

## 算法口径（不可改）

1. 日薪就是用户填的值，不除计划工作日
2. 上满一天（等于 `standardMinutes`）→ 一天日薪
3. 不足一天按 `分钟 ÷ 标准工时` 比例，且不超过一天日薪
4. 加班用折算时薪 × 倍率；固定加班时薪优先
5. 休息日出勤全额按休息日倍率，基本工资为 0
6. 法定节假日倍率覆盖全部分钟
7. 带薪请假按 `日薪 × 请假比例`；无薪请假 0
8. 未记录日期不补发，不做「缺勤扣款」
9. 周期沿用 `payCycleStartDay` / `payCycleEndDay`

## 兼容约束

- Room 保持 v7，不新增迁移。
- 备份 schema 保持 10；`dailySalaryCents` 缺失回退 0。
- schema 1–9、旧 JSON、仅设置备份和加密备份必须继续可恢复。
- CSV 保持 17 列，日薪不写 CSV。
- 三页主导航、本地优先、无账号、无云同步、无 `INTERNET` 不变。
- 日薪只在 `incomeMode == DAILY` 时参与结算来源哈希。

## 质量门

- 全量 `testDebugUnitTest`、`lintDebug`、`assembleDebug`、`assembleRelease` 通过。
- 测试数量：649 条 / 118 个套件，0 失败，0 错误，0 跳过。
- 新增测试：`DailyPayTest` 16 条、`DailyPayResponsiveTest` 3 条、`DailyPayScreenshotTest` 3 条、`SettingsRepositoryTest` +2 条、`BackupCodecTest` +1 条、`CyclePlanningEngineTest` +1 条、`IncomeSettingsScreenTest` +2 条、`SetupScreenTest` +1 条。
- `lintDebug`：No issues found。
- APK 版本、包名、无 `INTERNET` 与 v2 签名通过。

## 已知坑（接手必读）

1. Robolectric 下 Dialog 内文本输入会无限重组（`AppNotIdleException`）。表单测试直接渲染内部 Composable，不要渲染 Dialog 外壳。
2. `SetupScreen` 的 `onComplete` 是位置参数长列表，加字段必须同步改 `SetupScreenTest` 的 lambda 解构。
3. `WorkDay` 的 `regularMinutes` / `overtimeMinutes` 无默认值，构造测试数据必须显式传 `null`。
4. 开发 worktree 必须放在 `work/` 下与 `work-ledger` 同级；Gradle 必须带 `--no-configuration-cache`。

## 未验证与后续

- 当前未连接厂商真机；帧率、功耗、触控采样、通知、生物识别、文件选择器、软键盘和折叠屏铰链仍需真机验收。
- 旧版本 APK、源码 ZIP、截图和校验值不得覆盖。
