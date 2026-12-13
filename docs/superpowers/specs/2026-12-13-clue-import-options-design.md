# Clue import: translated options, user chooses whether they appear in logging

Approved by the user 2026-12-13.

## Intent

Imported Clue data is always kept and always counts in statistics. What the user sees and taps when logging is their choice: either OpenClue's own options only, or OpenClue's plus the extra options Clue had (e.g. pain "Joints", category "Digestion"). In the French app, imported Clue options read in French.

## Today

`parseClueMeasurements` maps known Clue options onto OpenClue ones (migraine → headache, exhausted/tired → energy low, …: kept as is). Every other option is added unasked to the log screen: unknown options of default categories go to `Settings.customOptions` as raw ids, other Clue types become custom categories with labels made from the id (`brain fog`). They show in English whatever the app language.

## Design

1. **Translate at display, not at import.** Store the Clue id; give known Clue categories and options FR/EN string resources, looked up like the default ones. Unknown ids keep the readable fallback (`displayName`). Switching phone language updates everything. Stored values from earlier imports (labels with spaces) must resolve to the same strings (normalise spaces to underscores for lookup).
2. **One question in the import preview**: "Add Clue's options to your logging?" Yes / No. Yes → Clue's extra options and categories appear on the log screen. No → hidden from the log screen only; data kept, shown in calendar/day card, counted in stats.
3. **Reversible**: a switch "Options from Clue" in Settings › Categories.
4. **A day that already has a hidden option** shows that option, selected, on its log screen, so it can be unselected.
5. Clue-origin categories/options must be told apart from the user's own custom categories (which are never hidden by this switch).

## Approaches considered

- Translate into French text at import time (stored strings): breaks when the language changes and mixes languages after a later import. Rejected.
- Per-category choice at import: more taps for little gain; per-category visibility already exists in Settings. Rejected.
- **Chosen**: stable ids + string resources + one global switch, asked at import.

## Non-goals

- No change to the existing option merges or to statistics windows.
- No new free-text translation of Clue `tags` (user text).

## Left to the builder

Settings field names and migration default (existing users: visible, as today), exact list of Clue ids translated (from `clue-export-format.md` plus Clue's known option ids), wording of strings.
