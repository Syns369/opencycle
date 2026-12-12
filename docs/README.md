# OpenClue — project status

**OpenClue**: a native Android menstrual cycle tracker (first for personal use, to be published for others). Data lives only on the phone, encrypted; encrypted backups go wherever the user chooses (Signal-like model, no server). Meant to replace Clue.

The root [README](../README.md) is the public page for future users. This file is the project status for development.

## Status (2026-12-12)

- **Android design approved**: [design.md](design.md). The earlier hosted web-app plan was dropped. Nothing is coded or installed yet.
- **Mockups v2 (Android)**, to be approved: https://claude.ai/artifact/FmZUiBHqo8nT9Nj6tzXoZB (6 screens: home, daily log, calendar, statistics, first launch with the 6-word phrase, settings and backups; sample data). Fonts Bricolage Grotesque + DM Sans: bundled in the APK (OFL license).
- Test user's phone: Android (confirmed 2026-12-12).
- Next steps: 1) approve mockups v2 (developer + test user); 2) implementation plan, then code.
- Name: **OpenClue**. License: **AGPL-3.0-or-later**. Repository: https://github.com/Syns369/openclue (private, branch `main`).
- Language: public project in English; app in English and French (see design, "Languages").
- Open questions: destination of the test user's automatic backup (Syncthing → PC proposed); check the name (Clue trademark) before publishing.
- Research on prediction algorithms: [report](../reports/cycle-prediction-algorithms.md), applied in the design (Predictions, Statistics, Alerts). Raw research notes in `research_notes/` are in French.
- Clue import: get a real Clue export file before coding the importer.

## Development context

- Android Studio (SDK + emulator) on the developer's PC; a phone in USB debugging mode for testing.
