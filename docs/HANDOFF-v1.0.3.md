# 记一笔 v1.0.3 HANDOFF

## 当前状态

- 源码：`E:\Program Files\Codex\2026-10-29\w\work\work-ledger`
- 版本：`1.0.3 / versionCode 46`
- Room：v6
- 备份 schema：6
- CSV：17 列
- 主导航：记时 / 统计 / 我的
- 网络权限：无

## 本轮改动

- `UserSettings` 新增 `recordTemplatesEnabled` 与 `shiftTemplateApplyEnabled`，默认均为关闭
- DataStore 与完整备份 JSON 接入两个开关，旧值安全回退
- 设置新增“快捷录入”分组与记录模板管理入口
- 记录模板管理入口从“我的”移动到设置页
- 记一笔按开关显示或隐藏记录模板区和套用班次区
- 设置搜索可直接切换两个开关
- 记录模板关闭时拒绝模板保存与删除操作
- Miuix 关闭/开启截图、DataStore、备份、搜索与显隐回归补齐

## 质量门

- `testDebugUnitTest`：358 条测试 / 76 个套件，0 失败，0 跳过
- `lintDebug`：无问题
- `assembleDebug` / `assembleRelease`：成功
- APK：`1.0.3 / 46`，不含 `INTERNET`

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

- APK：`记一笔-v1.0.3.apk`
- 源码 ZIP：`记一笔-v1.0.3-工程源码.zip`
- 校验值：`记一笔-v1.0.3-校验值.txt`
- 截图：`记一笔-v1.0.3-*.png`

APK SHA-256：`4eef7df8645fd378c125a73fa88ae8c6a7dfaf7f4df99122b74146e7e23901ff`

源码 ZIP SHA-256：见配套校验值文件。

## 后续约束

- 不覆盖 v1.0.0、v1.0.1、v1.0.2 或 v1.0.3 已交付产物
- 若修改数据格式，先补旧 DataStore、旧 JSON 和 Room 迁移回归
- 未完成厂商真机验收前，不宣称帧率、功耗、触控和输入法已经通过真机验证
