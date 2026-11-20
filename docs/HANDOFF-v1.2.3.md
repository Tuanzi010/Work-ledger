# 记一笔 v1.2.3 HANDOFF

## 版本状态

- 版本：`1.2.3 / versionCode 66`
- 包名：`com.workledger.app`
- APK：`记一笔-v1.2.3.apk`
- APK 大小：9,089,830 bytes
- 构建标识：`d7ec89bd`
- 构建时间：`2026-11-18 03:31:14 +08:00`
- APK SHA-256：`d87bbe3a1ed3862cb726428026c0ac0d096dd3b743d09bbd221d2da0ad467f27`
- 源码 ZIP：59,088,349 bytes，SHA-256 `c879990812fd1307ae0d320f53761a3ab3fa46cfc19a140d3d99a644f69793c1`
- 源码 ZIP 不含 `browser/`（内含浏览器 profile 与 cookie，属本机私有数据）
- 证书 SHA-256：`81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- Room：v7
- 备份 schema：10
- CSV：17 列

## 本版完成

1. 统计页周薪口径分层：顶栏写本周范围 + 本月周期数，月份卡片只写周期数，消除重复文案。
2. 结算卡在周薪下带出完整 7 天范围，跨年周带年份；其它模式文案不变。
3. 目标卡副标题在周薪 + 自然月改为「自然月 · N 个计划日 · Xh」，单行不截断。
4. 目标卡补一行解释「本月口径含跨月周分摊，与上方本周金额不同」，仅周薪 + 自然月出现。
5. 收入设置五处单位后缀随模式切换，周薪为「/ 周」「小时 / 周」，副标题点明按周计算。
6. 结算页顶栏与一次性收入周期选择器增加周序号。
7. 报表月度对比与导出文本 / 长图在周薪下标注「含跨月周分摊」。
8. 报表月汇总改为与总计同口径：含津贴、全勤奖、餐补、交通、自定义津贴与扣款；一次性收入按周期起始日归属月份。
9. 修改周期边界且已有历史结算时，保存前弹出「周期会重新划分」确认；首次配置不打扰。
10. 新增 `PayCycleCopy` 统一周期文案；新增 `buildCycleInsight` 统一周期选取；删除 `buildInsight` / `buildGoalInsight` 死代码。
11. 加固日编辑面板展开 / 收起断言，消除全量跑偶发超时。

## 关键代码

- `ui/PayCycleCopy.kt`：周期文案唯一出口（`shortRange` / `expectedPayLabel` / `statisticsLabel` / `monthSwitcherLabel` / `goalSubtitle` / `prorationTag` / `cycleTitle` / 单位后缀与副标题）
- `ui/StatisticsScreen.kt`：`statisticsCycleLabel`、`statisticsMonthSwitcherLabel`、`TargetCard`
- `ui/CycleSummaryCard.kt`：headline 用 `PayCycleCopy.expectedPayLabel`
- `domain/PayCycleSchedule.kt`：`weeklyCycleIndex`、`weeklyCycleCountInYear`
- `domain/WorkLedgerMath.kt`：`buildCycleInsight`（周期选取唯一入口）
- `domain/ReportModels.kt`：`buildMonthlyRows` 含周期级津贴与扣款，`prorateByDays` 分摊
- `ui/ProfileScreens.kt`：`IncomeSettingsScreen` 的 `hasHistoricalCloseouts` 与周期变更弹窗
- `ui/ReportScreen.kt`：`ReportMonthlyCard` 分摊标注与 `report_monthly_card` 测试标签

## 测试

- 新增 `ui/PayCycleCopyTest`：文案分支、单行宽度、顶栏与月份卡片不重复
- 新增 `domain/WeeklyProrationTest`：跨月周分摊金额
- 新增 `domain/WeeklyCycleIndexTest`：连续性、跨年、闰年、周日 / 周一起始
- 新增 `ui/IncomeCycleChangeDialogTest`：有 / 无历史、取消不保存、确认保存、未改动不弹窗
- 改写 `GoalPeriodTest` 两条用例，把「周薪用锚点、不用月首」固化为断言
- 改写 `IncomeSettingsTest` / `IncomeAuditTest` / `WorkLedgerMathTest` 8 处旧入口
- 新增 `ui/WeeklyPayV123ScreenshotTest`、`ui/WeeklyPayV123NarrowScreenshotTest`：7 张截图
- 增补 `ReportModelsTest`：四种模式「月汇总之和 ≈ 总计」、一次性收入归属月份

## 下一版本建议

- 版本继续递增到 `1.2.4 / 67`，只修阻断缺陷
- 结算回溯周期上限按既定安排仍暂缓；若要开做，先确认周薪 12 周 / 其它 6 周期的口径
- 厂商真机验收仍是最大缺口：通知、生物识别、文件选择器、软键盘、横竖屏、折叠屏
- 报表口径自本版起变更，如用户反馈与旧导出的差异，先确认是否为津贴补计而非计算错误

## 发布前检查

- `testDebugUnitTest lintDebug assembleDebug assembleRelease` 全绿
- APK 无 `INTERNET`，v2 签名通过，证书 SHA-256 与项目签名一致
- 发布正文只含「新增与调整」「修复」两节，不带图片与外链
- 产物：`outputs/v1.2.3/`（APK、源码 ZIP、SHA-256、截图）
