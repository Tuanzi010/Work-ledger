# Work Ledger v1.2.9 Handoff & Verification Summary

- **Branch**: `v1.2.9-ui-redesign` (based on `v1.2.8`)
- **Version**: `1.2.9` (`versionCode = 72`)
- **Reference Design**: `C:/Users/Administrator/Desktop/xm/ui-redesign/preview/board.html`

## Delivered Scope
0. **Pending Items Half-Screen Sheet** (`PendingItemsSheet.kt`): Capped at `0.52f` screen height with fixed header, scrollable list, and pinned batch-confirm button.
1. **Home / Record Tab** (`LedgerScreen.kt`): Minimal workspace top bar (`我的工作 ⌄` + `10月 2026`), removed intermediate context bar card, upgraded dark Hero Card to headline expected pay + work-hour goal bar + 3-column metrics (`出勤 | 日均 | 加班`), moved `< 十月 >` month stepper into Calendar card header with 6-dot legend, and added time-range + amber overtime pill to `TodayActionDock` above the compact centered `LedgerBottomBar` (`228–264dp`).
2. **Record Sheet** (`DayEditorSheet.kt`, `TimedEntryComponents.kt`, `MainActivity.kt`): Inline `< date >` switcher, 4-tile icon shift/status grid (`白班 / 夜班 / 休息 / 请假`), preserved green `IosGreen` big hours numeral in light-mode duration entry, unified dual-column hours & expected-pay summary, and compact note bar.
3. **Day Detail Half-Screen Sheet** (`DayDetailSheet.kt`): Unified 28dp top corners, `0.56f` half-screen height cap, inline `< date >` switcher, circular `×` close button, and vector shift tiles.
4. **Statistics Tab** (`StatisticsScreen.kt`, `CycleSummaryCard.kt`, `AppTopBar.kt`): Embedded `月度 | 周期 | 年度` top-bar segmented switcher, concrete salary-rate chip (`月薪 ¥8,000` etc.), 2×2 composition grid with allowance item count, `每日工时` bar chart, and inline `收入明细` card with `管理一次性收入` shortcut.
5. **Profile Tab & Secondary Screens** (`ProfileScreens.kt`, `CycleCloseoutScreen.kt`, `ReportScreen.kt`, `MainActivity.kt`, `LedgerIcons.kt`): Clean header with circular search button, template count trailing text (`3 个`), `结算历史` tool row, stripped redundant filler captions, and borderless 22dp card styling across closeout & report screens.

## Quality Gate Evidence (Robolectric Native + Lint + Debug APK)
- Command: `.\gradlew.bat testDebugUnitTest lintDebug assembleDebug --no-configuration-cache`
- Unit & Compose UI Tests: **782 / 782 PASSED** (`0` failures)
- Android Lint (`lintDebug`): **0 errors**
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
  - Size: `15,486,696` bytes
  - SHA-256: `B2956521A99EB46C8214617F5B47D00B6BCD6143AB94E30DECF3B32665810CA7`
- Git Status: Uncommitted in working tree (awaiting explicit user approval for Gate 4 commit / tag / release).
