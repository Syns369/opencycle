# Clue import options Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Imported Clue options read in the app language, and the user chooses at import (and later in Settings) whether Clue's extra options appear on the log screen; data always kept and counted in stats.

**Architecture:** A pure vocabulary table of known Clue ids (`core/model/ClueVocabulary.kt`) mapped to string resources in `ui/log/Labels.kt`; lookups normalise spaces to underscores so stored values from earlier imports (`brain fog`) resolve. Two new Settings fields (`clueOptionsShown`, `clueCategories`). A pure function decides which chips the log screen shows.

**Tech Stack:** Kotlin, Jetpack Compose, kotlinx-serialization, JUnit 4. Build/test via `just`.

**Spec:** [docs/superpowers/specs/2026-12-13-clue-import-options-design.md](../specs/2026-12-13-clue-import-options-design.md)

## Global Constraints

- Storage format of imported tags does not change (custom category key = Clue type id, options = `clueOptionLabel(id)` i.e. underscores → spaces). No data migration.
- Existing users: `clueOptionsShown` defaults to `true` (behaviour as today).
- Every user-visible string in `values/` and `values-fr/` (lint fails on missing translations). Clue strings go in new files `values/strings_clue.xml` and `values-fr/strings_clue.xml`.
- The user's own custom categories are never hidden by the Clue switch.
- UI changes follow `docs/mockups/` style (dialogs and Settings rows reuse existing components).
- `just gate` passes at the end.

## Review Focus

1. Day imported with a Clue option, switch off → that option still shows, selected, on its log screen; unselecting it removes it and it disappears from the chips.
2. A stored option with spaces (`brain fog`, category `mind`) → label "Brouillard mental" in FR.
3. User custom category named like a Clue type (e.g. "Hair", created by the user before any import) → not hidden (only `clueCategories` + known Clue keys present in `customCategories` *and* recorded at import count; see Task 2).
4. Unknown Clue id (not in the vocabulary) → readable fallback via `displayName`, no crash.
5. Re-import with the other answer → the setting follows the last answer; data not duplicated.

---

### Task 1: Clue vocabulary and translated labels

**Files:**
- Create: `app/src/main/java/org/openclue/core/model/ClueVocabulary.kt`
- Create: `app/src/main/res/values/strings_clue.xml`, `app/src/main/res/values-fr/strings_clue.xml`
- Modify: `app/src/main/java/org/openclue/ui/log/Labels.kt`
- Test: `app/src/test/java/org/openclue/core/model/ClueVocabularyTest.kt`

**Interfaces:**
- Produces: `val clueVocabulary: Map<String, List<String>>` (category key → option ids, underscores); `val clueCategoryIds: Set<String>` (keys that are Clue types, not default categories); `fun normId(s: String): String` (trim, spaces → `_`, lowercase); `val clueCategoryLabels: Map<String, Int>`, `val clueOptionLabels: Map<Pair<String, String>, Int>` in `Labels.kt`; `categoryLabel` / `optionLabel` fall back default → Clue (normalised) → `displayName`.

Vocabulary (category key as stored → options). Default categories hold only the extras the importer keeps raw:
- `pain`: leg, joint, ovulation, pain_free
- `mood`: mood_swings, insecure, not_in_control, indifferent, grateful, excited, confident
- `skin`: itchy
- `sex_life`: protected, unprotected, withdrawal, masturbation, no_sex_today
- `mind`: calm, stressed, focused, distracted, motivated, unmotivated, productive, unproductive, creative, forgetful, brain_fog
- `digestion`: ok, bloated, gassy, nauseous, heartburn
- `stool`: ok, constipation, diarrhea
- `craving`: sweet, salty, carbs, chocolate
- `hair`: good_hair, ok_hair, bad_hair, oily_scalp, dry_scalp
- `social_life`: sociable, supportive, withdrawn, argumentative
- `exercise`: running, cycling, swimming, walking, yoga, strength_training, team_sports, rest_day
- `collection_method`: pad, panty_liner, tampon, menstrual_cup, period_underwear
- `ailments`: cold_flu, fever, allergy, injury
- `medication`: painkillers, cold_or_flu_meds, antibiotics, antihistamines, hormone_therapy, estrogen_therapy
- `appointments`: general_check_up, ob_gyn, pap_smear, date
- `partying`: alcohol, cigarettes, big_night, hangover
- `leisure`: vacation, travel
- `pms`: yes
- `iud`: inserted, removed, thread_checked

String names: `clue_cat_<key>`, `clue_opt_<key>_<option>`. French labels short, sentence case, same tone as `strings.xml` (e.g. pain/joint "Articulations", mind/brain_fog "Brouillard mental", hair/bad_hair "Mauvais jour", pms/yes "SPM", iud/thread_checked "Fils vérifiés").

- [ ] **Step 1: Write failing tests** — `everyClueIdHasALabel` (each `(key, opt)` in `clueVocabulary` is in `clueOptionLabels`, each key in `clueCategoryIds` is in `clueCategoryLabels`); `clueCategoryIdsExcludeDefaults` (`clueCategoryIds` ∩ default ids = ∅, and `clueCategoryIds == clueVocabulary.keys - defaultIds`); `normIdOfStoredLabels` (`normId("brain fog") == "brain_fog"`, `normId(" Mind ") == "mind"`).
- [ ] **Step 2:** `just test` → FAIL (unresolved references).
- [ ] **Step 3:** Implement the vocabulary, both XML files, the two maps and the fallback in `categoryLabel` / `optionLabel`.
- [ ] **Step 4:** `just test` and `just lint` → PASS (lint proves FR file is complete).
- [ ] **Step 5:** Commit `Clue import: FR/EN labels for known Clue categories and options`.

### Task 2: Settings fields and the log-chip rule

**Files:**
- Modify: `app/src/main/java/org/openclue/data/Settings.kt`, `app/src/main/java/org/openclue/data/Repository.kt`
- Create: `app/src/main/java/org/openclue/core/model/LogOptions.kt`
- Test: `app/src/test/java/org/openclue/core/model/LogOptionsTest.kt`, existing Repository/Settings tests if they cover `importDays`

**Interfaces:**
- Consumes: `clueCategoryIds`, `normId` (Task 1).
- Produces:
  - `Settings.clueOptionsShown: Boolean = true`, `Settings.clueCategories: Set<String> = emptySet()`.
  - `Repository.importDays(days, newCustom, newOptions, showClueOptions: Boolean = true)`: adds the (canonicalised) `newCustom` keys to `clueCategories`, sets `clueOptionsShown = showClueOptions`.
  - `fun isClueCategory(label: String, s: Settings): Boolean` = `label in s.clueCategories || (s.clueCategories.isEmpty() && normId(label) in clueCategoryIds)` (the second half covers imports made before this field existed).
  - `fun visibleOptions(all: List<String>, clue: Set<String>, selected: List<String>, showClue: Boolean): List<String>` — `all` in display order; returns `all` when `showClue`; otherwise `all` minus the `clue` options not in `selected`.

- [ ] **Step 1: Write failing tests** — `visibleOptions`: shown → all; hidden → clue options dropped; hidden but selected → kept in place; empty result when a whole Clue category is hidden and nothing selected. `isClueCategory`: recorded label true; user "Hydration" false; legacy settings (empty `clueCategories`, key `digestion`) true; non-empty `clueCategories` without "hair" + user "Hair" false. Settings round-trip: old JSON without the new fields decodes to `clueOptionsShown == true`.
- [ ] **Step 2:** `just test` → FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** `just test` → PASS.
- [ ] **Step 5:** Commit `Settings: Clue options switch and Clue category record; visibleOptions rule`.

### Task 3: Import preview question, log screen, Settings switch

**Files:**
- Modify: `ui/settings/SettingsViewModel.kt`, `ui/settings/ClueImportDialogs.kt`, `ui/log/LogScreen.kt`, `ui/settings/CategoriesScreen.kt`, `res/values{,-fr}/strings.xml`

**Interfaces:**
- Consumes: Task 1 labels, Task 2 `visibleOptions`, `isClueCategory`, `importDays(..., showClueOptions)`.
- Produces: `ClueUi.Preview(..., val hasClueOptions: Boolean)`; `SettingsViewModel.confirmClueImport(showClueOptions: Boolean)`; `SettingsViewModel.setClueOptionsShown(Boolean)`.

Behaviour:
- Preview dialog: when `hasClueOptions` (result has custom categories or custom options), under the summary text two radio rows: "Add them to my logging" (default selected) / "Keep them for statistics only", headed by "Clue options OpenClue doesn't have:". FR: « Options de Clue absentes d'OpenClue : », « Les ajouter à mes saisies », « Les garder pour les statistiques seulement ». Import button passes the choice.
- Log screen: default categories use `visibleOptions(c.options + customOptions[c.id], customOptions[c.id].toSet(), selected, settings.clueOptionsShown)`; custom categories: Clue ones use `visibleOptions(options, options.toSet(), selected, shown)` and the section is skipped when the result is empty; labels via `categoryLabel` / `optionLabel` (not `displayName`).
- Categories screen: switch row "Options from Clue" / « Options venues de Clue », subtitle "Show them when logging" / « Les afficher dans les saisies », shown only when `customOptions` or any Clue category exists; custom category rows use `categoryLabel` / `optionLabel`.

- [ ] **Step 1:** Implement the three screens and strings.
- [ ] **Step 2:** `just gate` → PASS.
- [ ] **Step 3:** `just install`; on the phone: `adb shell pm clear org.openclue`, wizard, import the real export choosing "statistics only" → log screen shows only OpenClue options, a past day with `joint` shows "Articulations" selected; Statistics/History labels in French; Settings switch on → Clue options appear. Screenshots via adb.
- [ ] **Step 4:** Commit `Clue import: ask whether Clue options appear in logging; switch in Categories`.

### Task 4: Docs

- [ ] Update `docs/README.md` (status, next steps: item 1 done), `docs/clue-export-format.md` (option ids seen in the real export per type). Commit `docs: Clue import options`.
