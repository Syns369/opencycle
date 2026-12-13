# Third-party code and assets

## Recovery-phrase word lists (`app/src/main/assets/`)

Both lists have 7,776 unique words, one per line, lowercase, no accents, no spaces or hyphens
(the format checked by `PhraseTest`). The dice numbers were removed.

### `words_en.txt`: EFF Large Wordlist for Passphrases
- Source: https://www.eff.org/files/2016/07/18/eff_large_wordlist.txt
- Author: Electronic Frontier Foundation (Joseph Bonneau)
- Licence: CC BY 3.0 US (https://creativecommons.org/licenses/by/3.0/us/)
- Changes: dice numbers removed; the four hyphenated entries (`drop-down`, `felt-tip`,
  `t-shirt`, `yo-yo`) replaced by `alien`, `amuse`, `angel`, `baker` taken from the EFF Short
  Wordlist #1 (https://www.eff.org/files/2016/09/08/eff_short_wordlist_1.txt, same author and
  licence), then sorted.

### `words_fr.txt`: Yet Another French Diceware Word List (yafrdw)
- Source: https://github.com/ewd340/yafrdw (`words.txt`)
- Author: ewd340. Generated from Lexique 3.83 (https://www.lexique.org, Boris New,
  Christophe Pallier et al.).
- Licence: CC BY-SA 4.0 for the Lexique data (https://creativecommons.org/licenses/by-sa/4.0/),
  which allows use under GPLv3/AGPLv3; the generator script is Unlicense. This list is
  therefore shared under CC BY-SA 4.0.
- Changes: dice numbers removed; the ten entries that were not plain `a-z` words
  (`champ'`, `doña`, `fast food`, `hot dog`, `mat'`, `oto rhino`, `sertão`, `señor`,
  `statu quo`, `week end`) replaced by `sale`, `manche`, `punaise`, `gourde`, `catalan`,
  `dattier`, `ottoman`, `biographe`, `caban`, `houlette`: the next most frequent singular
  nouns/adjectives of Lexique 3.83 under the same filters (4 to 9 letters, `a-z` only) that are
  not vulgar; then sorted.

## Fonts (`app/src/main/res/font/`)

Both are variable fonts from the Google Fonts repository (https://github.com/google/fonts, `ofl/`),
used unmodified under the SIL Open Font License 1.1 (https://openfontlicense.org).

### `bricolage_grotesque.ttf`: Bricolage Grotesque
- Copyright 2022 The Bricolage Grotesque Project Authors (https://github.com/ateliertriay/bricolage)
- Source: `ofl/bricolagegrotesque/BricolageGrotesque[opsz,wdth,wght].ttf`

### `dm_sans.ttf`: DM Sans
- Copyright 2014 The DM Sans Project Authors (https://github.com/googlefonts/dm-fonts)
- Source: `ofl/dmsans/DMSans[opsz,wght].ttf`

## Libraries

Apache-2.0 libraries from the Android and Kotlin projects (AndroidX, Jetpack Compose, WorkManager, Kotlin, kotlinx.serialization, kotlinx.coroutines), see the build files (`gradle/libs.versions.toml`, `app/build.gradle.kts`).
