# Checkpoint

## Baseline

- Source: `E:\Program Files\Codex\2026-10-29\w\work\work-ledger`
- Version: `1.0.0 / versionCode 43`
- Tests: 317 tests / 67 suites at handoff
- Room v6, backup schema 6, CSV 17 columns
- No git repository; use direct file edits and preserve existing generated outputs.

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

## Active slice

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
- the About Project repository row opens `https://github.com/Tuanzi010/jiyibi-work-ledger`
- final quality gate passed: 321 tests / 68 suites, 0 failures, 0 errors, 0 skipped; lint clean; debug and release builds successful
- release APK is signed with the project keystore certificate `81dc25cd01bb510b1a851ba9003bb20a89befdceee3641e7531b791923039af6`
- release APK is 8,610,870 bytes; SHA-256 is `2556ebb7b954436484838b42c18ac6aaab8535ae727519d311a0ea2e01a4e29a`
- 79 page screenshots and 20 Miuix comparison screenshots are mirrored to `docs`
- final APK and source ZIP hashes are recorded in `记一笔-v1.0.0-校验值.txt`

## Next step

1. v1.0.0 is the current release. Only blocking defects may change source after packaging.
2. Real-device vendor acceptance remains explicitly pending: cold start, refresh-rate scheduling, thermal stability, power, touch sampling and IME overlap.
