# 记一笔 v1.0.4 HANDOFF

## 当前状态

- 源码：`E:\Program Files\Codex\2026-10-29\w\work\work-ledger`
- 版本：`1.0.4 / versionCode 47`
- Room：v6
- 备份 schema：6
- CSV：17 列
- 主导航：记时 / 统计 / 我的
- 网络权限：无

## 本轮改动

- `RecordTemplate` 增加 `enabled` 字段，默认启用
- 新增 `RecordTemplateManagement` 纯列表操作：筛选、启停、排序、复制
- 记录模板管理页增加开关、管理展开区和上移/下移/复制/删除操作
- 记一笔快捷选择器只读取启用模板
- 备份 JSON 写入并按缺省值读取 `enabled`
- 新增模板管理、排序、复制、旧备份兼容回归

## 质量门

- `testDebugUnitTest`：366 条测试 / 77 个套件，0 失败，0 错误，0 跳过
- `lintDebug`：无问题
- `assembleDebug` / `assembleRelease`：成功
- APK：`1.0.4 / 47`，不含 `INTERNET`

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

- APK：`记一笔-v1.0.4.apk`
- 源码 ZIP：`记一笔-v1.0.4-工程源码.zip`
- 校验值：`记一笔-v1.0.4-校验值.txt`
- 截图：`记一笔-v1.0.4-*.png`

APK SHA-256：`a19e7e48a4018817a791b9b2d2bea6a73b5642204bdffe097d07d4e5885c623d`

源码 ZIP SHA-256：见配套校验值文件。

## 后续约束

- 不覆盖 v1.0.0、v1.0.1、v1.0.2、v1.0.3 或 v1.0.4 已交付产物
- 若修改数据格式，先补旧 DataStore、旧 JSON 和 Room 迁移回归
- 未完成厂商真机验收前，不宣称帧率、功耗、触控和输入法已经通过真机验证
