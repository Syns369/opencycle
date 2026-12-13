# OpenClue v1 — rulings and deferred minors

Decisions taken during implementation (format: decision — reason — cost if wrong) and minor findings left for later.

## Rulings
- Ruling: PhraseEnvelope.create gets `iterations: Int = 600_000` param — tests must not run 600k PBKDF2 — cost if wrong: none.
- Ruling: CategoriesTest checks ids unique + every id/option has a string key `cat_<id>` / `opt_<id>_<option>` present in res/values/strings.xml and values-fr (parse XML as text) — keeps strings complete in both languages — cost: small.
- Ruling: Clue import added later as Task 12 once the export is unzipped (password-protected, user extracting).
- Ruling: accept compileSdk 36 with BOM 2026.02.01 / nav 2.9.8 / lifecycle 2.10.0 (libs needing SDK 37) — platform 37 exists in the new 'android sdk' CLI but 36 satisfies Play target rules — cost: later bump
- Ruling: .gitattributes for gradlew + JDK glob folded into fix round 1 — cheap, avoids broken gradlew on LF systems — cost: none
- Ruling: lateDays measured from original center — matches plan text "lateDays = today − nextCenter" before re-estimate — cost: UI wording only
- Ruling: execution order …10, 12, 11 — import needs Settings screen (T10), release/docs last
- Ruling: Task 5 value classes are plain classes (ByteArray equals) — brief said data class — cost: none
- Ruling: failing-writer test (Review Focus 3) moves to Task 10 worker
- Ruling: Vault/Repository take shared Db/KeystoreWrap (constructor differs from brief) — singleton ruling — cost: none
- Ruling: Flow.NONE day is an explicit log, kept — it carries information (no bleeding confirmed) — cost: none
- Ruling: symptom stats = 3 phase windows (PERIOD 0..4, PREMENSTRUAL 5 days before next, MID), min 3 hits & 5 logged days, OK/CONFIRMED cycles only — honest small-sample stats — cost: Task 3 API change
- Ruling: no SAF rename (providers may lack FLAG_SUPPORTS_RENAME) — mutex + unique final name, failure deletes only the new file — cost: a crash mid-write leaves one partial file that rotation will eventually remove
- Ruling: ACCESS_NETWORK_STATE removed from WorkManager merge — product promise "no network" — cost: possible SecurityException at runtime if WorkManager needs it; device test listed in docs
- Ruling: backup format v1 redefined (body sealed as one AES-GCM payload under HKDF "openclue-backup-v1") — nothing released yet — cost: none
- Ruling: CSV prefix only = + @ \t \r (not "-") — keeps notes intact — cost: a note starting "-1+..." could be read as a formula by some spreadsheets

## Deferred minors
- Task 1: minor (deferred): release minify untested/no signing; ManifestTest cwd-relative path; install lacks adb check
- Task 2: minor (deferred): no 80-day gap test; <2 pairs CLD skip untested; editingPastDay not end-to-end; TestSupport helpers public
- Task 3: minor (deferred): veryVariable 10-12 & 24/38 boundaries untested; frequency denominator test weak; medianCld bridges dropped cycles; spotting before first start dropped; SPOTTING window edge untested
- Task 4: minor (deferred): @Synchronized per instance → Task 6 must use ONE KeystoreWrap instance (app singleton)
- Task 5: minor (deferred): record count/order not authenticated (no whole-file MAC); <8-byte foreign file → TRUNCATED not NOT_OPENCLUE
- Task 6: minor (deferred): exports silently drop unreadable rows; CSV tag delimiter ambiguity if names contain : or ;
- Task 6: minor (deferred): exports ignore loadError; CSV \t/\r prefix; Vault.isInitialized blocking+public; undecryptable settings reset then overwritten
- Task 7: minor (deferred): clipboard blind-clear on first resume may clear before the user pastes
- Task 8: minor (deferred): FR date "le 1 avril" vs "1er avril"
- Task 8: minor (deferred): failed note write then stored change drops unsaved text; SetNote re-sent after rotation
- Task 9: minor (deferred): no projection beyond next cycle; year missing in history date labels
- Task 10: minor (deferred): SAF "name (1)" on external collision; phraseSaved retry exhausted silently; new tree permission not released when save fails; no-op replace in BackupRotationTest:45
- Task 12: minor (deferred): stale resources after config change in SettingsScreen LaunchedEffect; same-import case-variant names not merged; redundant mapKeysMerging alias; no short-read test for readUpTo
- Final review: future-dated Clue records shown as "cannot be read" in the import preview (wording).
- Final review: backup now needs the Keystore master (fails instead of writing if the key is lost).
- Final review: when settings are unreadable, a written backup is reported as failed.
- Final review: re-importing a Clue export in another app language duplicates weight/BBT/tag note lines.

## Device checks still to do
- Release APK under R8: create, log, back up, uninstall, restore, change phrase, restore an older backup.
- Revoke the backup folder access → Home banner. Corrupted settings → banner and refused exports.
- WorkManager without ACCESS_NETWORK_STATE: no SecurityException in logcat.
