# 记一笔 v1.1.1 HANDOFF

## 版本状态

- 版本：`1.1.1 / versionCode 54`
- APK：`记一笔-v1.1.1.apk`
- APK SHA-256：`E2C596E373211273D5E333E0292893E35F796F24E9F8A6DB040612F5CA87453C`
- certificate SHA-256：`81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- minSdk 26，targetSdk 35，无 `INTERNET`

## 本次目标

v1.1.1 不增加业务功能，集中完成三件事：

1. 深色模式全链路适配，并允许用户选择跟随系统、浅色或深色。
2. 适配顶栏、底栏、系统栏和“关于此项目”的深色视觉。
3. 降低滚动临界点抖动与“关于此项目”动画重组开销。

## 主题架构

- `domain/Models.kt`：`ThemeMode` 提供 `SYSTEM / LIGHT / DARK` 和 `isDark()`。
- `UserSettings.themeMode`：默认 `SYSTEM`，作为全局外观偏好。
- `SettingsRepository`：使用 `theme_mode` DataStore 键读写，跨工作档案共用。
- `BackupCodec`：备份 JSON 增加可选 `themeMode`；缺失字段回退 `SYSTEM`。
- `WorkLedgerTheme`：解析用户偏好和系统明暗，提供最终 `MaterialTheme`、`LocalLedgerDarkTheme` 和语义色板。
- `MiuixExperimentRoot`：使用同一 `LocalLedgerDarkTheme` 生成深色或浅色 Miuix scheme。

## 色板与系统栏

- `ui/theme/Color.kt` 提供完整 `LedgerPalette`，保留旧的 `Ios*` 顶层名称作为动态别名。
- 浅色与深色分别定义背景、表面、文字、分隔线、填充色、品牌色、柔色和 Snackbar。
- 动态莫奈取色会从 Material `ColorScheme` 映射到同一语义色板。
- `enableEdgeToEdge()` 之后，`WorkLedgerTheme` 根据最终主题设置状态栏与导航栏图标明暗，而不是只读取系统模式。
- `values-night` 仍负责首帧窗口背景；Compose 主题在运行期接管手动明暗切换。

## 液态玻璃

- `LiquidGlass.kt` 的顶栏、底栏、选中态、霜面、边框和高光均增加 `dark` 分支。
- 标准质量继续使用静态渐变与轻量绘制，没有全屏实时模糊。
- 低内存、内存等级偏低、省电模式或减少动态效果继续自动降级为轻量玻璃。
- 顶栏和底栏的画刷在组合阶段预计算，绘制阶段不再每帧重新构造。

## 性能改动

- `rememberTopBarCollapsed()` 使用 48dp 收起、12dp 展开的滞回区间。
- `ProjectAboutScreen` 的彩色流动被隔离到 `ProjectAtmosphere`，不会每帧重组标题、卡片和链接。
- 页面滚动和减少动态效果会让“关于此项目”使用静态背景。
- 没有把现有 `verticalScroll` 页面整体重写成 Lazy 列表，避免破坏滚动位置、焦点和返回状态。

## 关键文件

| 文件 | 作用 |
| --- | --- |
| `domain/Models.kt` | `ThemeMode` 与用户设置 |
| `data/SettingsRepository.kt` | 主题 DataStore 持久化 |
| `data/BackupCodec.kt` | 主题备份兼容 |
| `ui/theme/Theme.kt` | 明暗解析、Material scheme、系统栏 |
| `ui/theme/Color.kt` | 浅色/深色语义色板 |
| `ui/MiuixExperiment.kt` | Miuix 明暗主题边界 |
| `ui/LiquidGlass.kt` | 深色玻璃与轻量降级 |
| `ui/AppTopBar.kt` | 顶栏深色、折叠滞回、画刷预计算 |
| `ui/LedgerScreen.kt` | 悬浮底栏深色与画刷预计算 |
| `ui/ProjectAboutScreen.kt` | 关于页深色与独立动画层 |
| `ui/SettingsCenterScreen.kt` | 显示模式选择与设置搜索 |

## 测试资产

- `SettingsRepositoryTest`：主题跨档案共用和重建持久化。
- `BackupCodecTest`：主题往返与旧备份默认值。
- `SettingsCenterScreenTest`：显示模式弹窗选择和即时主题切换。
- `DarkThemeScreenshotTest`：深色主页、Miuix on/off 设置、主题弹窗和关于页截图。
- 完整门禁：444 tests / 90 suites，lint clean，assembleDebug / assembleRelease success。

## 后续约束

- 继续保留三页主导航、本地优先、无账号、无云同步和无 `INTERNET`。
- Room v7、备份 schema 7 和 CSV 17 列未经明确需求不要改动。
- 不能宣称未连接真机时的帧率、功耗、触控采样或输入法遮挡已经验收。
- 发布新版本前继续完整执行 `testDebugUnitTest lintDebug assembleDebug`。
