# 记一笔 v1.1.4 HANDOFF

## 版本状态

- 版本：`1.1.4 / versionCode 57`
- APK：`记一笔-v1.1.4.apk`
- APK SHA-256：`4e3accc717a79192c4a26cce8326754b3fc808f72219b2fffa3b883973c140d1`
- certificate SHA-256：`81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- 构建标识：`e68e20e0`
- 构建时间：`2026-11-12 15:06:47 +08:00`
- minSdk 26，targetSdk 35，无 `INTERNET`
- Room v7，备份 schema 8，CSV 17 列

## 本次目标

v1.1.4 把自动备份从“开关已开”升级成“状态可确认、失败可处理”，并为完整、加密和仅设置恢复增加一次有边界的撤销机会。

1. 自动备份开启、目录选择、成功、超期和失败都有统一状态。
2. 首次开启或更换目录后立即运行一次，用户马上得到结果。
3. SAF 写入异常按目录、权限、空间、提供方和未知错误分类。
4. 恢复前必须创建私有安全点，失败时不写入任何数据。
5. 恢复后可以撤销，但任何后续编辑都会使撤销失效。

## 备份健康状态

`domain/BackupHealth.kt` 定义：

- `DISABLED`
- `DIRECTORY_MISSING`
- `NEVER_SUCCEEDED`
- `HEALTHY`
- `OVERDUE`
- `FAILED`

判断优先级为：关闭、无目录、最近失败、从未成功、超期、正常。系统时钟小幅超前不会被误判成超期。`PendingItemEngine`、`CycleCloseoutEngine`、数据体检和自动备份设置页共用同一评估器。

## 首次备份策略

`AutoBackupPolicy.shouldRunImmediately()` 只在以下场景返回 `true`：

- 自动备份从关闭变为开启，且已经选择目录
- 自动备份已开启，用户选择或更换目录

只调整间隔或保留数量不会触发额外备份。没有目录或功能关闭时不执行。

## 错误分类

`AutoBackupFailureClassifier` 将写入失败映射为：

- `DIRECTORY_UNAVAILABLE`
- `PERMISSION_DENIED`
- `STORAGE_FULL`
- `PROVIDER_UNAVAILABLE`
- `UNKNOWN`

错误文本只保存用户可操作提示，最多沿用 SettingsRepository 的 200 字限制。已有自动备份只在写入成功后轮换，因此失败不会删除最后一份可用备份。

## 安全点

`data/BackupSafetyStore.kt`：

- 目录：`filesDir/backup-safety`
- 文件名：`safety-<epochMillis>-<uuid>.json`
- 默认保留：最近 3 份
- 先写 `.<name>.tmp`，再原子移动为正式文件
- 读取时校验文件名和 canonical parent，拒绝目录外路径
- 创建或编码失败时恢复流程直接取消

安全点包含完整记录、档案、设置、日历、节假日、收入调整和结算版本。它不写入用户选择的 SAF 目录，也不会与自动备份轮换混用。

## 恢复与撤销

恢复流程：

1. 生成完整安全点
2. 捕获当前数据与 DataStore 设置快照
3. 应用完整或仅设置恢复
4. 再次捕获恢复后的完整快照
5. 成功后保存一次性撤销会话

撤销流程会先重新读取当前完整快照；只有与恢复后快照完全一致时才允许执行。恢复后新增记录、修改记录、切换档案或修改设置都会使撤销停止。撤销本身仍带当场快照和失败回滚。

## 关键文件

| 文件 | 作用 |
| --- | --- |
| `domain/BackupHealth.kt` | 六类自动备份健康状态 |
| `domain/PendingItemEngine.kt` | 自动备份待处理提示 |
| `domain/CycleCloseoutEngine.kt` | 结算检查统一备份健康判断 |
| `domain/DataHealth.kt` | 避免正常自动备份与手动提醒重复 |
| `data/AutoBackupManager.kt` | 立即备份策略与错误分类 |
| `data/BackupSafetyStore.kt` | 私有原子安全点和保留策略 |
| `data/BackupSafety.kt` | 撤销会话与恢复快照模型 |
| `ui/WorkLedgerViewModel.kt` | 安全点创建、恢复、撤销和编辑保护 |
| `ui/AutoBackupSettingsScreen.kt` | 动态健康状态展示 |
| `MainActivity.kt` | 恢复成功后的撤销 Snackbar |
| `WorkLedgerApplication.kt` | `BackupSafetyStore` 依赖注入 |

## 测试资产

- `BackupHealthTest`：六类状态、时间边界、失败优先级和时钟偏差
- `CyclePlanningEngineTest`：首次未成功、超期、失败、关闭和健康状态
- `AutoBackupManagerTest`：立即备份策略与五类写入错误分类
- `AutoBackupSettingsScreenTest`：健康、从未成功和最近失败状态文字
- `BackupSafetyStoreTest`：原子写入、回读、3 份保留和失败不覆盖
- `BackupSafetyTest`：恢复后编辑会使撤销失效
- `BackupRestoreUndoIntegrationTest`：真实恢复、安全点、撤销以及撤销不覆盖后续编辑
- `DataHealthAnalyzerTest`：正常自动备份抑制重复手动提醒

## 质量门

- `testDebugUnitTest`：507 tests / 96 suites，0 failures，0 errors，0 skipped
- `lintDebug`：No issues found
- `assembleDebug` / `assembleRelease`：成功
- `release-verify.ps1`：版本、包名、构建信息、无 `INTERNET` 和签名通过
- APK Signature Scheme v2：通过

## 后续约束

- 下一版为 `v1.1.5 / 58`，主题是 CSV 导入安全预览、默认跳过已有日期、安全点和撤销。
- 保持 Room v7、备份 schema 8、CSV 17 列、三页导航和无 `INTERNET`。
- 不得把安全点文件暴露到用户可选的 SAF 目录。
- 不得在恢复后数据已变化时继续执行撤销。
- 未经真实设备验证，不得宣称厂商文件选择器、后台调度、通知、生物识别或性能已经验收。
- 每次版本结束继续执行 `testDebugUnitTest lintDebug assembleDebug assembleRelease` 和 `release-verify.ps1`。