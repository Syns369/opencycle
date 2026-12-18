# OpenCycle — project status

**OpenCycle**: a native Android menstrual cycle tracker (first for personal use, to be published for others). Data lives only on the phone, encrypted; encrypted backups go wherever the user chooses (Signal-like model, no server). Meant to replace Clue.

The root [README](../README.md) is the public page for future users. This file is the project status for development.

## Presentation videos (2026-12-15)

- `docs/assets/video/`: 32 s motion-design films, v1 renders: `promo-fr.mp4`, `promo-en.mp4` (1920x1080) and `promo-fr-telephone.mp4`, `promo-en-telephone.mp4` (1080x1920). Screenshots used are the made-up ones from `docs/assets/screens/` (English UI, also in the French films).
- Shown on the site (section `#video`, after the hero: EN film in English, FR film in French, `preload="none"` with a poster `poster-<lang>.jpg`, frame at 7.5 s) and in the root README (`poster-en-play.jpg` linking to the EN film on GitHub Pages).
- Made as code with VideoHub; sources outside the repo in `D:\VideoHub\films\opencycle-promo-{fr,en,fr-telephone,en-telephone}` (each has a STATE.md). Change and re-render there, then copy the new MP4 here.
- Sound: music "It's Love" by Michael Ramir C. (Mixkit #834, Mixkit Stock Music Free License) and CC0 recordings; full list in `audio/CREDITS.md` of each film folder. Re-read the Mixkit licence before publishing the videos on a store page.

## PDF report (2026-12-14, branch `pdf-report`)

- Settings › Data › **PDF report**: "For a medical appointment" (2 pages, cycles started in the last 12 months) or "Full report" (whole history, 6 pages, 7 with sleep and mood when logged on 10+ days, more when symptom categories overflow). Same unencrypted warning as the CSV/JSON export, then the system save dialog (`opencycle-report-YYYY-MM-DD.pdf`, FR `opencycle-rapport-…`).
- Spec `docs/superpowers/specs/2026-12-14-pdf-report-design.md`, plan `docs/superpowers/plans/2026-12-14-pdf-report.md`.
- Code: `core/report/Report.kt` (pure model, `MedicalReportTest`, `FullReportTest` with made-up data), `ui/report/PdfCharts.kt` + `ReportPdf.kt` (Android `PdfDocument`, charts drawn on its Canvas, A4, always light colours as constants, app fonts), `ui/report/ChartScale.kt` (axis ticks, `ChartScaleTest`), `SettingsViewModel.exportPdf`.
- The PDF uses the screen's `Resources` so it follows the app language. Checked on the `shots` emulator (made-up export): EN and FR, both formats, and an empty app (all charts "Not enough data yet", no crash). Drawing has no unit test (no Robolectric): check it visually after any change by pulling the PDF with adb and rendering it (PyMuPDF).
- Realistic test data: a made-up Clue export whose statistics follow a real one, built by a local script that reads the real export and prints only counts (script and output in the session scratchpad, never in the repo). Never render or view the real export itself.
- With a phone plugged in as well as the emulator, every adb command needs `-s emulator-5554`, or it waits forever.

## Renamed OpenClue -> OpenCycle, 1.1.0 (2026-12-14)

- Name changed because "Clue" is a registered trademark for the same kind of app. Store title FR "OpenCycle: règles hors ligne", EN "OpenCycle: period tracker".
- applicationId and Kotlin package are now `io.github.syns369.opencycle` (final once published). An install of the old `org.openclue` is a separate app: move data by backup + restore.
- Frozen on purpose (old backups stay readable, see `BackupFormatTest.keepsLegacyMagic`): file magic `OPENCLUE`, key labels `openclue-backup-v1`, `openclue-day-v1`, `openclue-settings-v1`. New backups are named `opencycle-….opencycle`; the restore picker accepts any file and checks the magic.
- GitHub release APKs are signed with a separate key (CN=Syns369, no personal data), not the Play upload key whose certificate carries the legal name: `just apk-github <version>` builds `D:/keys/release/opencycle-<version>.apk` with the `.properties` file named by the user env var `OPENCYCLE_GITHUB_SIGNING` (outside the repo). GitHub and Play installs cannot update each other (Play re-signs with Google's app signing key).
- Signing env var is now `OPENCYCLE_SIGNING`. Upload key created by the user, outside the repo; signed bundle copied to `D:\keys\release\opencycle-1.1.0.aab`.
- Play Console: personal developer account "Syns369" created, identity check pending (then phone check). Personal accounts need a closed test with 12 testers for 14 days before production.

## Release 1.0.0 (2026-12-13)

- `main` is version **1.0.1** (versionCode 2); 1.0.0 was the first release. The R8 release build was run on the phone (`just release-test`: release APK signed with the local debug key): setup, Clue import, log, stats, history, backup, restore with the phrase, no crash in logcat. Permissions: WAKE_LOCK, RECEIVE_BOOT_COMPLETED, FOREGROUND_SERVICE only.
- Play Store listing: `store/listing-en.md` and `store/listing-fr.md` (name, short and full description, lengths checked against Play limits). Graphics are generated by `python store/make_store.py` into `store/out/`: `icon-512.png`, `feature-<lang>.png` (1024x500), `screens/<lang>/NN-<name>.png` (1080x1920, captioned, from `docs/assets/screens/`; the raw 720x1600 shots are over Play's 2:1 limit). Fonts come from the promo film folder in VideoHub.
- Play Console state (2026-12-18): app created (`io.github.syns369.opencycle`, title "OpenCycle - Period Tracker"), internal test live with versionCode 3 (1.1.0), app content tasks done (privacy, no ads, IARC all ages, target 13+, data safety: nothing collected, health: period tracking + reproductive health, category Health & wellness). Store listing (en-US) done: texts from `store/listing-en.md`, graphics from `store/out/`, video https://www.youtube.com/watch?v=eLRUlsec3to (EN landscape film, unlisted). Listings fr-FR and fr-CA added (same texts and graphics, from `store/listing-fr.md` and `store/out/*/fr`). Closed test "Alpha" set up: versionCode 4 (1.1.1), all countries, testers = Google Group `opencycle-testers@googlegroups.com` (anyone can join, members hidden), feedback to the contact e-mail; advertising ID declared "No". Everything sent for review on 2026-12-18. Next: once approved, share the opt-in link, get 12+ testers to stay opted in for 14 days, then apply for production.
- Icon redrawn on 2026-12-18 by `python store/make_icon_dots.py` (writes `docs/assets/logo.svg` and both launcher drawables): same layout as the home-screen ring (day 1 at the top, period days 1-5 red, fertile window green around the bottom), dots enlarged to the biggest size without touching (r=2.4, day-1 and bottom dots r=2.9; were 2.6/3.4 and overlapped). A symmetric red zone was tried and dropped: it put period days before day 1. The promo films were re-rendered (v2) with it; versionCode 4 (1.1.1) is the first Play build with it.
- Play Store bundle: `just bundle` builds `app/build/outputs/bundle/release/app-release.aab`, signed with the upload key named by the env var `OPENCYCLE_SIGNING` (a `.properties` file outside the repo: storeFile, storePassword, keyAlias, keyPassword). The user creates the key; it never goes in git.
- App icon: adaptive icon "28 days" (mockup `Logo.dc.html`, option C): `res/drawable/ic_launcher_foreground.xml` (28 dots, period pink, fertile green), cream background, monochrome layer for themed icons. Original design, not derived from Clue's logo.
- Light and dark theme follow the phone's setting. `Palette` (ui/theme/Theme.kt) returns the light or dark colour from `Palette.dark`, set by `OpenCycleTheme` from `isSystemInDarkTheme()`; dark values come from the `*Sombre.dc.html` mockups (neutral greys #121212 / #1E1E1E, accent pinks and greens kept). Window background and system bars follow too (`values-night/themes.xml`, `SystemBarStyle.auto`). Checked on the phone in dark mode: welcome, home, log, calendar, statistics, settings.
- Settings › Appearance: **Theme** (follow the phone / light / dark, `Settings.themeMode`, applied in `MainActivity` through `isDark` and, on Android 12+, `UiModeManager.setApplicationNightMode` so the window and -night resources follow) and **Language** (follow the phone / English / Français). Language is Android's per-app locale (`ui/Language.kt`, Android 13+, kept by the system so it applies before the encrypted settings open; `res/xml/locales_config.xml`); below Android 13 the row and the wizard pill are hidden and the app follows the phone. The wizard's first screen has a language pill (mockup AssistantAccueil). All strings exist in English (values/) and French (values-fr/).
- 1.0.1 (versionCode 2): when the wizard ends with a folder and daily backup chosen, a first backup runs at once (`BackupScheduler.runSoon`; the daily one waits for charging). Home tells "no folder chosen" (NO_FOLDER) apart from "folder chosen, no backup yet" (NEVER). Bottom-bar tabs open on their base screen (no saved tab state), so Statistics no longer comes back on "Your whole history".
- Before publishing: Play Console account (created, verification pending), privacy policy (online, see below), Data safety form (no data collected, no network), health app declaration, store listing and screenshots.

## Status (2026-12-13)

- **v1 on `main`** (pushed 2026-12-13, branch `v1` kept). Tested on an Android 13 phone (MIUI) via adb: setup wizard, Clue import of a real multi-year export, home/log/calendar/stats/history/settings checked by screenshots. `just gate` passes; `just release` builds an unsigned minified APK (release build never run on a device yet).
- Device testing workflow: phone in USB debugging, `just install` (MIUI asks to confirm installs on the phone; enable "Install via USB"). Debug builds allow screenshots (FLAG_SECURE only in release). `adb shell pm clear io.github.syns369.opencycle` resets the app without reinstalling.
- **Next steps / open decisions**:
  1. PDF export of statistics over the whole history (Settings) — wanted, not designed yet.
  2. Real automatic backup to a chosen folder (Syncthing destination still to decide); Clue trademark check before publishing.
- Working rules decided with the user: every UI change starts from `docs/mockups/` (re-download from the artifact if it changed); subagents run on Opus, effort medium.
- Plan: [superpowers/plans/2026-12-12-opencycle-v1.md](superpowers/plans/2026-12-12-opencycle-v1.md). Design: [design.md](design.md).
- Mockups (Android, 6 screens): https://claude.ai/artifact/FmZUiBHqo8nT9Nj6tzXoZB — exact local copies in [mockups/](mockups/), the reference for every UI change.
- Name: **OpenCycle**. License: **AGPL-3.0-or-later**. Repository: https://github.com/Syns369/opencycle (public since 2026-12-14). Privacy policy page: https://syns369.github.io/opencycle/privacy-policy (GitHub Pages from `main` /docs: `docs/index.html` is the bilingual presentation site, no external resources; `docs/_config.yml` keeps the other docs off the site). Logo `docs/assets/logo.svg` (from `ic_launcher_foreground.xml`); screenshots `docs/assets/screens/` (720x1600) were taken on an emulator (AVD `shots`, Pixel 7 size, API 35) with a made-up Clue export, never real data. A bug seen there is fixed: theme colours used inside Canvas/drawBehind lambdas are read during composition and passed in (CycleRing, calendar disc and legend, wizard logo); read inside the draw lambda they stayed light after a switch to dark mode with the app open. The site is light only (no prefers-color-scheme).
- Language: public project in English; app in English and French (see design, "Languages").
- Research on prediction algorithms: [report](../reports/cycle-prediction-algorithms.md), applied in the design. Raw research notes in `research_notes/` are in French.
- Clue export format (reverse-engineered for the importer): [clue-export-format.md](clue-export-format.md).
- Third-party assets and licences: [CREDITS.md](../CREDITS.md).

## UI aligned with the mockups (2026-12-13)

- Every screen re-checked against `docs/mockups/`. Calendar: fertile window is a band behind the cells, logged days get a dot, neighbour-month days are greyed, and tapping a past day selects it for the day card ("Edit this day" opens the log). Statistics: vertical cycle-length chart (last 6), regularity card, symptom table, alert card. Settings: backup status card with "Back up now", single "Export unencrypted" row (dialog picks JSON or CSV).
- Press feedback follows each element's shape (clip before `clickable`/`selectable`): pill on chips and buttons, circle on arrows and calendar days, pill around the bottom-bar icon (overflowing the 22 dp icon slot so the bar layout does not change).
- Kept on purpose, unlike the mockups: calendar disclaimer line, Settings "Alerts" switch, no "Show my phrase", wizard structure. Stats table shows phase + days (the stats core has no per-day / per-cycle symptom timing).

## Statistics windows (2026-12-13)

- Tiles (median cycle, median period over the periods that start those cycles, shortest–longest) and the cycle-length chart use the last 6 complete OK/CONFIRMED cycles, the set the predictions use; subtitle "Over your last N cycles" (N ≤ 6).
- Regularity keeps the 12-month FIGO window (spread, median cycle-to-cycle difference, gate on `regularityCount` ≥ 3), with an "Over the last 12 months" line. Symptoms by phase use the last 12 stat cycles. Alerts keep their 6-month rules.
- Windows are parameters: `cycleStats(recentCycles = 6)`, `symptomsByPhase(symptomCycles = 12)`.

## Onboarding and recovery phrase (2026-12-13)

- First launch runs a 5-step wizard (`ui/setup/`): welcome (or restore a backup), recovery phrase, backups, Clue import, done. `Settings.setupDone` decides the start destination (setup until true). Step logic is the pure `setupReducer`.
- The recovery phrase is shown **once**, hidden until tapped, and is never stored (the old `phrase_sealed` row is deleted at startup). Settings only offers "Change phrase", which shows the new phrase once; leaving without confirming keeps `phraseSaved = false` and Home offers a new one.
- Restore through the wizard: the backup brings back the folder URI but not Android's access to it (lost when the app data is cleared). The Backups step checks the access (`rememberTreePermission`), says the folder must be chosen again, and keeps "Next" off until it is. Restore was tested on the phone 2026-12-13 (backup → `pm clear` → restore with the phrase): data, stats, settings and hidden categories came back identical.
- Today tab pops to Home (no saved/restored state), so it no longer lands on Settings.

## Whole history (2026-12-13)

- "Your whole history" screen (route `history`, `ui/stats/HistoryScreen.kt` + `HistoryParts.kt`), opened from the Statistics card; the Statistics tab stays selected and tapping it returns to Statistics. Data: `historyStats` in `core/stats/History.kt` (same complete OK/CONFIRMED cycles as Stats, grouped by the year of the cycle start).
- Per year: median cycle (dot) over a shortest–longest bar, median period bar, regularity gap with Regular/Variable pill (FIGO ≤ 7 days, years with 2+ cycles, newest first). Trend: first vs last year with ≥ 3 cycles (stable when |diff| ≤ 1). Over 9 years the charts scroll sideways, starting at the newest year.
- "What comes back most": top 3 (symptom, phase) by share of cycles with any entry in that phase window, one phase per symptom, seen in ≥ 3 cycles; "n out of 10" from 10 cycles on, exact below. Fewer than 2 years: tiles + a message instead of the yearly cards.
- The mockup's last line (PDF export from Settings) is left out until that export exists.

## Clue options at import (2026-12-13, branch `clue-import-options`)

- Known Clue categories and options have FR/EN labels (`core/model/ClueVocabulary.kt`, `res/values*/strings_clue.xml`, lookup in `ui/log/Labels.kt`). Stored values are unchanged (`brain fog`); lookups normalise spaces to underscores (`normId`). Unknown ids fall back to `displayName`.
- The import preview asks whether Clue's extra options go into logging ("Add them to my logging" / "Keep them for statistics only"). Data is imported either way and counts in stats. `Settings.clueOptionsShown` (default true) holds the answer; switch "Options from Clue" in Settings › Categories.
- Hidden Clue options still show on a day that has them (selected), so they can be unselected (`visibleOptions`). The options each import added to a custom category are recorded in `Settings.clueCustomOptions` (`withImportedClue`, `clueOptionsOf`): a user's own category, or her own options in a category Clue merged into, are never hidden. Imports made before that record count a category as Clue's only if its key is a Clue type and all its options are known Clue options. An import with no Clue extras asks nothing and keeps the stored choice.
- Design: [specs/2026-12-13-clue-import-options-design.md](superpowers/specs/2026-12-13-clue-import-options-design.md).

## Left to do

1. **Device test**: install on the phone in USB debugging mode (`just install`) and walk through the 6 screens, backup, restore, Clue import. Check logcat for `SecurityException` after scheduling the backup worker (ACCESS_NETWORK_STATE is removed from the manifest).
2. **Play Store**: identity check pending; then store listing (privacy URL above), closed test.
3. **F-Droid** submission.

Open questions:
- Destination of the test user's automatic backup (Syncthing to PC proposed).

## Backlog (decided, not built yet)

- **PDF export of statistics** (Settings): a report with charts over the whole history, to show a doctor. Generated on the phone with Android's PdfDocument / print system (no network), saved through the file picker.

## Toolchain (exact versions)

Gradle 9.9.4, AGP 9.5.3 (built-in Kotlin), Kotlin 2.5.0, JDK 17 (Temurin), compileSdk 36, targetSdk 36, minSdk 26, build-tools 36.1.0.
Libraries (from `gradle/libs.versions.toml`): Compose BOM 2026.02.01, activity-compose 1.13.0, navigation-compose 2.9.8, lifecycle 2.10.0, work-runtime-ktx 2.12.0, kotlinx-serialization-json 1.13.0, kotlinx-coroutines-android 1.9.0, documentfile 1.1.0, JUnit 4.13.2.
Newer Compose BOM 2026.12.00, navigation-compose 2.10.2 and lifecycle 2.11.1 need compileSdk 37+ (not installable here): raise them together with compileSdk.

## Build, test, install

Run `just --list`. Main recipes:
- `just test`: JVM unit tests.
- `just lint`: Android lint (errors fail).
- `just build`: debug APK (`app/build/outputs/apk/debug/app-debug.apk`).
- `just gate`: test + lint + build + no-INTERNET manifest check. Run before declaring work done.
- `just install`: build and install the debug APK on the connected phone via adb.
- `just release`: unsigned, minified release APK (`app/build/outputs/apk/release/app-release-unsigned.apk`).
- `just release-test`: release APK signed with the local debug key, installed on the phone (device test of the R8 build only).
- `just bundle`: signed Play Store AAB (needs `OPENCYCLE_SIGNING`).
- `just permissions`: lists the permissions of both APKs with aapt2 (builds both first) and fails on INTERNET or ACCESS_NETWORK_STATE. Expected: WAKE_LOCK, FOREGROUND_SERVICE, RECEIVE_BOOT_COMPLETED, plus OpenCycle's own DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION.

Requires JDK 17 and the Android SDK pointed to by `ANDROID_HOME` (the justfile falls back to `%LOCALAPPDATA%\Android\Sdk`) (platform 36, build-tools 36.1.0).

## Development context

- Android Studio (SDK + emulator) on the developer's PC; a phone in USB debugging mode for testing.
