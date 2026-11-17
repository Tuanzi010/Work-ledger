# 记一笔 v1.2.1 HANDOFF

## 版本状态

- 版本：`1.2.1 / versionCode 64`
- 包名：`com.workledger.app`
- APK：`记一笔-v1.2.1.apk`
- APK 大小：9,089,914 bytes
- APK SHA-256：`607dc49ad8fa3174b33533559540629ffbf05d69200d54bcd2c6bb50c154188b`

- 源码 ZIP：位于交付目录；SHA-256 见 `记一笔-v1.2.1-校验值.txt`
- 证书 SHA-256：`81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- 构建标识：`9935233f`
- 构建时间：`2026-11-17 20:05:52 +08:00`
- Room：v7
- 备份 schema：10
- CSV：17 列

## 本版完成

1. 自定义津贴与扣款新增「指定日期」计入方式，按「金额 × 命中天数」逐日计入。
2. 指定日期支持「每月重复」，按「几号」匹配，小月缺日不收敛。
3. 新增多选月历弹窗，按工资周期渲染真实日期，跨月分组、实时金额预览、一键清空。
4. 指定日期遵循「到达才计入」，未来日期进入待到账，统计页新增「待到账」卡片。
5. 计入方式改为 2×2 网格，未选中态补细描边，日期规则副标题与结算明细文案统一。
6. 备份 schema 升至 10，新增可选 `dates`、`repeatMonthly`，保留 schema 1–9 兼容。
7. 未知计入方式在恢复时降级跳过单条规则，不整包失败。

## 关键代码

- `domain/Models.kt`：`CustomIncomeCadence.DATE_LIST`、`CustomIncomeRule.dates/repeatMonthly`、`CustomIncomeAmount.matchedDays/pendingDays/pendingAmountCents`
- `domain/WorkLedgerMath.kt`：`DateListRuleMatch`、`dateListRuleMatch()`、`customIncomeRuleAmount(asOf)`、`calculateIncomeForSettings(asOf)`、周薪分段合并
- `domain/CycleForecastEngine.kt` / `CycleCloseoutEngine.kt` / `ReportModels.kt`：`asOf` 透传（预测用 `cycle.end`，结算用 `null`）
- `ui/LedgerDateMultiPickerDialog.kt`：多选月历弹窗
- `ui/ProfileScreens.kt`：`CustomIncomeRuleDialog` / `CustomIncomeRuleForm` / `DateListRuleSection` / `CustomIncomeRuleRow`
- `ui/StatisticsScreen.kt`：`CustomIncomePendingCard`
- `ui/WorkLedgerViewModel.kt`：`InsightCacheKey` 增加 `today`，跨天必须失效
- `data/BackupCodec.kt`：schema 10、`dates`、`repeatMonthly`、`enumOrNull()`

## 九条实现基准（不可改）

1. 金额 = 每天一份（金额 × 命中天数）
2. 不检查出勤
3. 补贴与扣款完全对称
4. 到达才计入（`date <= asOf`）；`asOf = null` 全部计入
5. 周期归属用 `cycle.contains(date)`
6. `repeatMonthly` 默认关，开则按「几号」每月重复
7. 小月缺日不收敛（选 31 号在 2 月不生效）
8. 周期变更不删数据，显示「N 天不在本周期」
9. 修改规则重算未结算金额，已结算快照冻结

## 兼容约束

- Room 保持 v7，不新增迁移。
- 备份 schema 1–9、旧 JSON、仅设置备份和加密备份必须继续可恢复。
- 未知 `cadence` 走 `enumOrNull()` 跳过单条规则，不整包失败。
- CSV 保持 17 列，日期规则不写 CSV。
- DataStore 不新增键，规则整包存 `custom_income_rules`。
- 三页主导航、本地优先、无账号、无云同步、无 `INTERNET` 不变。
- `asOf` 默认 `null` 是刻意设计：不传的调用方行为与 1.2.0 完全一致。

## 质量门

- 全量 `testDebugUnitTest`、`lintDebug`、`assembleDebug`、`assembleRelease` 通过。
- 测试数量：620 条 / 115 个套件，0 失败，0 错误，0 跳过。
- 新增测试：`DateListSubsidyTest` 17 条、`DateMultiPickerTest` 6 条、`DateListRuleSettingsTest` 5 条、`DateListSettlementTest` 5 条、`BackupCodecTest` +3 条、`DateListScreenshotTest` 3 条。
- `lintDebug`：No issues found。
- APK 版本、包名、无 `INTERNET` 与 v2 签名通过。

## 已知坑（接手必读）

1. Robolectric 下 Dialog 内文本输入会无限重组（`AppNotIdleException`）。表单测试必须直接渲染 `CustomIncomeRuleForm`，不要渲染 `CustomIncomeRuleDialog`。
2. `apply_patch` 对超长新增文件会失败，用 PowerShell here-string `Set-Content -Encoding UTF8`。
3. 开发 worktree 必须放在 `work/` 下与 `work-ledger` 同级，`app/build.gradle.kts` 依赖 `rootProject.file("../toolchain/robolectric")`。
4. Gradle 必须带 `--no-configuration-cache`，否则部分任务会读到过期缓存。

## 未验证与后续

- 当前未连接厂商真机；帧率、功耗、触控采样、通知、生物识别、文件选择器、软键盘和折叠屏铰链仍需真机验收。
- 下一版本 `1.2.2 / 65` 为日薪模式：`IncomeMode` 涉及 40 个文件、239 处引用，按 `docs/plans/2026-11-17-v1.2.1-v1.2.2-date-subsidy-daily-pay.md` 第 12 节单独实施。
- 旧版本 APK、源码 ZIP、截图和校验值不得覆盖。
