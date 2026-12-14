# OpenCycle — Politique de confidentialité / Privacy policy

*Dernière mise à jour / Last updated: 2026-12-14*

[Français](#français) · [English](#english)

---

## Français

OpenCycle est une application libre de suivi du cycle menstruel, publiée par le développeur **Syns369**. Contact : syns369.apps@gmail.com.

### En bref

**OpenCycle ne collecte aucune donnée.** L'application n'a pas l'autorisation d'accéder à Internet : rien de ce que tu saisis ne peut quitter ton téléphone, sauf si tu le décides toi-même (sauvegarde ou export). Le développeur ne reçoit, ne voit et ne stocke aucune de tes données.

### Données saisies dans l'application

Tu peux enregistrer tes règles, tes symptômes, tes notes, tes catégories personnelles et tes réglages. Ces données :

- restent **uniquement sur ton téléphone** ;
- sont **chiffrées** (AES-256-GCM), avec une clé protégée par le Keystore d'Android ;
- ne sont jamais envoyées au développeur ni à un tiers.

### Ce que l'application ne fait pas

- Pas de compte, pas d'inscription.
- Pas de publicité, pas de statistiques d'usage, pas d'outil de suivi, pas de SDK tiers.
- Pas d'accès à Internet (l'autorisation `INTERNET` est absente de l'application).
- La sauvegarde automatique d'Android vers le cloud (Google Drive) est désactivée pour cette application.
- Les captures d'écran de l'application sont bloquées.

### Sauvegardes

Si tu l'actives, OpenCycle crée des fichiers de sauvegarde **chiffrés** dans le dossier que **tu choisis** sur ton téléphone. Seule ta phrase de récupération (6 mots) permet de les ouvrir ; le développeur ne la connaît pas et ne peut pas la retrouver.

Si ce dossier est synchronisé par un autre service (par exemple un cloud ou Syncthing), c'est ce service qui transporte les fichiers, selon ses propres règles. Leur contenu reste chiffré.

### Exports et import

- **Export CSV / JSON** : à ta demande, l'application crée un fichier **non chiffré** à l'emplacement que tu choisis. Ce que tu en fais ensuite dépend de toi.
- **Import depuis Clue** : le fichier d'export Clue que tu sélectionnes est lu sur le téléphone, sans aucun envoi.
- **Impression de la phrase de récupération** : elle passe par le service d'impression d'Android que tu choisis.

### Autorisations utilisées

- `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `FOREGROUND_SERVICE` : faire tourner la sauvegarde automatique quotidienne, y compris après un redémarrage.
- Accès aux fichiers : uniquement au dossier ou au fichier que tu sélectionnes toi-même.

### Supprimer tes données

Désinstaller l'application efface toutes les données qu'elle contient. Les fichiers de sauvegarde et d'export que tu as créés restent dans les dossiers choisis : supprime-les toi-même si tu le souhaites.

### Avertissement médical

OpenCycle n'est pas un dispositif médical et ne doit pas être utilisé comme moyen de contraception. Les prévisions sont des estimations.

### Mineurs

L'application ne collecte aucune donnée, y compris pour les personnes de moins de 16 ans.

### Modifications

Toute modification de cette politique sera publiée sur cette page, avec une nouvelle date de mise à jour.

### Contact

Pour toute question : syns369.apps@gmail.com

---

## English

OpenCycle is an open source menstrual cycle tracker published by the developer **Syns369**. Contact: syns369.apps@gmail.com.

### In short

**OpenCycle collects no data.** The app has no permission to access the internet: nothing you enter can leave your phone unless you decide so yourself (backup or export). The developer receives, sees and stores none of your data.

### Data you enter in the app

You can record your periods, symptoms, notes, custom categories and settings. This data:

- stays **only on your phone**;
- is **encrypted** (AES-256-GCM), with a key protected by the Android Keystore;
- is never sent to the developer or to any third party.

### What the app does not do

- No account, no sign-up.
- No ads, no usage analytics, no trackers, no third-party SDKs.
- No internet access (the app does not have the `INTERNET` permission).
- Android's automatic cloud backup (Google Drive) is turned off for this app.
- Screenshots of the app are blocked.

### Backups

If you turn them on, OpenCycle writes **encrypted** backup files to a folder **you choose** on your phone. Only your recovery phrase (6 words) can open them; the developer does not know it and cannot recover it.

If that folder is synced by another service (for example a cloud drive or Syncthing), that service carries the files under its own terms. Their content stays encrypted.

### Exports and import

- **CSV / JSON export**: on your request, the app writes an **unencrypted** file where you choose. What happens to it next is up to you.
- **Import from Clue**: the Clue export file you pick is read on the phone, with nothing sent anywhere.
- **Printing the recovery phrase**: goes through the Android print service you choose.

### Permissions used

- `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `FOREGROUND_SERVICE`: run the daily automatic backup, including after a restart.
- File access: only to the folder or file you pick yourself.

### Deleting your data

Uninstalling the app erases all data it holds. Backup and export files you created stay in the folders you chose: delete them yourself if you wish.

### Medical disclaimer

OpenCycle is not a medical device and must not be used as contraception. Predictions are estimates.

### Children

The app collects no data, including from people under 16.

### Changes

Any change to this policy will be published on this page, with a new update date.

### Contact

Questions: syns369.apps@gmail.com
