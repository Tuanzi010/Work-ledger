# 记一笔 v1.2.4 HANDOFF

## 版本状态

- 版本：`1.2.4 / versionCode 67`
- 包名：`com.workledger.app`
- APK：`Work-ledger-v1.2.4.apk`
- APK 大小：9,106,214 bytes
- 构建时间：`2026-11-25 22:37:52 +08:00`
- APK SHA-256：`d7112ff26d990fc6f356f0c2f38e68542bad9d61b71c44936b3c59441d1260de`
- 证书 SHA-256：`81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- Room：v7
- 备份 schema：10
- CSV：17 列

## 本版完成

1. `RotationPlan` 新增 `workdays` 字段，默认周一至周五，由 `UserSettings.workdays` 注入。
2. `slotFor()` 改为按工作日序号取模：非工作日直接返回 `null`，不再消耗班次。
3. `preview()` / `upcomingPreview()` 返回类型改为 `List<Pair<LocalDate, RotationSlot?>>`，保留周末格子但 slot 为 `null`。
4. 新增 `effectiveStart()`：起点落在休息日时顺延到下一个工作日。
5. 新增 `calendarDaysPerCycle()`：把「N 个工作日」折算成自然日跨度，用于「约 M 天」。
6. 轮班页说明卡按实际工作日生成「轮班只在周一至周五推进，周末与休息日不占班次」。
7. 周期顺序标题由「每 N 天循环」改为「每 N 个工作日 · 约 M 天」。
8. 起点行在起点为休息日时提示「周六 不是工作日 · 实际从 11月2日 起算」。
9. 未来 14 天预览把周末渲染成 `·` 浅色占位，与「休」「假」明确区分。
10. 我的页轮班入口副标题改为「每 N 个工作日循环 · 周末不占位」。

## 关键代码

- `domain/SchedulingModels.kt`：`RotationPlan.workdays`、`slotFor`、`effectiveStart`、`calendarDaysPerCycle`、`workdayIndex`、`countWorkdays`、`DEFAULT_WORKDAYS`、`fromSettings` 传入 `settings.workdays`
- `ui/ShiftPlanningScreens.kt`：`RotationPlanScreen(workdays = ...)`、`RotationPreviewGrid` 支持 `null` slot、`rotationWorkdayExplanation`
- `MainActivity.kt`：`ProfileRoute.ROTATION` 传入 `state.settings.workdays`
- `ui/ProfileScreens.kt`：轮班入口副标题

## 测试

- `domain/SchedulingModelsTest`：5 条轮班用例，覆盖跳周末、5 白 5 夜两周对齐、起点在休息日、预览含空 slot、起点在未来
- `domain/CyclePlanningEngineTest`：新增 `rotationPlan_onlyAdvancesOnConfiguredWorkdays`
- `MainActivitySmokeTest`：轮班入口副标题断言、金额与工时断言随工作日推进更新
- 全量：703 条 / 124 个套件，0 失败

## 语义边界（重要）

- 轮班仍只是**计划提示**：只在日历页浅色预览与补记提醒里出现，不写历史工时。
- 轮班休息日若实际出勤，加班倍率仍由「日历与节假日」的设置决定，本版没有把轮班休息日纳入 `incomeWorkdayOverrides`。
  这是一次刻意回退：把轮班休息日当休息日加班会把 150% 改成 200%，属于金额语义变更，需用户明确同意后再做。

## 下一版本建议

- 轮班休息日上班是否按休息日加班计（涉及金额，需用户拍板）
- 轮班周期支持按周（周一白、周二夜…）而非按工作日序号
- 轮班与自定义日历冲突时提供一键对齐
- 轮班页支持「按周预览」视图
- 厂商真机验收：通知、生物识别、文件选择器、软键盘、横竖屏、折叠屏

## 发布前检查

- `testDebugUnitTest lintDebug assembleDebug assembleRelease` 全绿
- APK 无 `INTERNET`，v2 签名通过，证书 SHA-256 与项目签名一致
- 发布正文只含「新增与调整」「修复」两节，不带图片与外链
- 产物：`outputs/v1.2.4/`（APK、源码 ZIP、SHA-256、截图）

