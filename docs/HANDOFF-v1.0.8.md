# 记一笔 v1.0.8 HANDOFF

## 当前状态

- 源码：`E:\Program Files\Codex\2026-10-29\w\work\work-ledger`
- 版本：`1.0.8 / versionCode 51`
- Room：v6
- 备份 schema：6
- CSV：17 列
- 主导航：记时 / 统计 / 我的
- 网络权限：无

## 本轮改动

- `AppLockDelay` 提供立即、30 秒、1 分钟和 5 分钟四档延迟
- `shouldRelockAfterBackground` 纯函数负责阈值判断，覆盖旧值和未知值回退
- `AppLockRepository` 新增独立 DataStore 键 `app_lock_auto_lock_delay` 与 `app_lock_hide_in_recents`
- `MainActivity` 在 `ON_STOP` 记录后台时间，在 `ON_RESUME` 按阈值重新锁定
- 最近任务隐私通过 Activity `FLAG_SECURE` 实现，仅当应用锁开启且开关启用时生效
- `BackupComparator` 新增设置差异分类，导入预览显示具体影响范围
- 设置搜索补充自动锁定、最近任务和截屏关键词

## 质量门

- `testDebugUnitTest`：388 条测试 / 81 个套件，0 失败，0 错误，0 跳过
- `lintDebug`：无问题
- `assembleDebug` / `assembleRelease`：成功
- APK：`1.0.8 / 51`，不含 `INTERNET`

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

- APK：`记一笔-v1.0.8.apk`
- 源码 ZIP：`记一笔-v1.0.8-工程源码.zip`
- 校验值：`记一笔-v1.0.8-校验值.txt`
- 截图：`记一笔-v1.0.8-*.png`

APK SHA-256：`47c0c2a0697d48b6ee704a668354ee0ea8ad49f43a0481aebe0de974d02141b0`

源码 ZIP：41,627,643 字节 / 432 entries

源码 ZIP SHA-256：`6bcc0f4b06422f00c5d7ccef2c5da15d382e6c39490495d34477540e06598bf4`

## 后续约束

- 不覆盖 v1.0.0 至 v1.0.7 已交付产物
- 应用锁配置不得写入备份，避免恢复他人备份后锁定本机
- 最近任务隐私依赖 `FLAG_SECURE`，会同时限制截屏与录屏，需在真机说明中保留提示
- 未完成厂商真机验收前，不宣称最近任务缩略图、截屏限制与后台策略已经通过真机验证
