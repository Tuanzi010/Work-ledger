<p align="center">
  <img src="docs/github/app-icon.png" alt="记一笔" width="88">
</p>

<h1 align="center">记一笔 · Work Ledger</h1>

<p align="center">
  <strong>下班记工时，月底对工资。</strong><br>
  一款离线使用的 Android 工时簿，支持多份工作、轮班排班和工资核对。
</p>

<p align="center">
  <a href="https://github.com/Tuanzi010/Work-ledger/releases/tag/v1.3.0"><img alt="版本 1.3.0" src="https://img.shields.io/badge/Release-v1.3.0-2563EB?style=flat-square"></a>
  <img alt="Android 8.0 及以上" src="https://img.shields.io/badge/Android-8.0%2B-16805B?style=flat-square">
  <img alt="离线使用" src="https://img.shields.io/badge/Offline-Local_First-475569?style=flat-square">
  <a href="LICENSE"><img alt="MIT 许可证" src="https://img.shields.io/badge/License-MIT-475569?style=flat-square"></a>
</p>

<p align="center">
  <a href="https://github.com/Tuanzi010/Work-ledger/releases/download/v1.3.0/Work-ledger-v1.3.0.apk"><strong>下载 Android 安装包</strong></a>
  &nbsp; · &nbsp; <a href="https://github.com/Tuanzi010/Work-ledger/releases/tag/v1.3.0">更新说明</a>
  &nbsp; · &nbsp; <a href="https://github.com/Tuanzi010/Work-ledger/releases">历史版本</a>
  &nbsp; · &nbsp; <a href="#自愿捐赠">自愿捐赠</a>
</p>

## v1.3.0 · 昼夜山海

<table>
  <tr>
    <th width="50%">记时 · 白昼</th>
    <th width="50%">统计 · 夜晚</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/github/v130-light-home.png" width="300" alt="浅色首页，展示当月预计收入、出勤和工时日历"></td>
    <td align="center"><img src="docs/github/v130-dark-stats.png" width="300" alt="深色统计页，展示工资构成和每日正常、加班工时"></td>
  </tr>
  <tr>
    <td align="center">点工作名称切换档案，点日期补记工时</td>
    <td align="center">沿柱状图滑动，逐日核对正常与加班工时</td>
  </tr>
</table>

<details>
<summary>查看夜间首页与日间统计</summary>

<table>
  <tr>
    <td width="50%" align="center"><img src="docs/github/v130-dark-home.png" width="300" alt="深色记时首页"></td>
    <td width="50%" align="center"><img src="docs/github/v130-light-stats.png" width="300" alt="浅色统计页面"></td>
  </tr>
</table>

</details>

## 从第一笔到发薪日

**01　选工作，记一笔**

在「我的 → 工作档案」添加工作。回到首页，点左上角的工作名称即可下拉切换。每份工作分别保存记录和计薪设置，正职和兼职可以用不同的班次与工资规则。

点「记今天」选择白班、夜班、休息或请假。只记得总时长时，直接填小时数。知道上下班时间时，填入起止时间和休息时长，保存前即可核对工时和预计收入。暂时不想填写工资，也可以单独记工时。

**02　核对工资**

| 想知道什么 | 在哪里看 |
| :--- | :--- |
| 这个月上了几天班，哪天加了班？ | **记时** · 查看月历、出勤、日均工时和加班时长 |
| 每天的正常工时和加班各是多少？ | **统计 → 月度** · 点按柱状图或用左右箭头逐日查看 |
| 工资周期跨月，发薪前预计能拿多少？ | **统计 → 周期** · 分开查看已记录收入和剩余排班预测 |
| 哪些工资已经到账？ | **我的 → 结算历史** · 核对应发、实发、差额和到账日期 |

支持时薪、日薪、周薪和月薪。可分别设置白班与夜班工价、工作日与休息日加班规则，以及津贴、奖金和扣款。预计收入按已配置的规则计算，实发以到账记录为准。

**03　导出工时单**

在「统计 → 报表与导出」选择日期范围或年度，底部可直接导出 PDF、长图或 ICS 日历。PDF 每日明细与月度小计均列出正常工时、加班工时和合计。

以下示例按工作日每天 8 小时、休息日全天计加班计算。

| 日期 | 正常工时 | 加班工时 | 合计 |
| :--- | ---: | ---: | ---: |
| 12 月 1 日 · 周二 | 8 h | 3 h | 11 h |
| 12 月 5 日 · 周六 | 0 h | 9 h | 9 h |
| **两日合计** | **8 h** | **12 h** | **20 h** |

## 常用设置

- **排班与提醒**　用班次模板和轮班周期预览未来排班。下班提醒、桌面小组件和快捷方式都能帮助补记。
- **界面与操作**　支持浅色、深色和跟随系统。默认使用居中小底栏，可在「我的 → 设置 → 实验功能 → 底栏样式」预览宽底栏。大字体或窄屏下，日历可改用列表布局。
- **数据与隐私**　应用不申请联网权限，无需注册账号。可选 PIN、图案或系统生物识别解锁。
- **备份与迁移**　支持本地自动备份、加密 JSON 备份、单份工作档案迁移和 CSV 导入导出。导入 CSV 时，已有日期默认跳过，覆盖前会再次确认。

> **换机、卸载或清除应用数据前，请先导出完整备份并保存到其他位置。** 应用没有云端副本。使用加密备份时，请另行保管密码。

## 安装与校验

Android 8.0 及以上可用。当前正式版为 **v1.3.0**，版本代码 **73**。升级前建议备份，遇到签名冲突时请保留原应用和数据。

| 发布文件 | 用途 |
| :--- | :--- |
| [正式版 APK](https://github.com/Tuanzi010/Work-ledger/releases/download/v1.3.0/Work-ledger-v1.3.0.apk) | 在 Android 设备上安装 |
| [完整源码 ZIP](https://github.com/Tuanzi010/Work-ledger/releases/download/v1.3.0/Work-ledger-v1.3.0-source.zip) | 获取本次构建对应的源码、测试与文档 |
| [SHA-256 校验清单](https://github.com/Tuanzi010/Work-ledger/releases/download/v1.3.0/Work-ledger-v1.3.0-SHA256.txt) | 核对下载的 APK 和源码压缩包 |

<details>
<summary>开发环境与构建命令</summary>

请下载上表的完整源码 ZIP 并解压。GitHub 自动生成的 Source code 压缩包对应仓库标签，内容可能与正式版源码附件不同。

项目使用 Kotlin、Jetpack Compose、Material 3、Room 和 DataStore。准备 JDK 17 或 21 与 Android SDK 35，在包含 Gradle Wrapper 的目录执行：

```powershell
.\gradlew.bat testDebugUnitTest lintDebug
.\gradlew.bat assembleDebug
```

调试包位于 `app/build/outputs/apk/debug/app-debug.apk`。调试签名与正式版不同，请使用独立测试环境。

</details>

## 自愿捐赠

如果记一笔帮你省下了月底核对工时的时间，欢迎自愿支持。**所得资金用于更新此项目。** 是否捐赠不影响任何功能的使用。

<table>
  <tr>
    <th width="50%">微信赞赏</th>
    <th width="50%">支付宝</th>
  </tr>
  <tr>
    <td align="center" valign="middle"><a href="docs/github/donate-wechat.png"><img src="docs/github/donate-wechat.png" width="280" alt="微信赞赏码，点击查看原图"></a></td>
    <td align="center" valign="middle"><a href="docs/github/donate-alipay.jpg"><img src="docs/github/donate-alipay.jpg" width="188" alt="支付宝收款码，点击查看原图"></a></td>
  </tr>
</table>

<p align="center"><sub>点击图片可查看原图</sub></p>

---

<p align="center">
  <a href="https://github.com/Tuanzi010/Work-ledger/issues">问题反馈</a>
  &nbsp; · &nbsp; <a href="https://t.me/DimensionID">Telegram · DimensionID</a>
  &nbsp; · &nbsp; <a href="LICENSE">MIT License</a>
</p>
