# 记一笔 v1.1.3 HANDOFF

## 版本状态

- 版本：`1.1.3 / versionCode 56`
- APK：`记一笔-v1.1.3.apk`
- APK SHA-256：`61ec2fde631b97591c3778ecaf9b7a96c4d165cb51587ec7d7dbf90ae2bfc69f`
- certificate SHA-256：`81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- 构建标识：`e68e20e0`
- 构建时间：`2026-11-11 22:26:45 +08:00`
- minSdk 26，targetSdk 35，无 `INTERNET`
- Room v7，备份 schema 8，CSV 17 列

## 本次目标

v1.1.3 增加用户可配置的法定节假日工资，并确保该规则从设置进入所有收入口径。日期选择严格限定今年已公布安排，历史年份只保留、不混入当前编辑。

1. 用户可为法定节日分组或单日选择日期。
2. 节假日倍率由用户设置，范围为 `1.00–10.00×`。
3. 调休上班覆盖节假日规则，其他加班规则保持原有优先级。
4. 所有收入、预测、结算和报表使用同一倍率字典。
5. 当前年份编辑与历史年份保留分离，避免跨年误删。

## 数据模型

`HolidayPaySettings` 位于 `domain/Models.kt`：

- `enabled`：默认 `false`
- `multiplierBp`：默认 `300`，即 `3.00×`
- `dates`：用户明确选择的日期集合
- 允许倍率：`100–1000` basis points
- 最多日期：`750`

`effectiveMultiplier()` 只在开关开启、日期命中且未被“调休上班”覆盖时返回倍率。节假日只影响命中日期的上班记录，不改变其他日期的基础收入。

## 计算优先级

单个上班日期的收入判断顺序为：

1. 自定义日历明确标记“调休上班/补班”
2. 用户选择的法定节假日日期
3. 工作日固定加班时薪或工作日加班倍率
4. 休息日固定加班时薪或休息日加班倍率

`holidayPayMultipliers()` 是 ViewModel 暴露的统一映射，计算入口通过同一映射读取倍率，避免各页面自行判断造成结果漂移。

## 年份范围

- `HolidayPaySection` 使用页面 `today.year` 作为当前编辑年份。
- 日期弹窗只读取 `HolidayCatalog` 中当前年份已确认的节日。
- 跨年节日按 `max(start, 1月1日)` 和 `min(end, 12月31日)` 裁剪。
- 2027 等待公布节点不会出现在 2026 的选择范围。
- 已保存的其他年份日期保留在集合中，但不在今年弹窗显示。
- “清空”只移除当前年份日期。
- 计数显示为“今年 X 天 · 累计 Y / 750 天”。

## 备份与设置

- `BackupCodec.SCHEMA_VERSION` 为 8。
- `SUPPORTED_SCHEMA_VERSIONS` 为 1–8。
- 新备份写入 `holidayPay.enabled`、`multiplierBp` 和日期列表。
- schema 1–7、旧 JSON 或缺少 `holidayPay` 的对象读取为默认关闭设置。
- DataStore 新增节假日键，现有键不重命名、不迁移。
- CSV 不变，仍为 17 列。

## 关键文件

| 文件 | 作用 |
| --- | --- |
| `domain/Models.kt` | `HolidayPaySettings` 与优先级判断 |
| `domain/WorkLedgerMath.kt` | 工时、收入和预测统一倍率计算 |
| `domain/ReportModels.kt` | 月度、年度和区间报表倍率传递 |
| `domain/ReportExport.kt` | 月历覆盖与节假日映射导出 |
| `domain/CycleCloseoutEngine.kt` | 结算检查、来源指纹和预测上下文 |
| `ui/HolidayPaySection.kt` | 开关、倍率、今年日期选择和计数 |
| `ui/ProfileScreens.kt` | 收入设置页面接线与保存校验 |
| `ui/LedgerScreen.kt` | 记时页预览 |
| `ui/DayDetailSheet.kt` | 单日详情收入口径 |
| `ui/ReportScreen.kt` | 统计报表统一映射 |
| `data/BackupCodec.kt` | schema 8 读写和旧数据兼容 |
| `data/SettingsRepository.kt` | DataStore 读写与规范化 |

## 测试资产

- `HolidayPayTest`：倍率边界、日期命中、调休覆盖和跨年日期作用域
- `IncomeSettingsTest` / `IncomeAuditTest`：收入优先级和金额口径
- `IncomeSettingsScreenTest`：整组选择、逐日选择、今年过滤、跨年保留、清空边界、750 天上限和窄屏触控
- `ReportModelsTest`：年度与区间报表使用自定义日历和节假日倍率
- `MiuixOffOnScreenshotTest`：节假日设置和日期弹窗的 Miuix 开/关截图
- `BackupCodecTest`：schema 8 往返、schema 7 缺字段默认值和旧格式兼容

## 质量门

- `testDebugUnitTest`：480 tests / 93 suites，0 failures，0 errors，0 skipped
- `lintDebug`：No issues found
- `assembleDebug` / `assembleRelease`：成功
- Release APK：1.1.3 / 56，APK Signature Scheme v2 通过，无 `INTERNET`
- `tools/release-verify.ps1`：版本、包名、构建信息、权限和签名通过

## 后续约束

- 继续保留三页主导航、本地优先、无账号、无云同步和无 `INTERNET`。
- 未经明确需求不要改动 Room v7、备份 schema 8 和 CSV 17 列。
- 节假日日期应继续由用户明确选择，不把官方放假区间自动推断为三倍工资日期。
- 当前年份规则不应删除历史年份选择；跨年扩展需要新增专门界面和迁移说明。
- 不能宣称未连接真机时的帧率、功耗、触控采样、通知、文件选择器、生物识别或输入法遮挡已经验收。
- 每次发布继续执行 `testDebugUnitTest lintDebug assembleDebug`、`assembleRelease` 和 `tools/release-verify.ps1`。
