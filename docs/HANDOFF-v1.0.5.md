# 记一笔 v1.0.5 HANDOFF

## 当前状态

- 源码：`E:\Program Files\Codex\2026-10-29\w\work\work-ledger`
- 版本：`1.0.5 / versionCode 48`
- Room：v6
- 备份 schema：6
- CSV：17 列
- 主导航：记时 / 统计 / 我的
- 网络权限：无

## 本轮改动

- 新增 `ReportPeriod`、`ReportComparison` 与 `ReportMath.previousPeriod/compare`
- 区间报表对比紧邻等长上一周期
- 年度概览对比上一完整自然年
- 报表汇总卡增加工时、出勤、逐日收入变化
- 上期无数据时显示明确空状态
- 新增跨年区间、闰年、零基线和正负变化回归

## 质量门

- `testDebugUnitTest`：368 条测试 / 77 个套件，0 失败，0 错误，0 跳过
- `lintDebug`：无问题
- `assembleDebug` / `assembleRelease`：成功
- APK：`1.0.5 / 48`，不含 `INTERNET`

## 构建命令

```powershell
$toolchain='E:\Program Files\Codex\2026-10-29\w\work\toolchain'
$env:JAVA_HOME="$toolchain\jdk21"
$env:JAVA_EXE="$env:JAVA_HOME\bin\java.exe"
$env:Path="$env:JAVA_HOME\bin;$env:Path"
$env:ANDROID_HOME="$toolchain\android-sdk"
$env:ANDROID_SDK_ROOT="$env:ANDROID_HOME"
$env:ANDROID_USER_HOME="$toolchain\android-user-home"
$env:GRADLE_USER_HOME="$toolchain\gradle-home"
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug assembleRelease --offline --no-configuration-cache --no-daemon
```

## 产物

- APK：`记一笔-v1.0.5.apk`
- 源码 ZIP：`记一笔-v1.0.5-工程源码.zip`
- 校验值：`记一笔-v1.0.5-校验值.txt`
- 截图：`记一笔-v1.0.5-*.png`

APK SHA-256：`ebe5c79e2b69eec3411003c61f88e1deb3bac79f9cb978a1b1da55fbab700627`

源码 ZIP SHA-256：见配套校验值文件。

## 后续约束

- 不覆盖 v1.0.0 至 v1.0.5 已交付产物
- 若修改数据格式，先补旧 DataStore、旧 JSON 和 Room 迁移回归
- 未完成厂商真机验收前，不宣称帧率、功耗、触控和输入法已经通过真机验证
