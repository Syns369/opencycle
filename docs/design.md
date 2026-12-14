# OpenCycle: design

Name chosen: **OpenCycle** (2026-12-12). May be published later (see "Open questions": trademark).

Status: **approved** (Android version, 2026-12-12). Nothing is coded yet.

## Why

The first user tracks her period with Clue. Her health data goes to a third party that can use it (model training, resale). The goal: an app of her own, just as convenient, whose **data nobody else can read**, publishable later for other people, and with no loss of history if she changes or loses her phone.

**Change on 2026-12-12**: the web app hosted on a server was dropped in favour of a **native Android app**. Data stays on the phone; encrypted backups go wherever the user chooses (Signal-like model, no server of ours). Reason: accessibility (anyone can install it from the Play Store, no VPN and no server to run).

## Goals

- Native Android app (APK), published on the Play Store, also as a direct APK (and on F-Droid, possible thanks to the AGPL). iOS later, not in v1.
- Data on the phone only, encrypted. Works offline by design.
- Daily log in a few taps: flow (none, spotting, light, medium, heavy), pain, mood, energy, sleep, skin, libido, discharge, free note. Categories can be shown/hidden, and custom categories added.
- Home: cycle ring, "Day N", predicted period (range), estimated fertile window, big "Log today" button.
- Calendar: past and predicted periods, fertile window; tapping a day opens its log (past days included).
- Statistics: cycle and period length, regularity, recurring symptoms by phase.
- Encrypted backup: one-off ("Back up now") or automatic, to a folder or service chosen by the user; restore on another phone with the recovery phrase.
- Import of Clue history; readable export (JSON + CSV) on demand.

## Non-goals (v1)

- Multiple users, sharing with another person, live sync between two devices.
- iOS / iPad.
- An OpenCycle server: there is none.
- AI (planned later via OpenRouter: it would need the Internet permission, enabled only if the user asks for it).
- Contraception: predictions are estimates, shown as such, never as a method.

## Anti-goals (failure even if "it works")

- Health data readable in plain text outside the phone (backups, Google automatic backup, logs).
- Any network request at all: in v1 the app **does not request the Internet permission** (anyone can check it on the Play Store / F-Droid listing).
- A tracker, an analytics or ads library, Google Play Services.
- A log entry lost without the user knowing (backup never made, or failing without an alert).
- An app more annoying than Clue day to day (code at every launch, "Send" button…).

## How Signal does it (model we follow)

- Signal **does** have servers, but only to relay encrypted messages; history exists only on the phones.
- Signal's Android backup: an encrypted file written every day to a folder chosen by the user, protected by a 30-digit code shown once. To switch phones: direct transfer between the two devices, or that file + the code. Since 2025 Signal also offers an encrypted backup on its servers, with a recovery key.
- OpenCycle does the same with no server at all: encrypted file + recovery phrase, to the place the user chooses.

## Decisions

### Technical
- **Kotlin + Jetpack Compose**, Android 8.0 and later (minSdk 26). Local SQLite database. No network dependency, no Google Play Services.
- `android:allowBackup="false"` and empty data-extraction rules: Google's automatic backup and device transfer copy nothing. Only OpenCycle's own backup exists.
- No Internet permission. Backups go through Android's file picker (Storage Access Framework), which writes to the chosen folder or service without the app needing network access.
- Reminders (later): local notifications, no server.

#### Decisions taken during implementation (2026-12)
- **Plain `SQLiteOpenHelper`, not Room**: two tables of encrypted blobs, so no annotation processing is needed.
- **compileSdk 36**, with library versions pinned accordingly (Compose BOM 2026.02.01, navigation-compose 2.9.8, lifecycle 2.10.0): newer releases require compileSdk 37+. Raise them together.
- **Lint is part of the gate** (`just gate` = test + lint + build + no-INTERNET manifest check). Lint errors fail the build.
- **Backups are written directly under a unique name**, guarded by a process-wide lock. No temp file and rename: some SAF providers cannot rename.
- **Symptom statistics use 3 phase windows** (see Statistics) with a minimum sample: a symptom is shown only with at least 3 hits and 5 logged days in the window.
- **Custom categories and options** are created from Clue imports (categories and values not in the built-in set are kept, not dropped).

### Encryption (Android Keystore + javax.crypto, no library)
- **Master secret**: 32 random bytes created on first launch. Kept on the phone wrapped by a non-exportable **Android Keystore** key (hardware-backed when the phone supports it). Below, "the key" = this master secret.
- **Local data**: each day = one block encrypted with AES-256-GCM using a key derived (HKDF-SHA-256) from the master secret; the date is the associated data so a block cannot be moved to another day. Settings and custom categories: a separate block. No code at launch (unlocking the phone is enough); optional fingerprint lock later.
- **Recovery phrase**: **6 words** drawn at random from a 7,776-word list (≈ 77 bits; 6 rather than 5 because backup files may end up in a cloud). One word list per app language (English, French). **Shown once only** (decided 2026-12-13): hidden behind a "Show my recovery phrase" button during setup, to be kept in a password manager or on paper, then never viewable again — it is not stored on the phone. "Print" button (Android's print system, which can also save as PDF; no network) and "Copy" button.
- **Backup file** `.opencycle`: header (version, 16-byte salt, iterations) + master secret encrypted with a key derived from the phrase (PBKDF2-HMAC-SHA-256, 600,000 iterations), then the body sealed as **one** AES-256-GCM payload (key derived from the master secret, the header as associated data) holding the settings and every day's encrypted block with its date. Nothing but the header is in clear: no dates, no per-day sizes. Unreadable without the phrase, wherever it is stored.
- **Restore** (new phone, reinstalled app): pick the file, type the 6 words → same master secret, the whole history comes back.
- **Change phrase**: the master secret is re-wrapped; the new phrase is shown once; older backups can still be opened with the old phrase (said on screen). Automatic backups pause until the new phrase is confirmed.
- **Compromised phrase**: new master secret, everything re-encrypted, old backups to be deleted.

### Languages
- **Public project in English** (decided 2026-12-12): README, docs, code, comments, commit messages, issues, main Play Store listing. Conversations with Claude stay in French.
- **App in English and French** from v1: a single app, strings translated with Android resources (`values/strings.xml` in English, `values-fr/strings.xml` in French), language following the phone's. On the Play Store: one listing translated into both languages (not two apps).

### First-launch setup (decided 2026-12-13)
Before reaching the app, a setup wizard: 0) welcome — "Set up OpenCycle" or "Restore a backup"; 1) recovery phrase (hidden until tapped, Print/Copy, "I have saved it" checkbox); 2) backups — choose a folder and turn on the daily automatic backup, or later; 3) import from Clue, or skip; 4) done. Restoring skips steps 1 and 3. The app opens on Home only once setup is done.

### Daily log
- Saved locally on every tap; "Saved" is shown. No "Send" button.

### Backup and transfer
- **Back up now**: writes a dated `.opencycle` file wherever the user chooses (Downloads, USB drive, Drive, Nextcloud…).
- **Automatic backup** (optional, set up on first launch): every day, or after each change, to a folder chosen once; keeps the last 10 files. Example destinations: a folder synced by **Syncthing** to a PC (peer-to-peer, no server, closest to the original idea), a Nextcloud folder, or Google Drive (the file stays encrypted).
- **Alert** if the last successful backup is more than 7 days old, or if the folder is no longer reachable.
- **Switch phones**: latest file + phrase. Later (not v1): direct phone-to-phone transfer via QR code and local Wi-Fi.
- First use: automatic backup to a Syncthing folder synced with the developer's PC (to be confirmed).

### Predictions
Sources and figures: [research report](../reports/cycle-prediction-algorithms.md) (2026-12-12). No published algorithm does clearly better than a median; the effort goes into handling missed logs, the margin and lateness. Thresholds are design choices, not clinically validated.

- **Period start** = first day with light flow or more (spotting does not count) after at least 10 days without flow. **Cycle** = from the 1st day of one period to the next.
- **Dates**: stored and compared as integer day numbers (days since an epoch), in Kotlin `LocalDate.toEpochDay()`, never as local times (daylight-saving shifts).
- **Predicted length**: median of the last 6 retained cycles, pulled toward 29 days when there are few cycles: μ = (n·median + 2·29) / (n + 2).
- **Doubtful cycles** (probably a missed log):
  - excluded outright: > 90 days or < 15 days;
  - flagged: difference from the previous cycle > median difference + 10 days, or length ≈ 2 to 3 × the median (±20 %);
  - a flagged cycle triggers a question ("did you forget to log a period?") rather than a silent exclusion; manual exclusion possible.
- **Margin**: ±max(2, round(1.4826 × MAD)) days; shown as "between X and Y", never a single date.
- **Little history**: 0 cycles → no date; 1–2 cycles → "provisional" prediction, margin ±3–4 days; ≥ 3 cycles → normal prediction.
- **Late**: predicted date passed → "N days late" + question about a missed log; new estimate from past cycles longer than the current day.
- **Ovulation**: next period − 13 days, shown as a range (same margin).
- **Fertile window**: from (earliest ovulation − 5) to (latest ovulation + 1). Permanent notice "estimate, not contraception".
- **Later (not v1)**: temperature and ovulation (LH) tests as optional categories. Temperature: "3 over 6" rule (Sensiplan, reimplemented from the specification); positive LH → ovulation ≈ next day; next period = ovulation + the user's own luteal phase. The only signal with a measured gain (error 1.90 → 1.70 days).
- **Clue's algorithm**: not published; calendar method of the same kind. Planned test: replay the user's past cycles (Clue import) and measure our method's error in days.

### Statistics
- Median, minimum and maximum cycle length; median period length.
- Regularity: difference between the shortest and longest cycle over 6 and 12 months, compared with the FIGO reference (≤ 7 days from age 26 to 41, ≤ 9 days from 18 to 25 and 42 to 45); number of cycles outside 24–38 days.
- Variability: median difference between two consecutive cycles ("very variable" above 9 days).
- Symptoms by phase, from 3 cycles on: aligned on the start of the period (flow, cramps) and backwards from the next period (premenstrual symptoms). Frequency = days with the symptom / days with any log. Presented as personal patterns, not norms.

### Alerts (no diagnosis)
- Over the last 6 months, criteria taken from Apple: ≥ 17 days between the shortest and longest cycle; only 1 or 2 periods; periods of 10 days or more at least twice; spotting in at least 2 cycles.
- Each alert first asks the user to check her logs, then "if this persists, talk to a health professional". Can be turned off (pregnancy, contraception, postpartum).

### Reusable code
- Directly in Kotlin/Java: **Mensinator** (Kotlin, MIT, Android): model for the personal luteal phase and Android architecture; **Periodical** (Java Android, GPL-3.0+): cycle calculations.
- To port from JavaScript: cyclia (MIT) for statistics and the margin; drip and sympto (GPL/AGPL) for prediction and symptothermal rules. All reusable thanks to OpenCycle's AGPL, keeping their copyright notices.

### License
- **AGPL-3.0-or-later** (decided 2026-12-12). Goal: OpenCycle stays complete and open, anyone can host or redistribute it, and nobody can make a closed version. Commercial use is allowed by the AGPL, but any modified version must publish its source. A "non-commercial" license was rejected: it is not open source and would prevent reusing GPL/AGPL code.
- In the repository: a `LICENSE` file (AGPL text), a license header in each source file, credits for reused code in a `CREDITS` file.

### Import / export
- Clue import: the Clue export file is read on the phone and converted. Exact format to be checked on a real export before coding the importer.
- Readable export: full JSON + CSV, in plain text, on demand only, with a warning ("this file is not encrypted").

### Publishing
- Play Store: Google developer account (one-time $25), privacy policy, "Data safety" form (no data collected), health apps declaration. A recent personal account must first run a closed test with testers for 14 days (Google rule; number of testers to check at publishing time).
- Also: signed APK in GitHub releases, and F-Droid (reproducible build, AGPL).

### Design
- Mockups v2 for Android: home, daily log, calendar, statistics, first launch (6 words, print/copy), settings and backups. A look of its own, not a copy of Clue.

### PDF report (2026-12-14)

Two formats made on the phone, nothing sent anywhere. Medical: key figures, cycle lengths with the 24–38 day band, alerts (left out when turned off in Settings, said so), each period by flow, symptoms that come back (phase-based, counted in cycles, as on the History screen). Full: summary, cycle lengths with a 6-cycle rolling median, periods per year by flow, most logged options per category, a heatmap of the 10 most logged symptoms by cycle day (3-day blocks, then 31+), a year-by-year period calendar, sleep and mood. "Symptoms" leave out sleep and neutral answers (pain_free, clear skin, normal, ok, none, good, fine, ok/good hair, no sex today), compared on normalised ids since Clue categories are stored under their display name; pain comes first. Full report charts (revised 2026-12-14 on a realistic made-up history): cycle-length histogram with the median, per-year box plots (Tukey hinges), period lengths joined by a line, one shared scale for all symptom bars, heatmap scaled to its own maximum with a colour legend, sleep coloured bad→good, mood as the yearly share of positive / neutral / negative feelings (custom moods left out: their valence is unknown), and a "How to read this report" note on page 1. Same complete OK/CONFIRMED cycles as the statistics. The PDF is always light and not encrypted. No IUD or weight pages: the app records neither.

## Left to the developer
Gradle project structure, Room schema (`days(date, encrypted_content, updated_at)` + `settings`), exact `.opencycle` file format, word lists, tests (encryption round-trip, backup → restore, predictions), `just` recipes (build, tests, install on the phone via adb).

## Open questions
- Destination of the test user's automatic backup (Syncthing to the PC proposed).
- Trademark: "Clue" is the registered name of BioWink's app. Fine for private use; before publishing, check or rename.
