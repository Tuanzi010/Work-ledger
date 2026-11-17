# 记一笔 v1.0.9 HANDOFF

## 当前状态

- 源码：`E:\Program Files\Codex\2026-10-29\w\work\work-ledger`
- 版本：`1.0.9 / versionCode 52`
- Room：v6
- 备份 schema：6
- CSV：17 列
- 主导航：记时 / 统计 / 我的
- 网络权限：无

## 本轮改动

- `GlobalSearch` 纯查询层统一搜索工时记录、设置项、记录模板、班次模板和开源许可
- `GlobalSearchScreen` 提供分组结果、空状态、结果计数和点击回调
- `ProfileRoute.GLOBAL_SEARCH` 接入设置中心“查找”入口和系统返回栈
- `SettingsSearchId.GLOBAL_SEARCH` 让设置本地搜索也能找到全库搜索入口
- 记录模板关闭时查询层直接返回空模板组，主界面也不会打开模板管理页
- `GlobalSearchTest`、`GlobalSearchScreenTest` 与 `GlobalSearchScreenshotTest` 覆盖查询、分组、上限、开关和截图

## 质量门

- `testDebugUnitTest`：397 条测试 / 84 个套件，0 失败，0 错误，0 跳过
- `lintDebug`：无问题
- `assembleDebug` / `assembleRelease`：成功
- APK：`1.0.9 / 52`，不含 `INTERNET`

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

- APK：`记一笔-v1.0.9.apk`
- 源码 ZIP：`记一笔-v1.0.9-工程源码.zip`
- 校验值：`记一笔-v1.0.9-校验值.txt`
- 截图：`记一笔-v1.0.9-*.png`

APK SHA-256：`803708f7d3c7f4bd44686db7fa1addcb26fabec433124547ce0acdc2d8e0556b`

源码 ZIP：41,752,880 字节 / 441 entries

源码 ZIP SHA-256：`b23777852f12f04e4907ffb9e7d23ece191ed7bea6439f5bcc56a4a6fec5f0cd`

## 后续约束

- 不覆盖 v1.0.0 至 v1.0.8 已交付产物
- 全库搜索不得写入查询词、历史快照或网络请求
- 记录模板关闭时不得从搜索结果跳过开关直接进入管理页
- 未完成厂商真机验收前，不宣称软键盘、输入法和文件选择器已经通过真机验证
