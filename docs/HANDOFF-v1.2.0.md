# 记一笔 v1.2.0 HANDOFF

## 版本状态

- 版本：`1.2.0 / versionCode 63`
- 包名：`com.workledger.app`
- APK：`记一笔-v1.2.0.apk`
- APK 大小：9,073,446 bytes
- APK SHA-256：`5373c736858ee0eecac914108bf7240d973f89c90d69386f96cb18cf6d9ea0d0`

- 源码 ZIP：位于交付目录；SHA-256 见 `记一笔-v1.2.0-校验值.txt`
- 证书 SHA-256：`81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- 构建标识：`e68e20e0`
- 构建时间：`2026-11-14 21:37:35 +08:00`
- Room：v7
- 备份 schema：9
- CSV：17 列

## 本版完成

1. 正式开放周薪模式，首次引导与收入设置均可选择时薪、月薪或周薪。
2. 周薪配置包含税前周薪、周起始日、计划工作日和折算时薪；三种收入配置独立保存。
3. 周薪周期固定 7 个自然日，支持任意周起始日，跨月跨年连续滚动。
4. 主页、统计、报表、结算、预测、待处理、目标、收入调整、提醒、小组件和备份接入周薪周期。
5. 备份 schema 升至 9，新增周薪字段和结算收入模式，保留 schema 1–8 兼容。
6. 修复周薪恢复预览重复“周”字、小组件仍按周一取本周、自然月报表跨周重复或漏算等边界问题。
7. 新增周薪统计、报表、结算、Miuix 设置对照与窄屏/大字体回归截图。

## 关键代码

- `domain/PayCycleSchedule.kt`：`PayCycleSchedule`、`MonthlyPayCycleSchedule`、`WeeklyPayCycleSchedule`
- `domain/Models.kt`：`IncomeMode.WEEKLY`、`UserSettings.weeklySalaryCents`、`weekStartsOn`
- `domain/WorkLedgerMath.kt`：周薪日薪/时薪、周期收入、自然月拆分与报表日收入
- `domain/CycleCloseoutEngine.kt`：周薪结算冻结与期后失效
- `data/SettingsRepository.kt`：`weekly_salary_cents`、`week_starts_on`
- `data/BackupCodec.kt`：schema 9、周薪字段与结算 `incomeMode`
- `ui/IncomeSettingsScreen.kt` / `ProfileScreens.kt`：周薪设置与周期预览
- `ui/StatisticsScreen.kt` / `ReportScreen.kt`：周薪周期标签、报表与目标
- `ui/WorkLedgerViewModel.kt`：周薪周期洞察、结算快照与页面状态
- `widget/WorkLedgerWidgetProvider.kt`：按用户周起始日读取当前周期

## 兼容约束

- Room 保持 v7，不新增迁移。
- DataStore 新键缺失时默认 `weeklySalaryCents = 0`、`weekStartsOn = MONDAY`。
- 备份 schema 1–8、旧 JSON、仅设置备份和加密备份必须继续可恢复。
- 旧结算 `incomeMode` 可为空，不得导致读取失败。
- CSV 保持 17 列，不写周薪配置。
- 三页主导航、本地优先、无账号、无云同步、无 `INTERNET` 不变。

## 质量门

- 全量 `testDebugUnitTest`、`lintDebug`、`assembleDebug` 通过。
- 最新测试数量：581 条 / 110 个套件，0 失败，0 错误，0 跳过。
- `lintDebug`：No issues found。
- `assembleRelease`、`release-verify.ps1` 通过。
- APK 版本、包名、无 `INTERNET` 与 v2 签名通过。

## 未验证与后续

- 当前未连接厂商真机；帧率、功耗、触控采样、通知、生物识别、文件选择器、软键盘和折叠屏铰链仍需真机验收。
- 下一版本只在出现阻断缺陷时修复；新功能需另立路线图，不改变 v1.2.0 的数据与备份契约。
- 旧版本 APK、源码 ZIP、截图和校验值不得覆盖。