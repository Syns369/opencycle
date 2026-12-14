# Clue export format (as observed 2026-12-12)

Observed on one real export ("Download my data" in Clue, December 2026). Only the structure is recorded here; never commit a real export.

## Container

- A ZIP protected by a password chosen at download time (legacy ZipCrypto, method deflate). The app asks for the password and opens it with a ZipCrypto-capable reader, or asks the user to extract it first.
- Files: `measurements.json` (the data), `tags_tracked.json` (list of the user's custom tag names), `cycle_settings.json` (was `{}`), plus account files not needed for import (`appstore.json`, `consents.json`, `consumables.json`, `devices.json`, `integrations.json`, `notifications.json`, `playstore.json`, `profile.json`, `push.json`, `user.json`, `userModeEvents.json`).
- UTF-8 JSON.

## measurements.json

A JSON array, not sorted. Each record: `{"id": "<uuid>", "date": "YYYY-MM-DD", "type": "<type>", "value": ...}`. At most one record per (type, date).

`value` is either an object or a list of objects:

| type | value | options / fields |
|---|---|---|
| `period` | object `{option}` | `light`, `medium`, `heavy`, `very_heavy` |
| `spotting` | list of `{option}` | `red`, `brown` |
| `pain` | list | `period_cramps`, `headache`, `breast_tenderness`, `lower_back`, `leg`, `joint`, `ovulation`, `migraine`, `pain_free` |
| `feelings` | list | `happy`, `sensitive`, `sad`, `mood_swings`, `angry`, `anxious`, `irritable`, `insecure`, `not_in_control`, `indifferent`, `fine`, `grateful`, `excited`, `confident` |
| `energy` | list | `exhausted`, `tired`, `ok`, `energetic` |
| `skin` | list | `acne`, `oily`, `dry`, `itchy`, `ok`, `good` |
| `discharge` | list | `none`, `sticky`, `creamy`, `egg_white` |
| `sex_life` | list | `high_sex_drive`, `protected`, `unprotected`, `withdrawal`, `masturbation`, `no_sex_today` |
| `sleep_duration` | object `{minutes}` | integer |
| `mind` | list | `calm`, `stressed`, `focused`, `distracted`, `motivated`, `unmotivated`, `productive`, `unproductive`, `creative`, `forgetful`, `brain_fog` |
| `digestion`, `stool`, `craving`, `hair`, `social_life`, `exercise`, `collection_method`, `ailments`, `medication`, `appointments`, `partying`, `leisure` | list | option ids (snake_case) |
| `tags` | list | free text chosen by the user (any language) |
| `pms` | object | `yes` |
| `iud` | object | `inserted`, `removed`, `thread_checked` |
| `bbt` | object `{celsius, excluded}` | number, boolean |
| `weight` | object `{kilograms}` | number |

The option ids OpenCycle knows and translates for these types are listed in `core/model/ClueVocabulary.kt`.

Clue may export other types or options for other users: the importer must accept unknown ones.
