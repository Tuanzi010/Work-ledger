<p align="center">
  <img src="docs/github/app-icon.png" width="112" alt="记一笔应用图标" />
</p>

<h1 align="center">记一笔 · Work Ledger</h1>

<p align="center">
  <strong>本地优先的 Android 工时记录应用</strong><br/>
  按天记工时、自动算收入、备份与桌面小组件都留在本机
</p>

<p align="center">
  <a href="https://t.me/DimensionID"><img src="https://img.shields.io/badge/Telegram-DimensionID-26A5E4?logo=telegram&logoColor=white" alt="Telegram" /></a>
  <img src="https://img.shields.io/badge/Version-v1.2.4-2F80ED" alt="Version v1.2.4" />
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0+" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-2EA44F" alt="MIT License" /></a>
  <img src="https://img.shields.io/badge/Network-Offline-6B7280" alt="Offline" />
</p>

---

## 截图

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/github/01-record.png" width="300" alt="记时页面" /><br/>
      <sub><b>记时</b> · 月历、今日工时与预计收入</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/github/02-statistics.png" width="300" alt="统计页面" /><br/>
      <sub><b>统计</b> · 收入构成、工时与出勤</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/github/03-profile.png" width="300" alt="我的页面" /><br/>
      <sub><b>我的</b> · 工作档案、收入与应用设置</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/github/04-settings.png" width="300" alt="设置页面" /><br/>
      <sub><b>设置</b> · 外观、实验、数据与安全</sub>
    </td>
  </tr>
</table>

### 深色模式

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/github/05-dark-record.png" width="300" alt="深色记时页面" /><br/>
      <sub><b>深色记时</b> · 顶栏、底栏和系统栏完整适配</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/github/08-dark-project-about.png" width="300" alt="深色关于此项目" /><br/>
      <sub><b>关于此项目</b> · GitHub 背景与流动配色</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/github/06-dark-settings-miuix-on.png" width="300" alt="深色设置 Miuix 开启" /><br/>
      <sub><b>Miuix 开启</b> · 统一深色表单</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/github/07-dark-settings-miuix-off.png" width="300" alt="深色设置 Miuix 关闭" /><br/>
      <sub><b>Miuix 关闭</b> · Material 控件回退</sub>
    </td>
  </tr>
</table>

### 周薪模式

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/ledger-v120-weekly-statistics.png" width="300" alt="周薪统计" /><br/>
      <sub><b>周薪统计</b> · 本周期预计应发与 7 天周期汇总</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/ledger-v120-weekly-closeout.png" width="300" alt="周薪结算" /><br/>
      <sub><b>周薪结算</b> · 冻结应发与实发登记</sub>
    </td>
  </tr>
  <tr>
    <td align="center" colspan="2">
      <img src="docs/miuix/miuix-on-income-weekly.png" width="300" alt="周薪收入设置" /><br/>
      <sub><b>周薪设置</b> · 税前周薪、起始星期与计划工作日</sub>
    </td>
  </tr>
</table>

## 功能
- **月历记录**：点已有日期看详情，点空白日期直接记一笔；支持补记、连续录入和未来班次预览。
- **今日建议**：只有设置明确轮班计划后才显示；采用后只填入草稿，不会自动写入数据库。
- **本月待处理**：集中列出漏记计划日、时间不完整、排班冲突、收入未配置、周期未结算和备份超期；日历冲突可直接按调休上班、休息或改记录处理，漏记日期支持批量确认无出勤与撤销。
- **工资预测**：分别展示已记录收入与按当前排班推算的周期收入，未配置收入时不伪造金额。
- **工资结算**：冻结应发、收入明细、实发、到账日期和来源指纹；记录或设置变化后会标记快照已过期，并支持重新打开后生成新版本。
- **结算历史与导出**：按年度查看已发和待登记实发的结算记录，并将单个周期的结算明细导出为本地 CSV。
- **两种记法**：直接填总时长，或填上下班时间与休息时长，由应用自动算工时。
- **收入估算**：首次引导可选时薪、日薪、月薪或周薪，四种配置分开保存；加班倍率或自定义加班时薪，以及周期型津贴和扣款独立计算；统计页按用户名称逐项展示多条自定义津贴和扣款，支持按工资周期、出勤日、仅一次或指定日期逐日计入，未到期日期单独显示为待到账；新记录默认自动加班，固定时薪生效后自动收起倍率控件。
- **法定节假日工资**：可为今年已公布的法定节假日逐日或整组选择日期，自定义 1.00–10.00 倍工资；调休上班优先覆盖节假日规则，工时、收入、预测、结算和统计使用同一口径。
- **工资周期**：支持 1–31 日任意起始日月周期，也可切换为每 7 天结算的周薪模式；周起始日可选周一至周日，跨月、跨年连续滚动；收入目标与工时目标可选自然月或当前工资周期。
- **周薪模式**：收入设置和首次引导均可选择周薪；税前周薪、周起始日与计划工作日单独保存，不影响既有小时或月薪配置；主页、统计、报表、结算、预测、提醒、小组件和备份统一使用 7 天周期。
- **工资结算**：可将当前周期收入构成冻结为快照，登记实发金额、到账日期和差额；统计页按年度汇总已结算记录，区分已发与待登记实发。
- **快捷录入开关**：记录模板与套用班次默认关闭，可在“设置 → 快捷录入”按需开启；关闭时不占用记一笔空间，已有模板数据仍安全保留。
- **记录模板**：开启后可在记一笔面板保存当前状态、班次、工时、加班和备注；管理页支持启用、停用、排序、复制和删除，停用模板不会出现在快捷选择器中。
- **系统快捷方式**：长按桌面图标可直接“记今天”“补昨天”或“看统计”；日期按设备当前本地时间计算，应用锁和未保存草稿保护不会被绕过。
- **自动备份**：通过系统目录选择器授权本地文件夹，按 1/3/7/30 天轮换，保留最近 3–30 份 JSON；首次开启或更换目录会立即备份，并实时显示正常、超期、权限、空间或提供方失败状态，写入失败不会删除旧备份。
- **统计与报表**：收入构成、月度趋势、12 个月矩阵、区间报表和年度概览；区间报表可对比等长上一周期或上一年。
- **备份与恢复**：完整 JSON、加密 JSON、仅设置 JSON、CSV 导入导出，全部通过系统文件选择器保存在本机；新备份带数量完整性摘要，恢复前按工时、收入、提醒、外观等类别列出设置差异；每次恢复前自动创建私有安全点，成功后可在不覆盖新编辑的前提下撤销一次；CSV 导入先展示新增、覆盖、相同、跳过和无效计划，已有日期默认跳过。
- **单档案迁移**：工作档案页可单独导出当前工作的工时、模板、收入、日历与结算数据；导入默认新建隔离档案，替换当前工作需确认并创建安全点，包内不包含应用锁凭据。
- **全库搜索**：在设置中一次查找工时记录、设置项、记录模板、班次模板和第三方开源许可；结果按类型分组并限制数量，点击即可回到对应页面或打开详情。
- **提醒与小组件**：下班、月末和定期备份提醒；通知可直接去记一笔、查看统计或稍后 30 分钟提醒；桌面小组件显示今天、当前工作周工时与目标周期进度。
- **应用锁**：PIN、九点图案和系统生物识别；可设置立即、30 秒、1 分钟或 5 分钟后重新锁定，并隐藏最近任务预览。
- **显示模式**：可选择跟随系统、始终浅色或始终深色；顶栏、底栏、系统栏、弹窗、Miuix 表单和关于页统一适配。
- **结算检查**：按“全部 / 阻断 / 提示”筛选，阻断与普通提示分组显示，处理入口不再混排。
- **构建身份**：关于与隐私显示版本、versionCode、构建类型、短提交和时间并可复制核对；关于此项目保持简洁，仅显示版本号。
- **流畅度**：顶栏折叠使用滞回区间，关于页流动背景隔离绘图层，滚动时暂停非必要动画并复用玻璃画刷。
- **本地优先**：不申请 `INTERNET` 权限，没有账号、云同步、广告或联网统计 SDK。
- **细节适配**：Miuix 实验控件、液态玻璃、200% 字体、320dp、横屏、分屏、平板和折叠屏回归。

## 下载

当前源码版本：**v1.2.4（versionCode 67）**

| 文件 | 说明 |
| --- | --- |
| `Work-ledger-v1.2.4.apk` | 可直接安装的本地签名 Release APK |
| `Work-ledger-v1.2.4-source.zip` | 对应本仓库的完整源码与文档快照 |
| `Work-ledger-v1.2.4-SHA256.txt` | APK、源码 ZIP 与关键截图的 SHA-256 |

APK SHA-256：`d7112ff26d990fc6f356f0c2f38e68542bad9d61b71c44936b3c59441d1260de`

源码 ZIP SHA-256：见 `Work-ledger-v1.2.4-SHA256.txt`。

> 当前 APK 使用项目现有本地签名配置构建，不是应用商店正式分发签名。

## 隐私与数据

- APK 声明通知、开机重排、生物识别及应用内部动态接收器权限，**不包含 `INTERNET`**。
- 工时记录保存在 Room v7，设置保存在 DataStore；所有记录与偏好只属于这台设备。
- 备份、CSV、报表和自动备份都由用户主动选择本地文件或目录，不经过任何服务器。
- 没有账号体系、云同步、广告 SDK 或联网统计。

## 技术栈

| 层 | 技术 |
| --- | --- |
| 语言 | Kotlin 2.0.21 |
| UI | Jetpack Compose + Material 3 |
| 数据库 | Room v7（全链路 v1 → v7 迁移） |
| 设置 | DataStore Preferences |
| 构建 | AGP 8.7.3 · JDK 17 · compileSdk 35 |
| 测试 | JUnit + Robolectric + Compose UI Test |

## 从源码构建

环境要求：JDK 17 或 21、Android SDK 35。

```powershell
git clone https://github.com/Tuanzi010/Work-ledger.git
cd Work-ledger
./gradlew testDebugUnitTest lintDebug assembleDebug
```

构建产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

## 项目文档

- [完整开发记录与版本历史](docs/README-FULL.md)
- [v1.2.4 发布说明](docs/RELEASE-v1.2.4.md)
- [v1.2.4 QA 清单](docs/QA-v1.2.4.md)
- [v1.2.4 交接记录](docs/HANDOFF-v1.2.4.md)
- [v1.2.3 发布说明](docs/RELEASE-v1.2.3.md)
- [v1.2.0 全量功能与修复交接](docs/HANDOFF-FULL-v1.2.0.md)
- [当前断点与发布检查点](docs/aegis/work/2026-10-31-v1.0.20/20-checkpoint.md)
- [MIT 许可证](LICENSE)

## 联系

<p align="center">
  <a href="https://t.me/DimensionID"><img src="https://img.shields.io/badge/Telegram-DimensionID-26A5E4?logo=telegram&logoColor=white" alt="Telegram" /></a>
</p>

<p align="center">
  有问题、建议或想跟进后续版本，欢迎来 Telegram 找 <b>DimensionID</b>
</p>

## 许可证

本项目使用 [MIT License](LICENSE) 开源。



