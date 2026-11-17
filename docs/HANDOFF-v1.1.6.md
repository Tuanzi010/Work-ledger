# 记一笔 v1.1.6 HANDOFF

## 版本状态

- 版本：`1.1.6 / versionCode 59`
- APK：`记一笔-v1.1.6.apk`
- APK SHA-256：`48584642a0f9ae28946a515ea55cefe56f970e16d2bd32d066da8a93403c24d1`
- certificate SHA-256：`81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- 构建标识：`e68e20e0`
- 构建时间：`2026-11-12 16:47:07 +08:00`
- APK 大小：9,004,670 bytes
- minSdk 26，targetSdk 35，无 `INTERNET`
- Room v7，备份 schema 8，CSV 17 列

## 本次目标

v1.1.6 把收入目标和工时目标从固定的自然月口径，改为用户可选的“自然月 / 当前工资周期”。默认自然月，避免升级后改变旧用户的历史统计结果。

## 实现结构

- `domain/Models.kt`：新增 `GoalPeriodMode`、`GoalRange`、`MonthInsight.goalRange` 和 `UserSettings.goalPeriodMode`
- `domain/WorkLedgerMath.kt`：新增 `buildGoalInsight()`，自然月与工资周期分别走明确的起止范围
- `ui/StatisticsScreen.kt`：目标卡读取 `goalInsight.goalRange`
- `ui/ProfileScreens.kt`：收入设置增加目标周期分段选择
- `data/SettingsRepository.kt`：新增 `goal_period_mode`，缺失时默认自然月
- `data/BackupCodec.kt`：备份写入可选 `goalPeriodMode`，旧备份恢复默认自然月
- `domain/WidgetModels.kt` 和 widget provider：小组件按目标范围计算进度
- `GoalPeriodTest.kt`：12 个月、跨月、闰年、短月和旧值回退测试
- `GoalPeriodScreenshotTest.kt`：工资周期目标选择截图回归

## 口径约定

1. 自然月目标范围为所选月份 1 日到月末。
2. 工资周期目标范围为该月配置的 `payCycleStartDay` 到结束日，可跨到下个月。
3. 目标周期只影响目标进度展示，不改变工资周期收入、结算、自定义津贴或法定节假日规则。
4. 统计页、桌面小组件和目标设置共用 `UserSettings.goalRangeFor()`。
5. 旧版备份没有 `goalPeriodMode` 时一律恢复为 `NATURAL_MONTH`。

## 测试资产

- `GoalPeriodTest`：自然月默认、工资周期跨月、31 日短月、闰年、12 个月矩阵、旧值回退
- `SettingsRepositoryTest`：旧 DataStore 默认自然月、选择工资周期后重启保持
- `BackupCodecTest`：完整和仅设置备份往返、旧 JSON 缺失字段默认值
- `WidgetModelsTest`：工资周期小组件进度与未来日期过滤
- `IncomeSettingsScreenTest`：目标周期选择保存
- `GoalPeriodScreenshotTest`：`ledger-v116-goal-period.png`

## 质量门

- `testDebugUnitTest`：527 tests / 101 suites，0 failures，0 errors，0 skipped
- `lintDebug`：No issues found
- `assembleDebug` / `assembleRelease`：成功
- `release-verify.ps1`：版本、包名、构建信息、无 `INTERNET` 和签名通过
- APK Signature Scheme v2：通过

## 后续约束

- 下一版为 `v1.1.7 / 60`：单工作档案完整导出、默认新建导入、替换安全点。
- 保持 Room v7、备份 schema 8、CSV 17 列和三页导航。
- 不通过删除旧数据或清空 DataStore 来解决兼容问题。
- 没有真实设备时只报告 Robolectric、JVM、Lint 和构建结果。
