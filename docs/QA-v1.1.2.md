# 记一笔 v1.1.2 QA

## 质量门

- [x] `testDebugUnitTest`：456 条测试 / 92 个套件，0 失败，0 错误，0 跳过
- [x] `lintDebug`：No issues found
- [x] `assembleDebug`：成功
- [x] `assembleRelease`：成功
- [x] APK 版本：1.1.2 / versionCode 55
- [x] APK 不包含 `INTERNET`
- [x] APK Signature Scheme v2 校验通过
- [x] `release-verify.ps1`：包名、版本、权限、构建信息和签名全部通过
- [x] 源码 ZIP 可解压且包含源码、测试和文档
- [x] APK、源码 ZIP 和校验文件放在独立 `outputs/v1.1.2` 目录，不覆盖历史产物

## 待处理项直接处理

- [x] 日历冲突提供“按调休上班处理”
- [x] 日历冲突提供“按休息处理”
- [x] 日历冲突提供“去改记录”
- [x] 覆盖操作执行前显示确认说明
- [x] 保存后刷新待处理列表和结算检查结果
- [x] 关闭 Sheet、返回栈和当前页面上下文保持稳定
- [x] 日历冲突动作的 UI 选择与 ViewModel 写入回归通过

## 批量确认无出勤

- [x] 漏记日期支持逐项选择和全选
- [x] 一次最多确认 62 天
- [x] 只写入工资周期内且不晚于今天的缺失日期
- [x] 已存在记录的日期不会覆盖
- [x] 空选择、无缺失日期和超量选择有明确提示
- [x] 多个日期在一次事务中写入
- [x] 确认完成后显示成功数量和撤销入口
- [x] 日期后来被修改时，撤销拒绝覆盖新数据
- [x] 纯逻辑测试覆盖周期外、未来、已有记录、重复日期和稳定排序

## 结算检查分组

- [x] “全部 / 阻断 / 提示”筛选可切换
- [x] 阻断项和普通提示分组显示
- [x] 每组显示稳定计数和操作入口
- [x] 空结果与筛选无结果有明确状态
- [x] 原有结算确认、关闭和快照流程未被破坏
- [x] `PlanningUiRegressionTest` 覆盖筛选、批量选择和冲突动作

## 构建身份

- [x] 关于与隐私显示版本、versionCode、构建类型、短提交和构建时间
- [x] 关于与隐私支持点击复制完整构建信息
- [x] 关于此项目仅显示简洁版本号，不展示 versionCode、构建类型、短提交、时间或复制入口
- [x] `ProjectAboutScreenTest` 断言关于此项目只显示 `BuildIdentity.versionLabel`
- [x] 构建脚本记录 UTC 时间和当前短提交
- [x] APK 元数据与源码版本一致
- [x] `release-verify.ps1` 可拒绝版本不一致、包含 `INTERNET` 或签名失败的 APK

## 主题矩阵

- [x] 浅色 + 莫奈关 + Miuix 关
- [x] 浅色 + 莫奈关 + Miuix 开
- [x] 浅色 + 莫奈开 + Miuix 关
- [x] 浅色 + 莫奈开 + Miuix 开
- [x] 深色 + 莫奈关 + Miuix 关
- [x] 深色 + 莫奈关 + Miuix 开
- [x] 深色 + 莫奈开 + Miuix 关
- [x] 深色 + 莫奈开 + Miuix 开
- [x] 设置页搜索框和主卡片在各组合下不重叠
- [x] Miuix 开关不改变字段语义、输入状态和保存结果
- [x] 深色顶栏、底栏、系统栏、弹窗和关于页沿用同一语义色板

## 截图回归

- [x] `theme-matrix-light-monet-off-miuix-off.png`
- [x] `theme-matrix-light-monet-off-miuix-on.png`
- [x] `theme-matrix-light-monet-on-miuix-off.png`
- [x] `theme-matrix-light-monet-on-miuix-on.png`
- [x] `theme-matrix-dark-monet-off-miuix-off.png`
- [x] `theme-matrix-dark-monet-off-miuix-on.png`
- [x] `theme-matrix-dark-monet-on-miuix-off.png`
- [x] `theme-matrix-dark-monet-on-miuix-on.png`
- [x] 首页三页、收入、工资周期、提醒、自动备份、弹窗和关于页截图同步完成

## 兼容与边界

- [x] Room 仍为 v7
- [x] 备份 schema 仍为 7
- [x] 旧 JSON、schema 6/7 和加密备份继续兼容
- [x] CSV 仍为 17 列
- [x] 三页主导航未改变
- [x] 没有账号、云同步、广告或联网统计
- [x] 既有 v1.0.x、v1.1.0、v1.1.1 产物保持独立
- [ ] 厂商真机冷启动、刷新率、热稳定性、功耗、触控采样、通知、文件选择器、生物识别和输入法遮挡尚未验证
