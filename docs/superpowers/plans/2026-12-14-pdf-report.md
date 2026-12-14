# PDF report Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Settings › Data › "PDF report" writes a light-themed PDF of charts, in two formats (medical, 2 pages / full, up to 7 pages), made on the phone.

**Architecture:** A pure report model in `core/report` (Kotlin, no Android, unit tested with made-up entries) built on the existing `core/stats` cycle rules. A drawing layer in `ui/report` turns the model into pages with `android.graphics.pdf.PdfDocument`, drawing charts on its `Canvas` with the app fonts and the light palette. Settings gets a row, a format choice, the existing unencrypted warning and a `CreateDocument("application/pdf")` save.

**Tech Stack:** Kotlin, Jetpack Compose, `android.graphics.pdf.PdfDocument`, JUnit 4. No new dependency.

**Spec:** `docs/superpowers/specs/2026-12-14-pdf-report-design.md`

## Global Constraints

- No new dependency, no INTERNET or ACCESS_NETWORK_STATE permission (`just gate` checks the merged manifest).
- The PDF is always light: colours are the light values of `Palette` (hard-coded light constants in the PDF code, never `Palette.*` getters, which follow the app theme).
- Fonts: `res/font/dm_sans.ttf` (body), `res/font/bricolage_grotesque.ttf` (titles).
- Text in the app language (EN/FR): every PDF string is a resource in `values/strings.xml` and `values-fr/strings.xml`; dates formatted with the app locale.
- A4 portrait: 595 × 842 PostScript points per page.
- Footer on every page: "OpenCycle · <period covered> · Estimates, not medical advice" + page number.
- File name: `opencycle-report-YYYY-MM-DD.pdf` (FR resource: `opencycle-rapport-YYYY-MM-DD.pdf`); no personal data in the file or its content (no name field).
- Cycle set everywhere: complete OK/CONFIRMED cycles from `statCycles(entries, confirmed)`; periods from `periods(entries)`; same `cycleStarts`.
- Medical window: cycles whose start is in `[today − 365 days, today]`. Full report: whole history.
- Alerts: `alerts(entries, today, settings.alertsDisabled, confirmed)`; disabled alerts stay out of the PDF.
- "Symptoms" for rankings and the heatmap: every tag except category `sleep` and the neutral options listed in Task 1; pain category listed first.
- Tests and screenshots use made-up data only. Never open files under `C:\Users\Syns\Downloads`.
- SPDX header `// SPDX-License-Identifier: AGPL-3.0-or-later` on every new file; code comments in English.

## Review Focus

1. A user with very little data (one period, or zero complete cycles): both formats must still produce a valid PDF, charts replaced by "Not enough data yet", no crash, no division by zero.
2. Cycles longer than 30 days and a cycle of 60+ days: heatmap "31+" column holds them; cycle-length chart axis stretches; nothing drawn outside the page.
3. Many custom or Clue categories (10+ categories, long option names): page 4 must not overflow the page; extra categories go to the next page or are cut with a visible "+N more" line.
4. App language French with phone language English (per-app language): the PDF must be in French; dates in French.
5. Data locked or unreadable (`repo.hasUnreadableData`) and a cancelled save dialog: same refusals as the CSV export, no empty file left behind.

---

### Task 1: Report model, medical format

**Files:**
- Create: `app/src/main/java/io/github/syns369/opencycle/core/report/Report.kt`
- Test: `app/src/test/java/io/github/syns369/opencycle/core/report/MedicalReportTest.kt`

**Interfaces:**
- Consumes: `statCycles`, `periods`, `Period`, `phaseOf`, `Phase`, `alerts`, `Alert`, `RecurringSymptom` (all in `core/stats`, internal visibility is fine: same module).
- Produces:
  ```kotlin
  data class CycleBar(val start: LocalDate, val length: Int)
  data class PeriodBar(val start: LocalDate, val light: Int, val medium: Int, val heavy: Int, val spotting: Int) { val length: Int }
  data class KeyFigures(val medianCycle: Int?, val shortest: Int?, val longest: Int?, val medianPeriod: Int?, val cycles: Int, val spread: Int?, val outside24to38: Int)
  data class MedicalReport(val from: LocalDate, val to: LocalDate, val figures: KeyFigures, val cycles: List<CycleBar>, val periods: List<PeriodBar>, val alerts: Set<Alert>, val symptoms: List<RecurringSymptom>)
  fun isSymptom(tag: String, option: String): Boolean
  fun medicalReport(entries: Collection<DayEntry>, today: LocalDate, confirmed: Set<LocalDate>, alertsDisabled: Boolean): MedicalReport
  ```

- [ ] **Step 1: Write the failing tests** in `MedicalReportTest.kt`, with a helper building made-up entries (period of 5 days every 28 days, flows medium/heavy/medium/light/light, `pain=[period_cramps]` on days 1–2, `mood=[irritable]` on day 26, `sleep=[ok]` every 3 days) over 18 months before `today = 2026-12-14`:
  - `figuresCoverLast12MonthsOnly`: `figures.cycles` equals the count of complete cycles started in the last 365 days (not 6, not 18 months); `medianCycle == 28`, `medianPeriod == 5`, `shortest == longest == 28`.
  - `periodBarsCountDaysPerIntensity`: each `PeriodBar` in the window has `medium == 2, heavy == 1, light == 2`, `length == 5`.
  - `alertsRespectSetting`: data made irregular (cycles 21 and 40 alternating) gives `Alert.IRREGULAR` with `alertsDisabled = false` and an empty set with `true`.
  - `symptomsExcludeSleepAndNeutral`: `sleep` never appears; `isSymptom("pain", "pain_free") == false`, `isSymptom("skin", "clear") == false`, `isSymptom("energy", "normal") == false`, `isSymptom("digestion", "ok") == false`, `isSymptom("pain", "period_cramps") == true`.
  - `painListedFirst`: `symptoms.first().tag == "pain"` even when `mood` is more frequent.
  - `tinyHistoryDoesNotCrash`: one period only → `cycles` empty, figures all null except `cycles == 0`.

- [ ] **Step 2: Run** `./gradlew.bat :app:testDebugUnitTest --tests "*MedicalReportTest*"`. Expected: FAIL (unresolved `medicalReport`).

- [ ] **Step 3: Implement** in `Report.kt`. Neutral options (return false from `isSymptom`): category `sleep` (all); `pain/pain_free`; `skin/clear`; `energy/normal`; `libido/normal`; any option `ok`, `none`, `good`, `fine`. Symptoms: phase-based like `recurring()` in `History.kt` but over the window's cycles, threshold `RECURRING_MIN_CYCLES`, filtered by `isSymptom`, sorted pain category first then by frequency, at most 8. Spread = longest − shortest in the window (null below 2 cycles).

- [ ] **Step 4: Run** the same command. Expected: PASS.

- [ ] **Step 5: Commit** `git add -- app/src/main/java/io/github/syns369/opencycle/core/report app/src/test/java/io/github/syns369/opencycle/core/report && git commit -m "PDF report: medical report model"`

### Task 2: Report model, full format

**Files:**
- Modify: `app/src/main/java/io/github/syns369/opencycle/core/report/Report.kt`
- Test: `app/src/test/java/io/github/syns369/opencycle/core/report/FullReportTest.kt`

**Interfaces:**
- Consumes: Task 1 types, `historyStats`, `YearStats`.
- Produces:
  ```kotlin
  data class CyclePoint(val start: LocalDate, val length: Int, val rollingMedian: Double)
  data class YearIntensity(val year: Int, val light: Int, val medium: Int, val heavy: Int, val spotting: Int)
  data class OptionCount(val option: String, val days: Int)
  data class CategoryCounts(val tag: String, val top: List<OptionCount>) // top 6, most days first
  data class Heatmap(val rows: List<Pair<String, String>>, val rowTotals: List<Int>, val shares: List<List<Double?>>) // 11 columns: 1–3 … 28–30, 31+; null = no logged day in that block
  data class YearDays(val year: Int, val flow: Map<Int, Flow>) // day of year -> flow
  data class FullReport(val from: LocalDate, val to: LocalDate, val daysLogged: Int, val periodDays: Int, val daysPerYear: List<Pair<Int, Int>>, val figures: KeyFigures, val cycles: List<CyclePoint>, val years: List<YearStats>, val intensity: List<YearIntensity>, val periods: List<PeriodBar>, val categories: List<CategoryCounts>, val heatmap: Heatmap, val calendar: List<YearDays>, val sleep: List<Pair<Int, Map<String, Int>>>, val mood: List<Pair<Int, Map<String, Int>>>)
  fun fullReport(entries: Collection<DayEntry>, today: LocalDate, confirmed: Set<LocalDate>): FullReport
  ```

- [ ] **Step 1: Write the failing tests** (same made-up data helper, moved to a shared `ReportTestData.kt` in the test package):
  - `rollingMedianOverSixCycles`: lengths 26,28,30,28,26,40,28 → the 7th point's `rollingMedian == 28.0`; the first point's equals its own length.
  - `heatmapBlocksAndOverflow`: a symptom on cycle day 1 of every cycle → column 0 share 1/3 (one of 3 logged days in block 1–3 when days 1–3 are logged); a 40-day cycle with a symptom on day 35 → value in column 10 ("31+"); at most 10 rows, ordered by total days.
  - `categoriesTopSixExcludeNeutral`: a category with 8 options gives 6 `top` entries; `sleep` absent; neutral options absent.
  - `figuresWholeHistory`: `figures.cycles == historyStats(...).cycleCount`, `shortest`/`longest` over all complete cycles.
  - `calendarHasEveryYear`: one `YearDays` per calendar year from the first to the last logged year, flows on the right day of year.
  - `emptyEntries`: `fullReport(emptyList(), today, emptySet())` returns empty lists and null figures without throwing.

- [ ] **Step 2: Run** `./gradlew.bat :app:testDebugUnitTest --tests "*FullReportTest*"`. Expected: FAIL.

- [ ] **Step 3: Implement** `fullReport` reusing `historyStats` for `years`, `statCycles`/`periods` for the rest. Heatmap share = days with the symptom / logged days in that block over complete cycles; rows = 10 symptoms (`isSymptom`) with most days inside complete cycles. Sleep/mood: per year, counts per option, only years with at least one log of that category.

- [ ] **Step 4: Run** the same command, then `./gradlew.bat :app:testDebugUnitTest`. Expected: PASS, whole suite green.

- [ ] **Step 5: Commit** `git commit -m "PDF report: full report model" -- <files>`

### Task 3: Labels outside Compose

**Files:**
- Modify: `app/src/main/java/io/github/syns369/opencycle/ui/log/Labels.kt`

**Interfaces:**
- Produces: `fun categoryLabel(res: Resources, categoryId: String): String`, `fun optionLabel(res: Resources, categoryId: String, optionId: String): String`. The existing `@Composable` versions call these with `LocalContext.current.resources` (behaviour unchanged).

- [ ] **Step 1:** Add the two functions using the same maps and `displayName` fallback; make the composables delegate.
- [ ] **Step 2: Run** `just gate`. Expected: exit 0 (no behaviour change; existing tests green).
- [ ] **Step 3: Commit** `git commit -m "Labels usable outside Compose" -- app/src/main/java/io/github/syns369/opencycle/ui/log/Labels.kt`

### Task 4: PDF drawing

**Files:**
- Create: `app/src/main/java/io/github/syns369/opencycle/ui/report/PdfCharts.kt` (chart primitives on `android.graphics.Canvas`)
- Create: `app/src/main/java/io/github/syns369/opencycle/ui/report/ReportPdf.kt` (pages)
- Modify: `app/src/main/res/values/strings.xml`, `app/src/main/res/values-fr/strings.xml` (`report_*` strings: page titles and subtitles, axis labels, legends, "Not enough data yet", footer, intensity names)

**Interfaces:**
- Consumes: `MedicalReport`, `FullReport`, `categoryLabel(res, …)`, `optionLabel(res, …)`, alert strings `stats_alert_*` and `stats_alert_hint`.
- Produces:
  ```kotlin
  enum class ReportKind { MEDICAL, FULL }
  fun writeMedicalPdf(out: OutputStream, report: MedicalReport, res: Resources, made: LocalDate)
  fun writeFullPdf(out: OutputStream, report: FullReport, res: Resources, made: LocalDate)
  ```

- [ ] **Step 1:** Implement chart primitives in `PdfCharts.kt` (each takes a `RectF` box and draws inside it only): key-figure tiles, vertical bars with value labels, stacked bars with legend, scatter + line with a shaded reference band, horizontal bars, heatmap with colour scale, year strips. Light colours as constants (background `#FBF7F3`, card `#FFFFFF`, ink `#231B22`, muted `#6B5E66`, line `#EDE4DE`, accent `#B23A5B`, fertile `#6FA493`; intensities light `#F2C4CF`, medium `#E0607E`, heavy `#B23A5B`, spotting `#9E2F4F` outline). Typefaces via `ResourcesCompat.getFont`.
- [ ] **Step 2:** Implement the pages in `ReportPdf.kt` following the spec's Content section; every chart checks its data and draws "Not enough data yet" when empty; page 4 continues on a new page when categories do not fit (Review Focus 3). Page 7 (sleep and mood) only when sleep or mood was logged on at least 10 days in total; otherwise the full report has 6 pages.
- [ ] **Step 3: Run** `just gate`. Expected: exit 0.
- [ ] **Step 4: Commit** `git commit -m "PDF report: drawing" -- <files>`

### Task 5: Settings entry and save

**Files:**
- Modify: `app/src/main/java/io/github/syns369/opencycle/ui/settings/SettingsScreen.kt`, `SettingsViewModel.kt`
- Modify: strings EN + FR (`settings_report`, `settings_report_sub`, `report_choice_medical`, `report_choice_medical_sub`, `report_choice_full`, `report_choice_full_sub`, `report_done`, `report_failed`, `report_file_name`)

**Interfaces:**
- Consumes: Task 4 functions, `repo.entries`, `repo.settings` (`confirmedCycles`, `alertsDisabled`), existing `canExport()`, `messages`.
- Produces: `fun exportPdf(uri: Uri?, kind: ReportKind, res: Resources)` in `SettingsViewModel` (same guards and cleanup as `export`; builds the model and writes on `Dispatchers.Default`/`IO`; sends `report_done` or `report_failed`).

- [ ] **Step 1:** Row under "Export unencrypted" (disabled-looking and refusing with the existing message when there is no entry). Tap → dialog with the two choices (title, subtitle each) → the existing unencrypted warning → `CreateDocument("application/pdf")` with the localized file name. `res` comes from `LocalContext.current.resources` in the screen so the app language applies (Review Focus 4). A progress indicator while writing.
- [ ] **Step 2: Run** `just gate`. Expected: exit 0.
- [ ] **Step 3: Commit** `git commit -m "Settings: PDF report (medical or full)" -- <files>`

### Task 6: Check on the emulator and document

**Files:**
- Modify: `docs/README.md` (feature, where the code lives), `docs/design.md` (one paragraph: report formats, windows, symptom rules)

- [ ] **Step 1:** On the `shots` AVD with the made-up Clue export (`ClueDemo.zip`, see `docs/README.md`), produce both PDFs in English, then switch the app to French and produce them again. Pull them with adb and render each page to PNG on the PC (PyMuPDF), look at every page. Expected: light pages, no text outside the page, French text and dates in the French files, "Not enough data yet" on a fresh install with one period.
- [ ] **Step 2:** Update docs; run `just gate`. Expected: exit 0.
- [ ] **Step 3: Commit** `git commit -m "docs: PDF report" -- docs/README.md docs/design.md`
