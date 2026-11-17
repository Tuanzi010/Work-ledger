# 记一笔 v1.0.7 HANDOFF

## 当前状态

- 源码：`E:\Program Files\Codex\2026-10-29\w\work\work-ledger`
- 版本：`1.0.7 / versionCode 50`
- Room：v6
- 备份 schema：6
- CSV：17 列
- 主导航：记时 / 统计 / 我的
- 网络权限：无

## 本轮改动

- `ReminderActionPlanner` 统一定义每类提醒的快捷动作
- 通知支持去记一笔、查看统计、打开设置与延后 30 分钟
- `MainActivity` 增加 singleTop 启动事件处理，通知动作在应用已打开时也能正确路由
- 提醒设置新增测试提醒入口
- `WidgetSnapshot` 增加本月目标摘要与进度，小组件布局新增 3dp 进度条
- `BackupCodec` 新增可选 `integrity` 数量摘要，解码时校验并拒绝损坏文件
- 导入预览新增完整性摘要状态

## 质量门

- `testDebugUnitTest`：382 条测试 / 80 个套件，0 失败，0 错误，0 跳过
- `lintDebug`：无问题
- `assembleDebug` / `assembleRelease`：成功
- APK：`1.0.7 / 50`，不含 `INTERNET`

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

- APK：`记一笔-v1.0.7.apk`
- 源码 ZIP：`记一笔-v1.0.7-工程源码.zip`
- 校验值：`记一笔-v1.0.7-校验值.txt`
- 截图：`记一笔-v1.0.7-*.png`

APK SHA-256：`8a1036af57d2b7830fa09914928966285b361ab1565883039981ca5dc6e977ec`

源码 ZIP：41,552,015 字节 / 428 entries

源码 ZIP SHA-256：`786a4b8a5c88b6558807ec04ba7944d300beb705db4fae9c391cf27f23f00f4a`

## 后续约束

- 不覆盖 v1.0.0 至 v1.0.6 已交付产物
- 备份完整性摘要为可选字段，修改时必须保持旧 JSON 与加密备份兼容
- 未完成厂商真机验收前，不宣称通知展示、帧率、功耗、触控和输入法已经通过真机验证
