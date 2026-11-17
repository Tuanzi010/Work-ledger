# 记一笔 v1.1.9 HANDOFF

## 版本状态

- 版本：`1.1.9 / versionCode 62`
- APK：`记一笔-v1.1.9.apk`
- APK SHA-256：`2984c16319bc019dad8a20b9d0b76314e8e3b6ce00b2f4ed392b2b6490a46b64`
- 证书 SHA-256：`81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- 构建标识：`e68e20e0`
- 构建时间：`2026-11-12 19:48:32 +08:00`
- APK 大小：9,057,062 bytes
- Room v7，备份 schema 8，CSV 17 列

## 本版结构

- `PayCycleSchedule.kt`：统一周期接口、月度调度器、周薪调度器和内部周薪配置/结果模型
- `Models.kt`：`UserSettings.payCycleSchedule()` 成为周期选择入口，旧函数保留为兼容包装
- `WorkLedgerMath.kt`：周薪日薪/折算时薪、内部周薪计算、计划工作日覆盖和显式调休处理
- `ProfileScreens.kt`：周期预览改为直接调用统一月度调度器
- `PayCycleScheduleTest.kt`：36 个月 × 31 × 31 月度矩阵、24 个月周周期和时区测试
- `WeeklyPayScheduleTest.kt`：内部周薪公式、请假、节假日和自定义调休测试

## 周期约定

1. 月度周期仍按 v1.1.8 规则：起始日或结束日在短月份折叠为月末。
2. 结束日早于起始日时跨月；月末重叠时上一周期提前一天结束。
3. 周薪周期是 `[start, start+6]`，按传入的本地日期解析。
4. 需要绝对时间时显式传入 `Instant + ZoneId`，不依赖机器默认时区。
5. 当前普通设置仍选择月度调度器；周薪 UI 在 v1.2.0 才允许接入。
6. 自定义调休可通过 `scheduledWorkdayOverrides` 覆盖星期规则。

## 质量门

- `testDebugUnitTest`：553 tests / 108 suites，0 failures，0 errors，0 skipped
- `lintDebug`：No issues found
- `assembleDebug` / `assembleRelease`：成功
- `release-verify.ps1`：版本、包名、构建信息、无 `INTERNET` 和 v2 签名通过

## 后续约束

- 冻结线已生效：除阻断缺陷和 v1.2.0 周薪开放所需外，不再加入普通功能
- v1.2.0 必须复用 `PayCycleSchedule`、`WeeklyPayConfig` 和现有收入/结算公式
- 周薪配置需要 DataStore 默认值和备份 schema 9，旧 schema 1–8 必须可恢复
- 周薪不写入 CSV 17 列
- 发布前必须重新执行全量迁移、备份、权限、尺寸矩阵、压力与签名检查