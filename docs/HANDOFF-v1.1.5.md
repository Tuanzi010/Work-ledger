# 记一笔 v1.1.5 HANDOFF

## 版本状态

- 版本：`1.1.5 / versionCode 58`
- APK：`记一笔-v1.1.5.apk`
- APK SHA-256：`3bd9972fdf1abd65c6381b5a1dfd044a0f3f1fde8c30b03de51b28df55416cb2`
- certificate SHA-256：`81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- 构建标识：`e68e20e0`
- 构建时间：`2026-11-12 16:08:43 +08:00`
- APK 大小：9,004,666 bytes
- minSdk 26，targetSdk 35，无 `INTERNET`
- Room v7，备份 schema 8，CSV 17 列

## 本次目标

v1.1.5 把 CSV 导入从“解析后直接写入”升级为“先展示完整影响，再受控写入，并可撤销”。旧 CSV 默认只能补充缺失日期，不能静默覆盖当前记录。

1. 预览必须区分新增、覆盖、相同、跳过和无效。
2. 已有日期默认跳过，覆盖必须逐日勾选并二次确认。
3. 写入前必须创建完整私有安全点。
4. 导入后可以撤销一次，但后续编辑会使撤销失效。

## 导入计划模型

`domain/CsvImportPlan.kt` 定义：

- `CsvImportCategory.ADD`
- `CsvImportCategory.OVERWRITE`
- `CsvImportCategory.SAME`
- `CsvImportCategory.SKIP`
- `CsvImportCategory.INVALID`

`CsvImportPlanner.build()` 只读取目标工作档案的现有记录，按日期建立计划。已有且内容不同默认 `selected = false`；`withSelectedOverwriteDates()` 只改变用户明确勾选的日期。`selectedRecords()` 保留原记录 ID 和创建时间，只更新字段与 `updatedAt`。

差异摘要只列出状态、班次、总工时、加班、起止时间、休息、取整、请假和备注等字段名，不把备注正文写入报告。

## UI

`ui/ImportCsvSheet.kt`：

- 顶部显示文件名、数据行数和“仅作用于当前档案”
- 五格统计显示新增、覆盖、相同、跳过、无效
- 日期明细显示处理状态、导入工时和差异字段
- 已有日期提供逐日写入开关，使用统一 `LedgerCheckbox` 兼容 Miuix 与 Material
- 保留字段映射、安全默认值、重复日期和无效行报告
- 有覆盖时显示 `IosAlertDialog` 二次确认
- 底部明确说明只写入工时记录，不修改设置和档案

截图回归：`CsvImportScreenshotTest` 生成 `ledger-v115-csv-import.png`。底部面板属于独立 Dialog 窗口，截图必须从 `ShadowDialog.getLatestDialog().window.decorView` 捕获，不能使用 Activity 的 decorView。

## ViewModel 与事务

`ui/WorkLedgerViewModel.kt`：

1. 预览阶段读取当前档案对应日期并构建完整计划。
2. 用户确认后先创建安全点；安全点失败则取消导入。
3. 只把计划中选中的记录写入当前档案。
4. 成功后保存一次性导入撤销会话。
5. 导入后如果记录或设置发生变化，撤销会停止。

导入使用数据库事务，失败时不保留部分写入。撤销复用完整快照保护，不绕过后续编辑检查。

## 关键文件

| 文件 | 作用 |
| --- | --- |
| `domain/CsvImportPlan.kt` | 导入分类、计划、覆盖选择与差异摘要 |
| `ui/ImportCsvSheet.kt` | 五类统计、日期明细、覆盖确认和字段报告 |
| `ui/WorkLedgerViewModel.kt` | 预览、安全点、事务导入、撤销与编辑保护 |
| `MainActivity.kt` | 导入成功和撤销结果 Snackbar |
| `data/WorkDayRepository.kt` | 批量写入事务 |
| `data/BackupSafetyStore.kt` | 导入前私有安全点 |
| `app/src/test/java/com/workledger/app/domain/CsvImportPlanTest.kt` | 分类、档案隔离和差异摘要 |
| `app/src/test/java/com/workledger/app/ui/ImportCsvSheetTest.kt` | 统计、默认跳过和覆盖确认 |
| `app/src/test/java/com/workledger/app/ui/CsvImportScreenshotTest.kt` | CSV 预览截图回归 |
| `app/src/test/java/com/workledger/app/CsvImportUndoIntegrationTest.kt` | 真实写入、安全点和撤销集成 |

## 测试资产

- `CsvImportPlanTest`：新增、覆盖、相同、跳过、重复、跨档案隔离和差异摘要隐私
- `ImportCsvSheetTest`：五类统计、默认跳过、逐日勾选和覆盖二次确认
- `CsvImportUndoIntegrationTest`：写入前安全点、导入撤销和后续编辑阻止撤销
- `CsvImportScreenshotTest`：实际底部面板窗口截图

注意：CSV 集成测试使用独立内存 Room 和 `TemporaryFolder`，不要改成启动 `MainActivity` 或复用全局 `WorkLedgerApplication.container`。整套 Robolectric 测试会关闭共享 Room 连接，可能造成 `Illegal connection pointer`。

## 质量门

- `testDebugUnitTest`：514 tests / 99 suites，0 failures，0 errors，0 skipped
- `lintDebug`：No issues found
- `assembleDebug` / `assembleRelease`：成功
- `release-verify.ps1`：版本、包名、构建信息、无 `INTERNET` 和签名通过
- APK Signature Scheme v2：通过

## 后续约束

- 下一版为 `v1.1.6 / 59`：目标周期支持自然月或当前工资周期，默认自然月。
- 保持 Room v7、备份 schema 8、CSV 17 列、三页导航和无 `INTERNET`。
- 备份可增加可选目标周期字段；旧备份必须继续按自然月恢复。
- 统计页、小组件和待处理目标提示必须使用同一目标范围。
- 未经真实设备验证，不得宣称厂商文件选择器、通知、生物识别或性能已经验收。
