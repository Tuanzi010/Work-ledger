# 记一笔 v1.0.6 HANDOFF

## 当前状态

- 源码：`E:\Program Files\Codex\2026-10-29\w\work\work-ledger`
- 版本：`1.0.6 / versionCode 49`
- Room：v6
- 备份 schema：6
- CSV：17 列
- 主导航：记时 / 统计 / 我的
- 网络权限：无

## 本轮改动

- `PlanningModels.kt` 新增 `PayrollSettlementHistorySummary` 与 `PayrollSettlementHistory`
- 统计页新增 `PayrollSettlementHistoryCard`，支持年度汇总和展开
- 周期归属同时兼容周期结束年份与实发日期年份
- 新增结算历史汇总、跨年归属和展开交互回归
- `pack_release.py` 增加工资结算记录截图映射

## 质量门

- `testDebugUnitTest`：372 条测试 / 78 个套件，0 失败，0 错误，0 跳过
- `lintDebug`：无问题
- `assembleDebug` / `assembleRelease`：成功
- APK：`1.0.6 / 49`，不含 `INTERNET`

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
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug assembleRelease --offline --no-configuration-cache --no-daemon
```

## 产物

- APK：`记一笔-v1.0.6.apk`
- 源码 ZIP：`记一笔-v1.0.6-工程源码.zip`
- 校验值：`记一笔-v1.0.6-校验值.txt`
- 截图：`记一笔-v1.0.6-*.png`

APK SHA-256：`d2d1ccc2217b2a861121f32d10cdbecd8ea32150141d7cf5a5f1beea1ec78389`

源码 ZIP SHA-256：见配套校验值文件

## 后续约束

- 不覆盖 v1.0.0 至 v1.0.5 已交付产物
- 若修改数据格式，先补旧 DataStore、旧 JSON 和 Room 迁移回归
- 未完成厂商真机验收前，不宣称帧率、功耗、触控和输入法已经通过真机验证
