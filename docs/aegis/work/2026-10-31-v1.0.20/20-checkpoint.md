# Checkpoint

## Baseline

- Source: `E:\Program Files\Codex\2026-10-29\w\work\work-ledger`
- Version: `1.1.8 / versionCode 61`
- Tests: 541 tests / 106 suites in the current release gate
- Room v7, backup schema 8, CSV 17 columns
- Git repository is present but the worktree contains user-owned changes; use direct file edits and preserve existing generated outputs.

## Todo

- [x] Establish baseline and roadmap.
- [x] v1.0.11 appearance semantics.
- [x] v1.0.12 liquid glass rendering and shell cleanup.
- [x] v1.0.13 Miuix expansion and open-source licenses.
- [x] v1.0.14 recording/date/back-stack stability.
- [x] v1.0.15 calendar/holiday continuity.
- [x] v1.0.16 statistics/income/targets.
- [x] v1.0.17 settings/backup reliability.
- [x] v1.0.18 accessibility/device adaptation.
- [x] v1.0.19 performance/stability.
- [x] v1.0.20 release candidate.
- [x] v1.0 rename, project page and final packaging.
- [x] v1.0.0 and v1.0.1 release closeout.
- [x] v1.0.2 payroll settlement, record templates and automatic local backup.
- [x] v1.0.3 opt-in quick-entry switches and release packaging.
- [x] v1.0.4 to v1.0.8 shipped accessibility, safety and recovery improvements.
- [x] v1.0.9 global search and release packaging.
- [x] v1.1.0 monthly closeout assistant, Room v7, backup schema 7, screenshots and documentation.
- [x] v1.1.1 system/light/dark display modes, complete dark adaptation and low-risk scroll performance work.
- [x] v1.1.2 direct pending-item resolution, batch no-attendance confirmation, closeout grouping, build identity and 8-state theme matrix.
- [x] v1.1.3 statutory holiday pay, current-year date selection and backup schema 8.
- [x] v1.1.4 backup health, private safety points and bounded restore undo.
- [x] v1.1.5 CSV import preview, default-skip overwrite policy, safety point and bounded import undo.
- [x] v1.1.6 natural-month / pay-cycle goal period, legacy DataStore and backup defaults.
- [x] v1.1.7 single-profile export/import, new-profile default, replacement safety point and bounded undo.
- [x] v1.1.8 static shortcuts, app-lock/draft routing, median performance baselines and stress regression.

## Active slice

### v1.1.6 goal period — complete and packaged

- `GoalPeriodMode`, `GoalRange`, `MonthInsight.goalRange` and `UserSettings.goalPeriodMode` add an explicit target range
- income and hours targets can use the natural month or the configured cross-month pay cycle; natural month remains the default
- statistics target card and desktop widget use the same range and show the selected period label
- DataStore persists `goal_period_mode`; missing values and older backups safely resolve to `NATURAL_MONTH`
- 12-month matrix, leap/short-month boundaries, settings restart, widget, full/settings-only backup and UI regressions pass
- screenshot regression: `ledger-v116-goal-period.png`
- full gate passed: 527 tests / 101 suites, 0 failures, 0 errors, 0 skipped; lint clean; Debug and Release builds successful
- release APK: versionCode 59 / 1.1.6, no `INTERNET`, APK Signature Scheme v2 verified
- APK SHA-256: `48584642a0f9ae28946a515ea55cefe56f970e16d2bd32d066da8a93403c24d1`
- certificate SHA-256: `81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- build identity: `e68e20e0`; build time: `2026-11-12 16:47:07 +08:00`

### v1.1.7 single-profile migration — complete and packaged

- `ProfileArchive` schema 1 exports one work profile with records, templates, income settings, calendar overrides, holidays, adjustments and closeouts.
- The outer archive records source version, export time, profile summary, integrity counts, date range and payload SHA-256; the maximum supported archive size is 8 MB.
- Import defaults to a new isolated profile with new IDs and remapped cross-table references; name conflicts receive an “（导入）” suffix.
- Replacing the current profile requires an explicit mode and a complete private safety point; other profiles are never touched and a successful replacement supports one bounded undo.
- Calendar and holiday data use non-overlapping merge semantics and repeated imports are idempotent.
- App-lock PIN, pattern, recovery code, biometric state, recent-task protection and key material are excluded from the archive.
- Material and Miuix import sheets preserve mode selection, scrolling and confirmation semantics; screenshots are captured from the real bottom-sheet Dialog window.
- Room v7, backup schema 8, CSV 17 columns, three-page navigation and no `INTERNET` remain unchanged.
- Full gate passed: 537 tests / 105 suites, 0 failures, 0 errors, 0 skipped; lint clean; Debug and Release builds successful.
- Release APK: versionCode 60 / 1.1.7, no `INTERNET`, APK Signature Scheme v2 verified.
- APK SHA-256: `9791dcdbf9c74b0a54615aac0e986942c0fafe97306f810a12c2e224137f3228`.
- Certificate SHA-256: `81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`; build identity: `e68e20e0`; build time: `2026-11-12 18:15:15 +08:00`.

### v1.1.8 shortcuts and measured performance — complete and packaged

- Static shortcuts “记今天”, “补昨天” and “看统计” use stable explicit actions through the same cold/hot launch route.
- Record dates resolve from the device-local current day; “补昨天” crosses month boundaries and can read records outside the currently loaded month.
- Shortcut routing waits for app-lock configuration and unlock, and refuses to replace an open unsaved day editor.
- Statistics routing dismisses any day sheet and resets the statistics child route to HOME.
- Performance baselines now use three samples with median, version, SDK, OS, Java and source samples printed to JUnit XML.
- Baselines cover 100-record Room writes, two-year queries, 24-month insights, widget snapshots, DataStore slider writes, chart drag state and glass brush construction.
- No measured hotspot justified rewriting caches or chart implementation in this version.
- Screenshot regressions: `ledger-v118-shortcut-today.png` and `ledger-v118-shortcut-statistics.png`.
- Full gate passed: 541 tests / 106 suites, 0 failures, 0 errors, 0 skipped; lint clean; Debug and Release builds successful.
- Release APK: versionCode 61 / 1.1.8, no `INTERNET`, APK Signature Scheme v2 verified.
- APK SHA-256: `92df23d422ee82ed686a696826a3ca0777e77ca753cb6eea5ccc08ede2e3ed9d`.
- Certificate SHA-256: `81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`; build identity: `e68e20e0`; build time: `2026-11-12 19:13:05 +08:00`.

### v1.1.5 CSV import safety — complete and packaged

- `CsvImportPlan` classifies incoming rows as add, overwrite, same, skip or invalid and scopes previews to the current work profile
- existing dates default to skip; users must opt in per date and pass a destructive confirmation before overwrite
- the preview shows field mapping, safe defaults, duplicate-date reports and field-category differences without exposing note text
- a complete private safety point is created before writes; any snapshot failure cancels the import
- successful imports can be undone once while the restored snapshot still matches; later edits invalidate undo
- `CsvImportScreenshotTest` captures the real bottom-sheet dialog window, avoiding blank decor-view screenshots
- full gate passed: 514 tests / 99 suites, 0 failures, 0 errors, 0 skipped; lint clean; Debug and Release builds successful
- release APK: versionCode 58 / 1.1.5, no `INTERNET`, APK Signature Scheme v2 verified
- APK SHA-256: `3bd9972fdf1abd65c6381b5a1dfd044a0f3f1fde8c30b03de51b28df55416cb2`
- certificate SHA-256: `81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- build identity: `e68e20e0`; build time: `2026-11-12 16:08:43 +08:00`

### v1.1.3 statutory holiday pay — complete and packaged

- `HolidayPaySettings` adds an opt-in holiday multiplier from `1.00x` to `10.00x`, up to 750 selected dates
- the date picker only shows confirmed holidays for the current year; cross-year ranges are clipped and 2027 pending dates are excluded
- historical selections are preserved but are not shown in the current-year editor; the clear action only removes current-year dates
- count copy is split into current-year and global totals, and cross-month holidays receive month headings
- custom make-up-work overrides holiday pay; holiday pay otherwise takes priority over workday/offday overtime and fixed hourly overtime
- holiday multipliers flow through work hours, income previews, forecasts, closeout checks, day details, monthly/yearly reports and arbitrary-range reports
- settings search locates holiday pay; date chips expose `M月D日` TalkBack descriptions
- backup schema 8 stores holiday enabled state, multiplier and dates; schema 1–8, old JSON and encrypted backups remain readable
- Room v7, DataStore keys, CSV 17 columns, three-page navigation and no `INTERNET` remain unchanged
- 138 screenshots synced to `docs`; holiday comparison, date picker and eight-state theme matrix archived under `docs/github`
- full gate passed: 480 tests / 93 suites, 0 failures, 0 errors, 0 skipped; lint clean; debug and release builds successful
- APK: versionCode 56 / 1.1.3, minSdk 26, targetSdk 35, no `INTERNET`, APK Signature Scheme v2 verified
- APK SHA-256: `61ec2fde631b97591c3778ecaf9b7a96c4d165cb51587ec7d7dbf90ae2bfc69f`
- certificate SHA-256: `81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- build identity: `e68e20e0`; build time: `2026-11-11 22:26:45 +08:00`

### v1.0.3 quick-entry switches — complete and packaged

- record templates and shift-template application are independent opt-in settings
- both default off and fall back safely for old DataStore values and old backup JSON
- record-template save, selectors and management route are hidden while disabled; data is preserved
- shift-template management, rotation planning and historical records remain available
- settings search exposes both switches directly and keeps one-line copy
- Miuix off/on settings screenshots keep matching card, switch and text baselines
- full gate passed: 358 tests / 76 suites, 0 failures, 0 errors, 0 skipped; lint clean; debug and release builds successful
- APK is versionCode 46 / 1.0.3, minSdk 26, targetSdk 35 and has no `INTERNET`
- APK SHA-256: `4eef7df8645fd378c125a73fa88ae8c6a7dfaf7f4df99122b74146e7e23901ff`
- screenshots, release notes, QA checklist, handoff and source ZIP are generated
- final APK and source ZIP hashes are recorded in `记一笔-v1.0.3-校验值.txt`

### v1.0.11 — complete and packaged

- Full gate passed: 238 tests / 45 suites, lint clean, assembleDebug successful.
- Screenshot sync, release notes, QA checklist and handoff are complete.
- Independent package and delivery mirror generated.
- APK SHA-256: `3a1a10e59892ff4d2ace004583b770152826b6ffb078885213bebaf66362a922`
- ZIP SHA-256: `c4c6394f9e51759724100b03b0ca6d8290a2c13a70cad6d2c6aa9496f110c409`

### v1.0.12 — complete and packaged

- `LiquidGlassRenderQuality` (STANDARD / LIGHT) and pure resolver tests
- automatic light rendering on low-RAM, low memory class, power-save and reduce-motion
- standard/light draw-layer split for top bar, bottom bar and glass preview
- horizontal safe-area padding for top bar and floating bottom bar
- top-bar titles allow two lines without covering trailing actions
- experimental settings now show the active render tier and an immediate glass preview

Full verification passed:

- `testDebugUnitTest`: 243 tests / 46 suites, 0 failures
- `lintDebug`: no issues
- `assembleDebug`: successful
- APK: versionCode 34 / 1.0.12, no `INTERNET`
- APK SHA-256: `54bc03e206502e501c08c8b566b5fec652cfd696367ae89eaff550650cc35fbe`
- ZIP SHA-256: `5f94d436aebf7dec2c986631639e5b99fc2ec67bbf205aa6d64f8c82e560a281`

### v1.0.13 — complete and packaged

- single `MiuixExperimentRoot` and adapters for switch, slider, checkbox, text, search, dropdown and confirmation dialog
- settings, income, reminders, one-off income and encrypted-backup forms wired through the adapters
- offline open-source catalog, grouped search, license detail and bundled Apache-2.0 / EPL-1.0 / MIT texts
- transient license selection and a saveable profile back stack for multi-level and process-recreation navigation
- adapter state, catalog integrity, license screen and end-to-end navigation regressions added

Full verification passed:

- `testDebugUnitTest`: 248 tests / 49 suites, 0 failures
- `lintDebug`: no issues
- `assembleDebug`: successful
- APK: versionCode 35 / 1.0.13, no `INTERNET`
- screenshot sync, release notes, QA checklist and handoff are complete
- independent package and delivery mirror generated; v1.0.12 hashes remain unchanged
- APK SHA-256: `f241453b37008144e7edba210f650525c2fe53fbd911ecde8607df9da9f81d36`
- ZIP SHA-256: `00df08e9e02307085aefb8795fa5c7b4b5938e4807fee52f134df0650841935b`

### v1.0.14 — complete and packaged

- `DaySheetTarget` freezes NEW / EDIT / DETAIL / FUTURE when the sheet opens
- `DaySaveTracker` is idempotent per profile and date while allowing different dates concurrently
- save events include the profile and only dismiss the matching open date
- fields, note focus, temporary full-screen state and scroll position survive Activity recreation
- system back now closes the day sheet before navigation and clean reopen discards the draft
- timed entries that round down to zero cannot be submitted
- five consecutive backfills, duplicate save, recreation, clean reopen and back-dismiss regressions added
- full gate passed: 253 tests / 49 suites, 0 failures; lint clean; assembleDebug successful
- APK is versionCode 36 / 1.0.14, minSdk 26, targetSdk 35 and has no `INTERNET`
- screenshots, README, release notes, QA checklist and handoff are updated
- independent package generated; v1.0.13 hashes remain unchanged
- delivery mirror completed; all 64 v1.0.14 files match
- APK SHA-256: `8c34a431ec2f4c710f45c46c02c1c7d3c19baaa6871d96f6a7f910dbf375ebd7`
- ZIP SHA-256: `01f98310a9da2b518c1cdcead761e1fefd1d828db5de7aeb990b6c2622ab334c`

### v1.0.15 — complete and packaged

- holiday and custom-calendar boundaries, cross-year ordering and next-year pending state completed
- full gate passed: 260 tests / 51 suites, 0 failures; lint clean; assembleDebug successful
- APK is versionCode 37 / 1.0.15 and has no `INTERNET`
- screenshots, README, release notes, QA checklist and handoff are updated
- independent package and delivery mirror completed; v1.0.14 hashes remain unchanged
- APK SHA-256: `f510367313438f39b8fd9fbcc5c3f3c3477c7da929b6ec71a96508d3384c0e1d`
- ZIP SHA-256: `2da884e56ebc6ef0731223bc8d7d3e1b0523183238ed4992f24e900eb66ca0e0`

### v1.0.16 — complete and packaged

- fixed 12-month income matrix, cross-year pay-cycle, composition reconciliation and target-ring cap completed
- trend swipe coverage now crosses December and January in both directions
- full gate passed: 266 tests / 51 suites, 0 failures; lint clean; assembleDebug successful
- APK is versionCode 38 / 1.0.16, minSdk 26, targetSdk 35 and has no `INTERNET`
- screenshots, README, release notes, QA checklist and handoff are updated
- independent package and delivery mirror completed; all 64 v1.0.16 files match and older hashes remain unchanged
- APK SHA-256: `e93dcc344ba7932b1c68d454cc03ffc3b9811565c9589e0fe32f119a6323b2e1`
- ZIP SHA-256: `76b9075bfc600725abf6eba473c440bddfcd77a5b4748a27c256312a6b33b132`

### v1.0.17 — complete and packaged

- offline settings search, unified save states, settings-only backup and restore preview metadata completed
- complete restore now snapshots current Room and settings and reports successful or failed rollback separately
- CSV import now reports header mapping, ignored columns, skipped-row reasons and duplicate-date row numbers
- full gate passed: 281 tests / 55 suites, 0 failures; lint clean; assembleDebug successful
- APK is versionCode 39 / 1.0.17, minSdk 26, targetSdk 35 and has no `INTERNET`
- screenshots, README, release notes, QA checklist and handoff are updated
- independent package and delivery mirror completed; all 65 v1.0.17 files match and v1.0.16 hashes remain unchanged
- APK SHA-256: `cea032ceef2cb7e23ab76c6de5fa3deb56c4248a344036d73cbb19b9289f7727`
- ZIP SHA-256: `73d1ca67dbcc017089cd415c64c1bb464f8e4664948128c72ee11d2af4f0fcef`

### v1.0.18 — complete and packaged

- accessibility and adaptive-layout closeout completed for TalkBack semantics, 200% font, 320dp, landscape, split-screen, tablet and foldable window policies
- key navigation, calendar, chart, list and form targets now expose names, headings, selected/toggle state and 48dp touch targets
- semantic colors pass WCAG AA contrast regressions while the light card and single floating navigation shell remain unchanged
- full gate passed: 294 tests / 60 suites, 0 failures, 0 skipped; lint clean; assembleDebug successful
- APK is versionCode 40 / 1.0.18, minSdk 26, targetSdk 35 and has no `INTERNET`
- 74 build screenshots match `docs`; three new adaptive-layout screenshots are included in the release package
- screenshots, README, release notes, QA checklist and handoff are updated
- independent package and delivery mirror completed; all 68 v1.0.18 files match and v1.0.17 hashes remain unchanged
- APK SHA-256: `40a3acd849798978bf48f55b2cbee5eee0fb7edd8ea9b81f4841960e65fe5144`
- ZIP SHA-256: `c2f2b92862a3a575ca4b25437286bd3960daa7eae1ff68c7e20f95cbd1d9595d`

### v1.0.19 — complete and packaged

- main `LedgerUiState` no longer loads the full history or keeps a permanent search snapshot
- search and reports subscribe to full history only while their pages are open; widget preview queries the latest 7 days
- 100-record saves deduplicate and batch-read dates before one bulk REPLACE while preserving existing IDs and creation times
- chart preview month uses `derivedStateOf`; crosshair offsets are read during layout
- repeatable Room, DataStore, glass and 60/90/120 Hz chart-drag baselines added
- full gate passed: 302 tests / 61 suites, 0 failures, 0 skipped; lint clean; assembleDebug successful
- APK is versionCode 41 / 1.0.19, minSdk 26, targetSdk 35 and has no `INTERNET`
- 74 build screenshots match `docs`
- screenshots, README, release notes, QA checklist and handoff are updated
- independent package and delivery mirror completed; all 68 v1.0.19 files match and v1.0.18 / v1.0.17 hashes remain unchanged
- APK: 12,650,383 bytes; SHA-256: `80fcf1da828a834c33c1a8e962d2303682a5521c70f6ed57424d12cceb11c625`
- ZIP: 15,152,496 bytes / 249 entries; SHA-256: `a843e2ff816bcec48079021e6eecff78b5aa691e0caa000264820f21a1f990e9`

### v1.0.20 — complete and packaged

- Miuix remains an opt-in form-control layer; Record and Statistics screenshots are byte-identical with the switch off and on
- Profile differs only by the “Miuix enabled” settings subtitle
- full-width fields, 96dp constrained fields, segmented controls, pay-cycle rows and filled input text are aligned in both renderers
- income settings no longer use the “例如” placeholder; values stay vertically centred
- the shared segmented-control thumb now matches the 48dp row and keeps equal 2dp inset on all four sides
- liquid-glass controls collapse into a compact parameter row by default; top-bar opacity is removed and the top bar stays fixed
- bottom-bar and day-sheet opacity now run from 0% to 100% without a 40% floor; the sheet value is persisted and backed up independently
- the glass renderer adds a static frosted layer, cool haze and soft multi-stop reflections while retaining the LIGHT fallback
- repeated offline/network-permission copy was reduced to one data-boundary fact on the About page
- day editor half-sheet opens at 68% of available height
- final compatibility matrix passed for Room v1→v6, old DataStore values, JSON schema 1–6, encrypted backups, CSV fields and no `INTERNET`
- responsive checks passed for 320dp, 200% font, landscape, split-screen, tablet and foldable windows
- full gate passed: 313 tests / 66 suites, 0 failures, 0 skipped; lint clean; assembleDebug successful
- APK: versionCode 42 / 1.0.20, minSdk 26, targetSdk 35, no `INTERNET`
- 77 build screenshots match `docs`; all 67 release screenshot mappings exist
- APK: 13,697,745 bytes; SHA-256: `4822fb682708c700225312990c0cca88637bbd85291fcf268bfe538ab1674760`
- ZIP: 15,548,814 bytes / 255 entries; SHA-256: `a6d6a6039ff4abcaf16058e460ff60a3a43e0258964dc9807847ff25afbaa265`

### v1.0 — complete and packaged

- application renamed to 记一笔 across source, launcher label, widget and release artifacts
- versionName changed to `1.0` with versionCode 43
- new line-art launcher icon: light blue tile, deep-blue note page with ¥, amber pencil and motion ticks
- Settings → 关于 now lists 关于此项目 below 关于与隐私 as a peer destination
- About & Privacy uses the new app icon; its duplicate project row was removed
- Project page uses a large cat-only GitHub silhouette as a background, without a circular plate
- the cat fill is an animated blue/purple/pink gradient derived from the moving background palette
- project address, MIT license and open-source catalog are placed in the lower content area with responsive spacing
- no changes to Room v6, backup schema 6, CSV 17 columns or DataStore keys
- full gate passed: 317 tests / 67 suites, 0 failures, 0 skipped; lint clean; assembleDebug successful
- APK: versionCode 43 / 1.0, minSdk 26, targetSdk 35, no `INTERNET`
- APK: 13,770,751 bytes; SHA-256: `f8718687626b20d885e381f10032282a6ee4a42e8ece55539d7717ba92a676e6`
- source ZIP size and SHA-256 are recorded in the release checksum file
- final artifact names use the 记一笔 prefix

### v1.0 copy closeout — complete

- all secondary descriptions are limited to one line with `maxLines = 1` and ellipsis across settings, profile, income, reminders, backup, experimental settings, open-source and about pages
- every user-visible string ends without a full stop; the remaining `。` characters are comments only
- about 60 secondary strings were shortened to fit one line instead of hiding content behind an ellipsis
- top-bar titles keep a two-line cap while subtitles are fixed to one line; settings search results no longer prepend a section label
- Miuix on/off keeps identical text baselines, field widths and card alignment; no vertical text shift remains
- 78 page screenshots are mirrored to `docs`; 18 Miuix comparison screenshots are stored in `docs/miuix`
- full gate passed again after the copy changes: 317 tests / 67 suites, 0 failures, 0 skipped; lint clean; assembleDebug successful
- release notes, README, QA checklist and handoff were updated for this closeout

### v1.0.0 final closeout — complete

- versionName is `1.0.0`; versionCode remains 43
- deletion confirmations use the shared centered dialog on day edit, batch delete, work delete, shift delete and rotation clear paths
- the shared alert is constrained to 270–320dp, centers title/body/actions and keeps 48dp touch targets
- Miuix on/off keeps the same dialog structure and text baselines; only corner radius and surface styling differ
- the About Project repository row opens `https://github.com/Tuanzi010/Work-ledger`
- final quality gate passed: 321 tests / 68 suites, 0 failures, 0 errors, 0 skipped; lint clean; debug and release builds successful
- release APK is signed with the project keystore certificate `81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- release APK is 8,610,870 bytes; SHA-256 is `a5afd50da2a017e32521035c1cc04a3baa4e0ba4e75081d8df56a1f2fc9fc0ff`
- 79 page screenshots and 20 Miuix comparison screenshots are mirrored to `docs`
- final APK and source ZIP hashes are recorded in `记一笔-v1.0.0-校验值.txt`

### v1.0.1 custom overtime and automatic calculation — complete

- workday and offday custom overtime hourly rates are saved independently
- custom rate takes priority over the overtime multiplier; blank or zero falls back
- when a custom hourly overtime rate is active, its corresponding multiplier shortcuts and custom multiplier input are removed from the form; clearing the fixed rate restores them
- fixed overtime rate only affects overtime minutes, not normal hourly or monthly pay
- onboarding header uses the production app icon and adds an optional income setup step for hourly or monthly pay
- onboarding income values are carried through setup persistence, with skip and page-by-page back navigation
- new records default to automatic overtime; zero, presets and custom minutes remain selectable
- offday automatic overtime uses all recorded minutes; custom overtime accepts minute precision
- custom allowance and deduction rules support pay-cycle, attendance-day and one-time cadence
- statistics lists every active custom rule with its user-defined name, amount and cadence
- backup schema 6 stays compatible; missing fields load as zero or an empty list
- form and editor preview regressions added for the ¥25 × 2 hours case
- full gate passed: 335 tests / 70 suites, 0 failures, 0 skipped; lint clean; debug and release builds successful
- APK is versionCode 44 / 1.0.1, minSdk 26, targetSdk 35 and has no `INTERNET`
- release APK size is 8,643,638 bytes; SHA-256 is `8e4280961edd06a964a30dadf63ebff13a0d1f528cea695868987c448cd6dbf2`
- 82 page screenshots and 24 Miuix comparison screenshots are mirrored to `docs`
- source ZIP and checksum are recorded in `记一笔-v1.0.1-校验值.txt`

### v1.0.2 settlement, templates and automatic backup — complete

- payroll settlement snapshots freeze expected pay, line names and amounts; actual pay, paid date, note and difference are stored separately
- record templates restore status, shift, time mode, minutes, break, rounding, leave and overtime into the day editor
- settings includes a record-template management page with centered deletion confirmation
- automatic backup uses the system SAF directory picker and rolling alarms anchored to the last successful run
- backup rotation runs only after a new JSON has been written successfully; stale alarms do not write when the feature is disabled
- backup schema remains 6 and reads older files with empty planning fields and safe automatic-backup defaults
- target context, auto-backup screen and record-template screen include Miuix off/on screenshot regressions
- full gate passed: 352 tests / 76 suites, 0 failures, 0 errors, 0 skipped; lint clean; debug and release builds successful
- APK is versionCode 45 / 1.0.2, minSdk 26, targetSdk 35 and has no `INTERNET`
- release APK size is 8,725,582 bytes; SHA-256 is `3379b3a0f7ae7a7f34819ba34ef5434f134852fcd47d7f38bbf618d227c043ba`
- source ZIP is 40,343,116 bytes / 404 entries; SHA-256 is `78767bd3501b5a8d66ed8888a30186f6b9d012c298eb1888151843c17732dcb0`
- delivery contains 81 screenshots; ZIP excludes local properties, signing material and logs
- v1.0.0 and v1.0.1 artifacts remain immutable; current APK, ZIP, screenshots, QA and checksums are delivered separately

### v1.0.9 global search — complete

- Settings now has a dedicated global search covering work records, settings, record templates, shift templates and the offline open-source catalog
- Results are grouped and capped; records are ordered newest first and blank queries show an intro instead of a full dump
- Record-template results follow the quick-entry feature switch and cannot bypass a disabled management page
- Record results open the matching day detail, settings jump to their destination, and templates or licenses open their management or detail pages
- Added `GlobalSearchTest`, `GlobalSearchScreenTest` and the `ledger-global-search.png` screenshot regression
- Full gate passed: 397 tests / 84 suites, 0 failures, 0 skipped; lint clean; debug and release builds successful
- APK is versionCode 52 / 1.0.9, minSdk 26, targetSdk 35 and has no `INTERNET`

### v1.1.0 monthly closeout assistant — complete

- Added explicit-rotation-only today suggestions, cycle pending items, recorded-versus-projected income, immutable closeout versions and annual settlement history
- Added settlement CSV export and post-closeout automatic backup integration
- Added Room v7 `cycle_closeouts` storage and backup schema 7 while retaining schema 6 and CSV 17-column compatibility
- Fixed record-template remnants, reopened-version amounts, zero-minute historical cycles, deduction backup validation, empty-cycle navigation and Miuix 48dp switch height
- No-rotation case is now intentionally silent even when enabled record templates or stable historical records exist
- Added engineering regressions for planning, forecasting, closeout, settlement export, backup, migrations and Miuix/adaptive screenshots
- Full gate passed: 437 tests / 89 suites, 0 failures, 0 errors, 0 skipped; lint clean; debug build successful
- Custom calendar markers now outrank default workdays, rotation and official holidays in settlement conflict detection
- Statistics no longer duplicates the cycle pending section; the entry remains inside the payroll settlement card
- APK is versionCode 53 / 1.1.0, minSdk 26, targetSdk 35 and has no `INTERNET`
- APK SHA-256 is `5fb7bc6fb16311ab22d141f02ea2c8b21a47477d1f855d9f166a977c8dac4401`
- Release APK certificate SHA-256 is `81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- Source ZIP and checksum are recorded in `记一笔-v1.1.0-校验值.txt`

### v1.1.1 dark theme and scroll performance — complete

- Added `ThemeMode.SYSTEM / LIGHT / DARK`, persisted globally in DataStore under `theme_mode` and shared across work profiles
- Added optional backup `themeMode` while old JSON and schema 6/7 backups safely default to `SYSTEM`
- Added “显示模式” to Settings and global settings search, with accessible radio-style selection
- Adapted top bar, floating bottom bar, status/navigation bar, liquid glass, dialogs, income/shift/search/time-picker forms, Miuix controls and Project About to the resolved theme
- Added dark-aware glass base, frost, tint, border, highlight and selection brushes; low-memory, power-save and reduced-motion light rendering remains intact
- Added 48dp/12dp top-bar hysteresis to avoid repeated expand/collapse around one scroll threshold
- Isolated Project About color animation to its own drawing layer, paused while scrolling and under reduced motion, and reused glass brushes outside draw lambdas
- Removed the remaining fixed light dialog surfaces and added a dark teal-soft semantic color
- Added theme persistence, profile sharing, backup compatibility, picker interaction and dark screenshot regressions
- Final gate passed: 444 tests / 90 suites, 0 failures, 0 errors, 0 skipped; lint clean; debug assembly successful
- APK is versionCode 54 / 1.1.1, minSdk 26, targetSdk 35 and has no `INTERNET`
- Release APK SHA-256 is `E2C596E373211273D5E333E0292893E35F796F24E9F8A6DB040612F5CA87453C`
- APK certificate SHA-256 remains `81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- Generated 126 screenshots including five dark-mode regressions and synchronized them to `docs`

### v1.1.2 usability closeout — complete and packaged

- Calendar conflicts in the pending-items sheet now resolve in place with `MAKEUP_WORK`, `MARK_REST` or `EDIT_RECORD`; writes go through the calendar-override path after confirmation
- Missing-day items support select-all and a 62-day batch confirmation that creates only missing `REST` records; existing, future and out-of-cycle dates are skipped
- Batch confirmation is transactional and exposes Snackbar undo; `deleteIfUnchanged()` refuses to remove dates modified after confirmation
- Closeout checks now separate blockers from warnings and provide `全部 / 阻断 / 提示` filters with stable group counts and action labels
- About/Privacy and Project About show version, versionCode, build type, short commit and build timestamp; tapping copies the complete identity
- Added `tools/release-verify.ps1` to verify source/APK version parity, package name, absence of `INTERNET`, build metadata and APK signature
- Added `ThemeStateMatrixTest` for light/dark × Monet on/off × Miuix on/off; layout assertions and eight screenshots cover settings search/hero overlap
- Preserved Room v7, backup schema 7, CSV 17 columns, DataStore keys, three-tab navigation and offline-only behavior
- Full gate passed: 456 tests / 92 suites, 0 failures, 0 errors, 0 skipped; lint clean; debug and release assembly successful
- APK is versionCode 55 / 1.1.2, minSdk 26, targetSdk 35 and has no `INTERNET`
- Release APK SHA-256 is `8ec48463f521efacdb3e8811726cb029455573389c22455077f450578badbfda`
- APK certificate SHA-256 remains `81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- Build identity: `e68e20e0`; release verification returned `signatureVerified=true`

## Next step

1. v1.1.9 is the current release. Keep shortcut and performance scope frozen and fix only blocking defects.
2. Next planned slice is `v1.1.9 / 62`: establish `PayCycleSchedule`, monthly golden fixtures and internal weekly-pay matrices without exposing weekly UI.
3. Then proceed to `v1.2.0 / 63` for weekly-pay enablement, cross-month aggregation and full compatibility acceptance.
4. Real-device vendor acceptance remains explicitly pending: launcher shortcuts, cold start, refresh-rate scheduling, thermal stability, power, touch sampling, notifications, file pickers, biometrics and IME overlap.
5. Keep published v1.0.0 through v1.1.8 artifacts immutable; use a new version directory for future changes.

### v1.1.3 holiday pay and v1.1.4 backup assurance — complete and packaged

- v1.1.3 added user-selected statutory-holiday multipliers, current-year date filtering, cross-year retention and unified income/report/closeout handling; backup schema 8 remains compatible with schema 1–7.
- v1.1.4 added the six-state automatic-backup health model and reusable evaluators for pending items, closeout checks and data health.
- Enabling automatic backup or changing its directory now requests an immediate run; interval and retention edits do not create extra files.
- SAF failures are classified as missing directory, missing permission, insufficient storage, provider failure or unknown, with actionable user text.
- Complete, encrypted and settings-only restores now create a private atomic safety point before writing; the newest three points are retained.
- A successful restore exposes a one-shot undo. The undo first compares the complete post-restore data/settings snapshot and refuses to run if anything changed afterward.
- Healthy automatic backup suppresses the duplicate manual "backup may be expired" data-health item.
- v1.1.4 full gate passed: 507 tests / 96 suites, 0 failures, 0 errors, 0 skipped; lint clean; debug and release assemblies successful.
- APK is versionCode 57 / 1.1.4, minSdk 26, targetSdk 35 and has no `INTERNET`.
- Release APK SHA-256 is `4e3accc717a79192c4a26cce8326754b3fc808f72219b2fffa3b883973c140d1`.
- APK certificate SHA-256 remains `81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`; build identity remains `e68e20e0`.
- Room remains v7, backup schema remains 8 and CSV remains 17 columns.
- Next version remains `v1.1.5 / 58`: CSV import preview, default skipping of existing dates, explicit overwrite mode, safety point and undo.



## v1.1.9 周薪底座 — 已完成并打包（2026-11-12）

- 状态：完成，保留为 v1.2.0 前冻结线。
- 源码：`1.1.9 / versionCode 62`；Room v7；备份 schema 8；CSV 17 列。
- 新增统一 `PayCycleSchedule`，月度调度保持 1–31 日旧规则，周度调度固定 7 个自然日并支持自定义周起始日。
- `UserSettings.payCycleFor/Containing` 已统一经过调度器；跨年周期标签包含年份。
- 收入层支持 `scheduledWorkdayOverrides`，自定义调休优先于普通星期规则。
- 内部周薪计算覆盖日薪、折算时薪、半天带薪请假、节假日和固定加班工资，但未开放普通用户 UI。
- 质量门：553 tests / 108 suites，0 failures，0 errors，0 skipped；Lint 无问题；Debug/Release 构建成功。
- APK：9,057,062 bytes；SHA-256 `2984c16319bc019dad8a20b9d0b76314e8e3b6ce00b2f4ed392b2b6490a46b64`；证书 SHA-256 `81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`；build `e68e20e0`。
- 下一版本：`1.2.0 / 63`，正式开放周薪，并完成 schema 9、UI、全统计链路和全量发布验收。

## v1.2.0 周薪正式版 — 已完成并打包（2026-11-14）

- 状态：完成；源码与用户可见功能已收口，未发布到 GitHub Release。
- 源码：`1.2.0 / versionCode 63`；Room v7；备份 schema 9；CSV 17 列；包名 `com.workledger.app`。
- 周薪模式正式开放：首次引导、收入设置、主页、统计、报表、结算、预测、待处理、目标、收入调整、提醒、小组件和备份统一使用 7 天周期。
- 周薪配置包括税前周薪、周起始日（周一至周日）、计划工作日和折算时薪；时薪、月薪、周薪配置分开保存。
- 备份 schema 1–8 兼容；旧结算 `incomeMode` 可为空；CSV 17 列和无 `INTERNET` 保持不变。
- 修复：恢复预览/收入设置“每周周一”重复文案、周薪小组件固定按周一取本周、自然月报表跨周重复或漏算、周薪周期文案口径不一致。
- 全量质量门：581 tests / 110 suites，0 failures，0 errors，0 skipped；Lint 无问题；`assembleDebug` 和 `assembleRelease` 成功。
- Release APK：9,073,446 bytes；SHA-256 `5373c736858ee0eecac914108bf7240d973f89c90d69386f96cb18cf6d9ea0d0`。
- 源码 ZIP：位于 `outputs/v1.2.0`；SHA-256 见同目录 `记一笔-v1.2.0-校验值.txt`。
- 证书 SHA-256：`81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`；构建标识 `e68e20e0`；构建时间 `2026-11-14 21:37:35 +08:00`。
- APK 权限为 `POST_NOTIFICATIONS`、`RECEIVE_BOOT_COMPLETED`、`USE_BIOMETRIC` 及应用内部动态接收器权限，无 `INTERNET`；v2 签名校验通过。
- 产物目录：`outputs/v1.2.0`；文档：`docs/RELEASE-v1.2.0.md`、`docs/QA-v1.2.0.md`、`docs/HANDOFF-v1.2.0.md`、`docs/HANDOFF-FULL-v1.2.0.md`。
- 旧产物基线未覆盖：v1.1.9 APK SHA-256 仍为 `2984c16319bc019dad8a20b9d0b76314e8e3b6ce00b2f4ed392b2b6490a46b64`，v1.1.9 源码 ZIP SHA-256 仍为 `cdec8a6eb581ac88aab791a55de4a385f23009b0485bbffcef334222fa1eecb4`。
- 未完成：厂商真机帧率、功耗、触控、通知、生物识别、文件选择器、软键盘、横竖屏和折叠屏验收。
- 下一步：只修阻断缺陷；发布 GitHub/Release 需用户明确确认。
## v1.2.1 指定日期补贴 — 已完成并发布（2026-11-17）

- 源码：`1.2.1 / versionCode 64`；Room v7；备份 schema 10；CSV 17 列；包名 `com.workledger.app`。
- 自定义津贴/扣款新增「指定日期」计入方式，支持每月重复、多选月历、到达才计入（未来日期进「待到账」）。
- 备份 schema 10 新增可选 `dates` / `repeatMonthly`，schema 1–9 与加密备份继续兼容。
- 质量门：620 tests / 115 suites，0 failures，0 errors，0 skipped；Lint 无问题；Debug/Release 构建成功。
- APK：9,089,830 bytes；SHA-256 `141a1fd56e946744547cdeab5ae6ef831a379891a5db847bb0bbae8dd8012d03`；构建标识 `105b43a0`。
- GitHub Release：`v1.2.1`（APK + source.zip + SHA256.txt），tag 指向展示仓库提交 `39c4bdc`（沿用既有发布惯例）。
- 文档：`docs/RELEASE-v1.2.1.md`、`docs/QA-v1.2.1.md`、`docs/HANDOFF-v1.2.1.md`；产物：`outputs/v1.2.1`。

## v1.2.2 日薪模式 — 已完成并发布（2026-11-17）

- 源码：`1.2.2 / versionCode 65`；Room v7；备份 schema 10；CSV 17 列；包名 `com.workledger.app`。
- `IncomeMode.DAILY` 正式开放，四套收入配置分开保存；折算时薪 = 日薪 × 60 ÷ 标准工时分钟。
- 备份 schema 10 新增可选 `dailySalaryCents`，DataStore 新增 `daily_salary_cents`；结算来源哈希只在日薪生效时纳入。
- 质量门：649 tests / 118 suites，0 failures，0 errors，0 skipped；Lint 无问题；Debug/Release 构建成功。
- APK：9,089,830 bytes；SHA-256 `896e1437badbe3c3ab60bfa4376942009d99a9717d46353d121631999331cd38`；构建标识 `32f401ae`；无 `INTERNET`，v2 签名通过。
- GitHub Release：`v1.2.2` 已公开（2026-11-17 22:31 +08:00），tag 指向 `39c4bdc`，APK + source.zip + SHA256.txt 三个附件完整。
- 文档：`docs/RELEASE-v1.2.2.md`、`docs/QA-v1.2.2.md`、`docs/HANDOFF-v1.2.2.md`；产物：`outputs/v1.2.2`。
- 下一版本：`1.2.3 / 66`，按用户既定路线继续递增，只修阻断缺陷并延续每版质量门。



## v1.2.3 周薪口径与表达收口 — 已完成（2026-11-18）

- 源码：`1.2.3 / versionCode 66`；Room v7；备份 schema 10；CSV 17 列；包名 `com.workledger.app`。
- 统计页周薪分层口径：顶栏「本周 … · 11 月共 N 个周期 · 周薪」，月份卡片只写周期数，消除两行重复。
- 结算卡在周薪下带出完整 7 天范围；目标卡改显「自然月 · N 个计划日 · Xh」并补跨月分摊解释行。
- 收入设置五处单位后缀随模式切换（周薪「/ 周」「小时 / 周」）；副标题点明按周计算。
- 结算页与一次性收入周期选择器增加周序号（`weeklyCycleIndex`）。
- 报表月度对比与导出文本 / 长图标注「含跨月周分摊」；月汇总改为含津贴与扣款，与总计同口径。
- 修改周期边界且已有历史结算时弹出「周期会重新划分」确认；首次配置不打扰。
- 新增 `ui/PayCycleCopy.kt` 统一周期文案；新增 `buildCycleInsight`；删除 `buildInsight` / `buildGoalInsight` 死代码并改写 8 处测试入口。
- 新增 `PayCycleCopyTest`、`WeeklyProrationTest`、`WeeklyCycleIndexTest`、`IncomeCycleChangeDialogTest`、`WeeklyPayV123ScreenshotTest`、`WeeklyPayV123NarrowScreenshotTest`。
- 修复：顶栏与月份卡片重复、目标卡副标题截断、月汇总漏计津贴与扣款、跨月周无说明、改周期无提示。
- 质量门：700 tests / 124 suites，0 failures，0 errors，0 skipped；Lint 无问题；Debug/Release 构建成功。
- APK：9,089,830 bytes；SHA-256 `1c659f7e5b03a72cbc36241bb984abf8016514bdc9d32c70ab17d8e3db09f9ac`；构建标识 `c6dae91a`；无 `INTERNET`，v2 签名通过。
- 文档：`docs/RELEASE-v1.2.3.md`、`docs/QA-v1.2.3.md`、`docs/HANDOFF-v1.2.3.md`；产物：`outputs/v1.2.3`。
- 未发布：GitHub Release `v1.2.3` 待用户确认后再发；本版报表月汇总口径变更需在发布说明中写明。
- 下一版本：`1.2.4 / 67`，只修阻断缺陷并延续每版质量门；结算回溯周期上限继续暂缓。
