# 记一笔 v1.1.8 HANDOFF

## 版本状态

- 版本：`1.1.8 / versionCode 61`
- APK：`记一笔-v1.1.8.apk`
- APK SHA-256：`92df23d422ee82ed686a696826a3ca0777e77ca753cb6eea5ccc08ede2e3ed9d`
- certificate SHA-256：`81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- 构建标识：`e68e20e0`
- 构建时间：`2026-11-12 19:13:05 +08:00`
- APK 大小：9,057,062 bytes
- minSdk 26，targetSdk 35，无 `INTERNET`
- Room v7，备份 schema 8，CSV 17 列

## 本次目标

v1.1.8 把高频记录入口提升为系统级静态快捷方式，同时建立可追踪的 JVM/Robolectric 性能基线。当前没有证据表明现有业务缓存或图表实现需要重写，因此本版不做无目标性能优化。

## 实现结构

- `res/xml/shortcuts.xml`：三个静态快捷方式及稳定显式 Intent
- `ShortcutLaunch.kt`：action 到目标、日期偏移和应用锁门控的纯函数
- `MainActivity.kt`：冷/热启动统一 `dispatchLaunch`，等待应用锁并保护当前草稿
- `WorkLedgerViewModel.findDayRecord()`：读取当前月份之外的日期记录
- `ShortcutLaunchTest.kt`：action、跨月日期、门控和资源完整性
- `MainActivitySmokeTest.kt`：快捷方式端到端流程、草稿保护和两张发布截图
- PerformanceBaselineTest.kt：三次采样、中位数、环境信息、100 笔和 24 个月压力夹具
- MainActivitySmokeTest.kt：快捷启动到统计、统计滚动和记录/统计切页 UI 时序样本

## 路由约定

1. 静态快捷方式 action 与通知 extra 分离，旧通知恢复不会误触发快捷方式。
2. “记今天”和“补昨天”始终从设备当前本地日期计算，不从构建时间或当前月份缓存推算。
3. 应用锁配置加载完成且会话解锁后才允许路由。
4. 当前任何记录面板已打开时，快捷方式提示并消费事件，不替换草稿。
5. “看统计”会关闭记录面板并将统计路由重置到首页。
6. 路由成功后消费启动事件，避免旋转或重组重复执行。

## 性能基线约定

- 指标打印在 JUnit XML 的 `PERF_BASELINE` 行，包含版本、SDK、OS、Java、样本和中位数。
- 数据只用于相同主机和相同测试命令的前后趋势，不当作真机帧率或功耗结论。
- 100 笔批量写入是单次建库并写入样本，文档已明确样本数为 1。
- 其余重复计时项默认三次采样取中位数。
- 图表拖动指标是确定性状态计算基线，不测量 Compose 真机绘制帧。

## 测试资产

- `ledger-v118-shortcut-today.png`
- `ledger-v118-shortcut-statistics.png`

## 质量门

- `testDebugUnitTest`：541 tests / 106 suites，0 failures，0 errors，0 skipped
- `lintDebug`：No issues found
- `assembleDebug` / `assembleRelease`：成功
- `release-verify.ps1`：版本、包名、构建信息、无 `INTERNET` 和签名通过
- APK 资源表存在 `xml/shortcuts`，三个快捷方式均启用
- APK Signature Scheme v2：通过

## 后续约束

- 下一版为 `v1.1.9 / 62`：建立 `PayCycleSchedule`， 月度金标和周薪内部矩阵，不开放周薪 UI
- v1.1.9 通过后冻结普通功能，再进入 `v1.2.0 / 63` 周薪正式开放
- 保持 Room v7、备份 schema 8、CSV 17 列和三页导航
- 不向普通用户提前展示未完成周薪入口
- 没有真实设备时只报告 Robolectric、JVM、Lint 和构建结果


