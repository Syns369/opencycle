<p align="center"><img src="docs/assets/logo.svg" width="96" alt="OpenCycle logo"></p>

<h1 align="center">OpenCycle</h1>

<p align="center"><strong>A menstrual cycle tracker for Android where your data stays yours.</strong></p>

<p align="center"><a href="https://syns369.github.io/opencycle/">Website</a> · <a href="../../releases/latest">Download the APK</a> · <a href="docs/privacy-policy.md">Privacy policy</a></p>

<p align="center">
  <img src="docs/assets/screens/home.png" width="19%" alt="Home: cycle ring, next period and fertile window">
  <img src="docs/assets/screens/log.png" width="19%" alt="Daily log">
  <img src="docs/assets/screens/calendar.png" width="19%" alt="Calendar">
  <img src="docs/assets/screens/stats.png" width="19%" alt="Statistics">
  <img src="docs/assets/screens/home-dark.png" width="19%" alt="Dark theme">
</p>
<p align="center"><sub>Screenshots with sample data.</sub></p>

<p align="center"><a href="https://syns369.github.io/opencycle/assets/video/promo-en.mp4"><img src="docs/assets/video/poster-en-play.jpg" width="70%" alt="Watch the 30-second presentation film"></a><br><sub>Watch the 30-second presentation film.</sub></p>

OpenCycle lets you log your period and how you feel each day. It predicts your next period and shows you your patterns. Everything stays on your phone, encrypted. The app doesn't even have internet access.

> **Status: version 1 released as an APK, Play Store version in preparation.** The app was first named OpenClue; it was renamed OpenCycle in 1.1.0.

*Available in English and French.*

## Why OpenCycle

Many period apps send your data to their servers. Several studies have found that most of them share it with third parties: advertisers, data brokers, sometimes others. Yet this is some of the most intimate health data there is.

OpenCycle does the opposite:

- **No internet access.** The app does not request the Internet permission. You can check this on its Play Store or F-Droid listing.
- **No account, no server, no trackers.** No ads, no usage analytics, no Google services.
- **Encrypted data on your phone.** It is not copied by Google's automatic backup either.
- **Free and open source** (AGPL-3.0). Anyone can read the code and check what it does.

## What you can do

- **Log your day in a few taps**: flow (none, spotting, light, medium, heavy), pain, mood, energy, sleep, skin, libido, discharge, free note. Hide categories or add your own. Everything is saved right away, with no "Send" button.
- **See where you are**: a cycle ring with "Day N", your next period predicted as a range ("between the 23rd and the 27th"), and your estimated fertile window.
- **Calendar**: past and predicted periods, fertile window. Tap any day to fill it in, past days included.
- **Statistics**: your usual cycle and period length, regularity, symptoms that come back at the same point in your cycle.
- **Gentle alerts**: if your cycles become very irregular, or your periods often last very long, the app lets you know and suggests talking to a health professional. It never makes a diagnosis.
- **Import your Clue history** and **export your data** as JSON or CSV, whenever you want.

## Backups and switching phones

Since nothing goes to a server, you choose where your backups go.

1. **On first launch**, the app gives you a **6-word recovery phrase**. Print it or store it in a password manager. It is the only key to your backups: without it, nobody can open them, including you.
2. **Choose a backup folder**: your phone, a USB drive, Nextcloud, Google Drive, or a Syncthing folder that copies itself to your computer without going through any server. The file is encrypted, so it reveals nothing, even when stored in the cloud.
3. **Turn on automatic backup** (once a day) or tap "Back up now". The app warns you if your last backup is more than 7 days old.
4. **On a new phone**: install OpenCycle, choose "Restore a backup", pick the `.opencycle` file and type your 6 words. Your whole history comes back.

## Installation

- **APK**: in the [GitHub releases](../../releases).
- **Google Play Store**: in preparation.
- **F-Droid**: planned.

Requires Android 8.0 or later.

## Good to know

- **OpenCycle is not a contraceptive.** Predictions and the fertile window are estimates based on your past cycles. They can be off by several days.
- **OpenCycle is not a medical device.** Very painful or very heavy periods, or a mood that collapses every month, are not "just hormones": talk to a doctor, gynecologist or midwife.
- **Losing your recovery phrase means losing access to your backups.** Nobody can recover it for you, because nobody else has it.

## How predictions work

OpenCycle uses published, verifiable methods:

- the predicted cycle length is the median of your last 6 cycles;
- cycles where you probably forgot to log a period are detected, and the app asks you about them instead of silently counting them;
- a margin of at least ± 2 days is always shown.

Details and sources are in [docs/design.md](docs/design.md) and the [research report](reports/cycle-prediction-algorithms.md).

## Contributing

Version 1 is released. The behaviour and decisions are in [docs/](docs/). Questions and suggestions are welcome in the issues.

## Privacy

OpenCycle collects nothing. Read the [privacy policy](docs/privacy-policy.md) (English and French).

## Trademarks

Clue is a trademark of BioWink GmbH. OpenCycle is an independent project, not affiliated with or endorsed by BioWink; it only reads the export file that the Clue app gives you.

## License

[AGPL-3.0-or-later](https://www.gnu.org/licenses/agpl-3.0.html). You can use, modify and redistribute OpenCycle. Any modified version must stay free, with its source code published, including when it is offered as an online service.
