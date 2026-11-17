# 记一笔 v1.2.2

`1.2.2 / versionCode 65`

## 新增与调整

- 收入模式新增「日薪」：首次引导和收入设置均为 4 种模式（时薪 / 日薪 / 月薪 / 周薪），四套配置分开保存
- 日薪配置为税前日薪，上满一天即一天日薪，不随当月计划工作日数量变化；留空或填 0 关闭收入展示
- 收入设置新增折算时薪行：日薪 × 60 ÷ 标准工时分钟，用于加班、请假和固定加班时薪的折算基准
- 日薪沿用现有月周期（起始日 / 结束日 / 常用起始日），跨月与短月行为与月薪一致
- 加班工资按折算时薪计算：工作日用工作日倍率、休息日全额按休息日倍率、法定节假日用自定义倍率
- 固定加班时薪在日薪模式下仍优先于倍率，与其它收入模式口径一致
- 带薪请假按日薪比例支付（全天 100%、半天 50%），无薪请假为 0
- 结算、预测、报表、统计、目标、待处理、提醒、小组件和自定义津贴全部接入日薪模式
- 备份 schema 保持 10，新增可选 `dailySalaryCents` 字段；DataStore 新增 `daily_salary_cents` 键
- 首次引导第三步说明文案更新为「可设时薪、日薪、月薪或周薪」

## 修复

- 修复收入设置副标题未包含日薪、模式切换说明仍写「月薪与周薪配置保留」的问题
- 修复「我的 → 收入设置」在日薪模式下无摘要、落到月薪文案的问题
- 修复备份恢复预览不比对 `dailySalaryCents`、切换日薪后差异未提示的问题
- 修复结算快照未把生效中的日薪计入来源指纹、改日薪后不标记过期的问题

## 数据与兼容

- Room 保持 v7，不新增数据库迁移
- 备份 schema 保持 10；`dailySalaryCents` 缺失时回退为 0，schema 1–9 继续可恢复
- DataStore 新键缺失时默认 `dailySalaryCents = 0`，不改变既有用户的收入模式
- 日薪只在 `incomeMode = DAILY` 时参与结算来源哈希，未启用的安装升级后历史结算不会误标过期
- CSV 保持 17 列，日薪配置不写入 CSV
- 三页主导航、本地优先、无账号、无云同步和无 `INTERNET` 保持不变

## 质量门

- `testDebugUnitTest`：649 条测试 / 118 个套件，0 失败，0 错误，0 跳过
- `lintDebug`：No issues found
- `assembleDebug`：成功
- `assembleRelease`：成功
- APK：1.2.2 / 65，minSdk 26，targetSdk 35
- 权限：`POST_NOTIFICATIONS`、`RECEIVE_BOOT_COMPLETED`、`USE_BIOMETRIC` 及应用内部动态接收器权限，无 `INTERNET`
- APK Signature Scheme v2：通过
- 证书 SHA-256：`81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- APK 大小：9,089,914 bytes
- APK SHA-256：`b163ee331cec5ff633a2e6faeb2c45ab6d074677c96853e732bff68558d0ae2a`

## 截图

- `ledger-v122-income-mode-selector.png`
- `ledger-v122-income-daily-off.png`
- `ledger-v122-income-daily-on.png`
- `ledger-v122-setup-income-modes.png`

## 说明

- 日薪不是「按天记录才发钱」的计件制：只按实际记录与请假计算，未记录的日期不补发
- 日薪不改变加班倍率、固定加班时薪、津贴扣款和法定节假日规则
- 当前未连接厂商真机，不宣称真机帧率、功耗、通知、生物识别、文件选择器或触控验证
- 发布包使用项目既有本地签名配置；不是应用商店正式分发签名
