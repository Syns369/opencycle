# OpenClue

**Suivi de cycle menstruel pour Android, où tes données restent à toi.**

OpenClue sert à noter tes règles et ce que tu ressens au jour le jour. Il prévoit tes prochaines règles et te montre tes tendances. Tout reste sur ton téléphone, chiffré. L'appli n'a même pas accès à Internet.

> **État : en développement.** Il n'y a pas encore d'APK à télécharger. Cette page décrit ce que fera la première version.

## Pourquoi OpenClue

Beaucoup d'applis de règles envoient tes données sur leurs serveurs. Plusieurs études ont montré que la majorité de ces applis les partagent avec des tiers : publicitaires, courtiers en données, parfois d'autres encore. Ce sont pourtant des données de santé parmi les plus intimes.

OpenClue fait l'inverse :

- **Aucun accès à Internet.** L'appli ne demande pas la permission Internet. Tu peux le vérifier sur sa fiche Play Store ou F-Droid.
- **Aucun compte, aucun serveur, aucun traceur.** Pas de publicité, pas de statistiques d'usage, pas de services Google.
- **Données chiffrées sur ton téléphone.** Elles ne sont pas non plus copiées par la sauvegarde automatique de Google.
- **Libre et ouvert** (licence AGPL-3.0). Tout le monde peut lire le code et vérifier ce qu'il fait.

## Ce que tu peux faire

- **Noter ta journée en quelques touches** : flux (aucun, spotting, léger, moyen, abondant), douleurs, humeur, énergie, sommeil, peau, libido, pertes, note libre. Tu peux masquer des catégories ou ajouter les tiennes. Tout est enregistré tout de suite, sans bouton « Envoyer ».
- **Voir où tu en es** : un cercle du cycle avec « Jour N », tes prochaines règles prévues sous forme de plage (« entre le 23 et le 27 »), ta fenêtre fertile estimée.
- **Calendrier** : règles passées et prévues, fenêtre fertile. Touche un jour pour le compléter, même dans le passé.
- **Statistiques** : durée habituelle de ton cycle et de tes règles, régularité, symptômes qui reviennent selon la phase du cycle.
- **Alertes discrètes** : si tes cycles deviennent très irréguliers, ou si tes règles durent souvent très longtemps, l'appli te le signale et te conseille d'en parler à un·e professionnel·le de santé. Elle ne pose jamais de diagnostic.
- **Importer ton historique Clue** et **exporter tes données** en JSON ou CSV, quand tu veux.

## Sauvegarde et changement de téléphone

Comme rien ne part sur un serveur, c'est toi qui choisis où vont tes sauvegardes.

1. **Au premier lancement**, l'appli te donne une **phrase de récupération de 6 mots**. Imprime-la ou range-la dans un gestionnaire de mots de passe. C'est la seule clé de tes sauvegardes : sans elle, personne ne peut les ouvrir, toi non plus.
2. **Choisis un dossier de sauvegarde** : ton téléphone, une clé USB, Nextcloud, Google Drive, ou un dossier Syncthing qui se copie sur ton ordinateur sans passer par aucun serveur. Le fichier est chiffré, donc il ne révèle rien, même stocké dans un cloud.
3. **Active la sauvegarde automatique** (une fois par jour) ou utilise « Sauvegarder maintenant ». L'appli te prévient si la dernière sauvegarde date de plus de 7 jours.
4. **Sur un nouveau téléphone** : installe OpenClue, choisis « Restaurer une sauvegarde », sélectionne le fichier `.openclue` et tape tes 6 mots. Tout ton historique revient.

## Installation

Quand la première version sortira, elle sera disponible :

- sur le **Google Play Store** ;
- en **APK** dans les [versions GitHub](../../releases) ;
- sur **F-Droid**.

Il faudra Android 8.0 ou plus récent.

## À savoir

- **OpenClue n'est pas un contraceptif.** Les prévisions et la fenêtre fertile sont des estimations calculées à partir de tes cycles passés. Elles peuvent se tromper de plusieurs jours.
- **OpenClue n'est pas un dispositif médical.** Des règles très douloureuses, très abondantes, ou une humeur qui s'effondre chaque mois ne sont pas « juste les hormones » : parles-en à un·e médecin, gynécologue ou sage-femme.
- **Perdre ta phrase de récupération = perdre l'accès à tes sauvegardes.** Personne ne peut la retrouver à ta place, puisque personne d'autre ne l'a.

## Comment sont faites les prévisions

OpenClue utilise des méthodes publiées et vérifiables :

- la durée prévue du cycle est la médiane de tes 6 derniers cycles ;
- les cycles où tu as probablement oublié de noter des règles sont repérés, et l'appli te pose la question au lieu de les compter en silence ;
- une marge d'au moins ± 2 jours est toujours affichée.

Le détail et les sources sont dans [docs/conception.md](docs/conception.md) et dans le [rapport de recherche](reports/).

## Contribuer

Le projet est en phase de conception. Le fonctionnement prévu et les décisions sont dans [docs/](docs/). Les questions et suggestions sont bienvenues dans les *issues*.

## Licence

[AGPL-3.0-or-later](https://www.gnu.org/licenses/agpl-3.0.html). Tu peux utiliser, modifier et redistribuer OpenClue. Toute version modifiée doit rester libre, avec son code source publié, y compris quand elle est proposée en ligne.
