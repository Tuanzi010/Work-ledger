# 记一笔 v1.0.5 QA

## 质量门

- [x] `testDebugUnitTest`：368 条测试 / 77 个套件，0 失败，0 错误，0 跳过
- [x] `lintDebug`：无问题
- [x] `assembleDebug`：成功
- [x] `assembleRelease`：成功
- [x] APK 版本：1.0.5 / versionCode 48
- [x] APK 不包含 `INTERNET`

## 报表对比

- [x] 本月区间对比上月同期
- [x] 跨年区间可以正确回退到上一年 12 月
- [x] 年度概览对比上一完整自然年
- [x] 上期为空的提示不显示百分比
- [x] 工时、出勤和逐日收入均显示正负变化
- [x] 切换区间或年度后对比区间立即更新

## 兼容性

- [x] Room v6、备份 schema 6、CSV 17 列未变化
- [x] 报表导出 PDF、长图和 ICS 继续使用原入口
- [x] 旧记录和旧备份不需要迁移

## 截图

- [x] `ledger-report.png` 与 `ledger-annual-report.png` 已同步到 `docs`

## 未覆盖

- [ ] 厂商真机上的冷启动、功耗、触控采样与输入法重叠
