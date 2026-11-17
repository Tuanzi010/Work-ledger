# 记一笔 v1.0.2 HANDOFF

## 当前状态

- 源码：`E:\Program Files\Codex\2026-10-29\w\work\work-ledger`
- 版本：`1.0.2 / versionCode 45`
- Room：v6
- 备份 schema：6
- CSV：17 列
- 主导航：记时 / 统计 / 我的
- 网络权限：无

## 本轮新增

- `PayrollSettlement`、`PayrollSettlementBuilder` 与工资结算 UI
- `RecordTemplate`、记一笔模板选择与保存、模板管理页
- SAF 自动备份、AlarmManager 调度、启动与时区变化重排
- 工资结算、记录模板和自动备份的 DataStore/JSON 持久化
- 对应用户回归、设置搜索、Miuix 截图与发布文档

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

- APK：`记一笔-v1.0.2.apk`
- 源码 ZIP：`记一笔-v1.0.2-工程源码.zip`
- 校验值：`记一笔-v1.0.2-校验值.txt`
- 截图：`记一笔-v1.0.2-*.png`

APK SHA-256：`3379b3a0f7ae7a7f34819ba34ef5434f134852fcd47d7f38bbf618d227c043ba`

源码 ZIP SHA-256：`78767bd3501b5a8d66ed8888a30186f6b9d012c298eb1888151843c17732dcb0`

## 后续约束

- 不覆盖 v1.0.0、v1.0.1 或 v1.0.2 已交付产物
- 若修改数据格式，先补旧 DataStore、旧 JSON 和 Room 迁移回归
- 未完成厂商真机验收前，不宣称帧率、功耗、触控和输入法已经通过真机验证
