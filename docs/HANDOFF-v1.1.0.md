# 记一笔 v1.1.0 HANDOFF

## 当前状态

- 源码：`E:\Program Files\Codex\2026-10-29\w\work\work-ledger`
- 版本：`1.1.0 / versionCode 53`
- Room：v7
- 备份 schema：7
- CSV：17 列
- 主导航：记时 / 统计 / 我的
- 网络权限：无 `INTERNET`
- GitHub Release：未由本轮自动发布

## 本版主题

v1.1.0 是“月度收盘助手”，把原先分散的记录、预测和结算动作串成离线闭环：

```text
今日建议 → 本月待处理 → 预测与实际 → 工资结算
```

不新增账号、云同步、网络请求、AI 服务或第四个主导航。

## 已完成能力

### 今日建议

- 只有设置明确轮班计划时才显示
- 使用轮班班次计算状态、起止时间、休息和净工时
- 轮班休息与请假可直接生成对应建议
- 没有轮班时，记录模板和历史习惯都不能触发主动建议
- 当天已有记录时不显示建议
- 采用建议只填编辑器草稿，取消或返回不写数据库

### 本周期待处理

- 漏记计划日
- 时间不完整
- 排班或日历冲突
- 收入未配置
- 工资周期未结算
- 自动备份超期
- 关闭记录模板后，残留模板不再产生漏记待办
- 每项都有稳定 ID、严重级别、日期、文案和动作

### 预测

- 已记录收入与预计收入分开
- 显示剩余计划日和剩余计划工时
- 未配置收入时不显示伪造金额
- 排班统一走 `CycleScheduleResolver`
- 继续不计算个税、社保和公积金

### 工资结算

- 冻结应发、实发、到账日期、备注、收入明细和来源指纹
- 记录、设置或一次性收入变化后标记快照过期
- 支持重新打开结算并生成新版本
- 重新结算继承原实发、到账日期和备注
- 相同指纹重复保存保持幂等
- 年度结算历史区分已发和待登记实发
- 支持导出单个周期结算 CSV
- 结算保存后可触发本地完整自动备份

### 修复

- 记录模板关闭后不再从残留数据生成建议或待办
- 重新打开的周期再次确认结算时不误改旧实发
- 零工时记录存在时不再误判周期为空
- 空历史周期打开自己的缺失日期
- 带扣款的结算备份不再误报损坏
- 恢复预览显示结算版本数量
- Miuix 开关最小高度与 Material 分支一致
- 界面占位前缀“例如”已移除

## 数据与兼容

- Room v1 → v7 迁移已覆盖
- 新表：`cycle_closeouts`
- 唯一索引：档案 + 周期 + 版本
- 备份 schema 7 可往返结算版本、明细、检查项和来源哈希
- schema 6 旧备份没有结算数据时安全读取为空列表
- 加密备份、仅设置备份和旧 JSON 继续兼容
- CSV 保持 17 列
- DataStore 旧值继续使用安全默认值

## 关键文件

| 文件 | 作用 |
| --- | --- |
| `domain/PlanningContext.kt` | 排班、记录、模板、结算的统一只读上下文 |
| `domain/CycleScheduleResolver.kt` | 官方日历、自定义日历、轮班、记录和工作日优先级 |
| `domain/TodaySuggestionEngine.kt` | 仅在明确轮班下生成今日建议 |
| `domain/PendingItemEngine.kt` | 当前工资周期待处理队列 |
| `domain/CycleForecastEngine.kt` | 已记录收入与周期预测 |
| `domain/CycleCloseoutEngine.kt` | 结算检查、冻结、指纹和过期判断 |
| `domain/SettlementExport.kt` | 结算 CSV 与文件名 |
| `data/CycleCloseoutRepository.kt` | 结算版本保存、重开和读取 |
| `data/AutoBackupManager.kt` | SAF 自动备份与轮换 |
| `ui/CycleCloseoutScreen.kt` | 结算页 |
| `ui/PayrollSettlementPanel.kt` | 结算卡与结算历史 |
| `ui/DaySuggestionBanner.kt` | 今日建议卡 |
| `ui/PendingItemsSheet.kt` | 待处理列表 |

## 质量门

- `testDebugUnitTest`：437 条测试 / 89 个套件，0 失败，0 错误，0 跳过
- `lintDebug`：无问题
- `assembleDebug` / `assembleRelease`：成功
- APK：1.1.0 / 53，minSdk 26，targetSdk 35
- APK 不包含 `INTERNET`
- Release APK 通过 APK Signature Scheme v2 校验

## 构建命令

```powershell
$toolchain='E:\Program Files\Codex\2026-10-29\w\work\toolchain'
$env:JAVA_HOME="$toolchain\jdk21"
$env:JAVA_EXE="$env:JAVA_HOME\bin\java.exe"
$env:Path="$env:JAVA_HOME\bin;$env:Path"
$env:ANDROID_HOME="$toolchain\android-sdk"
$env:ANDROID_SDK_ROOT=$env:ANDROID_HOME
$env:ANDROID_USER_HOME="$toolchain\android-user-home"
$env:GRADLE_USER_HOME="$toolchain\gradle-home"

.\gradlew.bat testDebugUnitTest --offline --no-configuration-cache --no-daemon
.\gradlew.bat lintDebug --offline --no-configuration-cache --no-daemon
.\gradlew.bat assembleDebug assembleRelease --offline --no-configuration-cache --no-daemon
```

## 产物

- APK：`记一笔-v1.1.0.apk`
- 源码 ZIP：`记一笔-v1.1.0-工程源码.zip`
- 校验值：`记一笔-v1.1.0-校验值.txt`
- 截图：`记一笔-v1.1.0-*.png`

APK SHA-256：

```text
5fb7bc6fb16311ab22d141f02ea2c8b21a47477d1f855d9f166a977c8dac4401
```

源码 ZIP 的 SHA-256 写入独立校验值文件，避免文档与 ZIP 自引用导致哈希循环变化。

## 后续约束

- 不覆盖 v1.0.0 至 v1.0.9 的历史产物
- 没有明确轮班计划时，不主动弹今日建议
- 预测不能伪装成实发，未配置收入不能显示伪造金额
- 结算快照不能被重新打开或其他编辑静默改写
- 继续不新增 `INTERNET`、账号、云同步或第四主导航
- 未完成厂商真机验收前，不宣称帧率、功耗、触控、软键盘或文件选择器已经通过真机验证
