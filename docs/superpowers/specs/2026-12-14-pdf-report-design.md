# PDF report — design (2026-12-14)

## Intent

Let the user turn what she has logged into a PDF of charts, made on the phone, with nothing sent anywhere. Reference: a hand-made 8-page report built from a real Clue export (not in the repo): key figures, cycle lengths, periods, most logged symptoms, when symptoms come in the cycle, a yearly period calendar, sleep and mood.

Two uses, so two formats:

- **For a medical appointment**: short (2 pages), the last 12 months, the facts a doctor, gynecologist or midwife asks for.
- **Full report**: the whole history, for herself.

## Goals

- Two formats, chosen when exporting.
- Charts readable on screen and printed (A4).
- Same cycle rules and alerts as the app's Statistics and History screens; figures are computed over the window each format states (see Calls below).
- Works offline. No new permission, no new library.

## Non-goals

- No pages on IUD and weight: the app does not record an IUD date or weight. (The reference report has them; they are left out.)
- No sharing button or email: the user saves the file, then does what she wants with it.
- No customisation of pages or colours.

## Anti-goals

- A diagnosis or anything that reads like one. Wording stays the app's ("talk to a health professional"), with the footer "Estimates, not medical advice".
- Personal data in the file name or a name field in the PDF.
- A dark PDF: **the PDF is always in the light theme**, whatever the app theme (user decision).

## Constraints

- No INTERNET permission (checked by `just gate`).
- The PDF is not encrypted: the same warning as the CSV/JSON export, before the save dialog.
- App language (English or French) and its date formats; app fonts (`res/font/dm_sans.ttf`, `bricolage_grotesque.ttf`) and the light palette (`Palette` light values).
- No screenshots of real data in debug builds; tests and screenshots use made-up data only.

## Approaches considered

1. **Android `PdfDocument` + charts drawn on its `Canvas`** (chosen). Built into Android, vector output (sharp when printed), no dependency, full control of the look. Cost: each chart is drawn by hand.
2. **Render Compose screens to bitmaps, put them in a PDF.** Reuses the UI, but raster (blurry in print), heavy files, and the PDF would follow the screen theme and size.
3. **A chart library (MPAndroidChart, Vico) drawn into the PDF.** Less drawing code, but a new dependency, their look rather than the app's, and drawing them off-screen into a PDF canvas is not their intended use.

Approach 1: the app's look, small and sharp files, nothing new to trust.

## What the user sees

Settings › Data › **PDF report** (under "Export unencrypted"), subtitle "Charts of your data, not encrypted". Disabled with no logged day.

Tapping it opens a choice:

- **For a medical appointment** — "2 pages, last 12 months"
- **Full report** — "Your whole history"

Then the existing "not encrypted" warning, then the system save dialog with the name `opencycle-report-YYYY-MM-DD.pdf` (FR: `opencycle-rapport-…`). While building: a progress indicator; then "Report saved" (or an error message).

## Content

Every page: title, one-line subtitle, A4 portrait, footer "OpenCycle · <period covered> · Estimates, not medical advice" and the page number. Header of page 1: report title, period covered, date made. A chart with too little data shows "Not enough data yet" instead of an empty chart; the medical format always keeps both pages.

### For a medical appointment (last 12 months, 2 pages)

1. **Cycles**: key figures (median cycle, shortest–longest, median period length, number of cycles, regularity as on the Statistics screen); length of each cycle as bars with the medical reference band 24–38 days; the app's current alerts, worded as in the app.
2. **Periods and symptoms**: each period of the 12 months (length, days per intensity); the most frequent symptoms with when they come ("cramps: mostly days 1–3, 6 cycles out of 8"), pain first.

### Full report (whole history, up to 7 pages)

1. **Summary**: key figures (days logged, cycles, median cycle, median period, shortest–longest, days of period); days logged per year.
2. **Cycle lengths**: each cycle as a point with a rolling median of 6 cycles and the 24–38 band; distribution of lengths; per year shortest/median/longest.
3. **Periods**: days per year by intensity (stacked); length of each period over time.
4. **Most logged symptoms**: one small bar chart per category (top 6 options by days), built-in, custom and Clue-kept categories alike.
5. **When symptoms come in the cycle**: heatmap, the 10 most logged symptoms × cycle days in 3-day blocks (1–3 … 28–30), share of logged days.
6. **Periods, year by year**: one strip per year, one cell per day, coloured by flow.
7. **Sleep and mood**: only if logged on enough days; sleep (bad/OK/good) and mood options per year.

## Decided

- Two formats, contents above; light theme only; app fonts and colours; approach 1.
- Same cycle definitions and thresholds as `core/stats` (no second definition).

## Calls made in review (author's calls, open to correction)

1. **Medical figures cover the cycles started in the last 12 months** (the title says so), not the Statistics screen's last 6 cycles. Same cycle set and rules as `core/stats` (complete OK/CONFIRMED cycles); a new aggregation over that window.
2. **Two ways of placing symptoms, each reusing or extending core once:** the medical page uses the app's phases (period / mid-cycle / premenstrual) and counts cycles, like the History screen ("mostly during the period, 6 cycles out of 8"). The full report's heatmap uses cycle days in 3-day blocks and the share of logged days; this is a new core function on the same cycle set.
3. **Heatmap columns 1–3 … 28–30 plus "31+"**; only complete OK/CONFIRMED cycles.
4. **Alerts turned off in Settings stay off in the PDF**: it is her choice (pregnancy, contraception, postpartum).
5. **"Symptoms" for rankings** = options of every category except sleep, and except neutral options (Clue `pain_free`, "none", "OK", "clear" skin, normal energy and the like). Mood, energy, libido and discharge count. "Pain first" means the whole pain category, listed before the others.
6. **Full report figures cover the whole history** (`historyStats`, plus shortest and longest cycle added there).

## Left to the builder

- Code layout (a pure report model in `core`, unit tested with made-up data, and a drawing layer), chart sizes and spacing on A4, exact thresholds for "enough data" per chart, colours for intensity levels within the light palette, how the file is written (background work and error handling).
