# OpenClue : conception

Nom choisi : **OpenClue** (2026-12-12). Partage public possible plus tard (voir « À trancher » : marque).

Statut : **validée** (version Android, 2026-12-12). Rien n'est codé.

## Pourquoi

L'utilisatrice de départ suit ses règles avec Clue. Ses données de santé partent chez un tiers qui peut s'en servir (entraînement, revente). Le but : une appli à elle, aussi pratique, dont **personne d'autre ne peut lire les données**, publiable plus tard pour d'autres personnes, et sans perte d'historique si elle change ou perd son téléphone.

**Changement du 2026-12-12** : l'appli web hébergée sur un serveur est abandonnée au profit d'une **appli Android native**, données gardées sur le téléphone, sauvegardes chiffrées vers l'endroit choisi par l'utilisatrice (modèle de Signal, sans serveur à nous). Raison : accessibilité (installable depuis le Play Store par n'importe qui, sans Tailscale ni serveur à administrer).

## Objectifs

- Appli Android native (APK), publiée sur le Play Store, et aussi en APK direct (et F-Droid, possible grâce à l'AGPL). iOS plus tard, hors v1.
- Données sur le téléphone uniquement, chiffrées. Fonctionne sans réseau, par construction.
- Saisie du jour en quelques touches : flux (aucun, spotting, léger, moyen, abondant), douleurs, humeur, énergie, sommeil, peau, libido, pertes, note libre. Catégories affichables/masquables, et catégories personnalisées.
- Accueil : cercle du cycle, « Jour N », règles prévues (plage), fenêtre fertile estimée, gros bouton « Noter aujourd'hui ».
- Calendrier : règles passées, prévues, fenêtre fertile ; toucher un jour ouvre sa saisie (y compris jours passés).
- Statistiques : durée du cycle et des règles, régularité, symptômes récurrents par phase.
- Sauvegarde chiffrée : ponctuelle (« Sauvegarder maintenant ») ou automatique, vers un dossier ou un service choisi par l'utilisatrice ; restauration sur un autre téléphone avec la phrase de récupération.
- Import de l'historique Clue ; export lisible (JSON + CSV) à la demande.

## Non-objectifs (v1)

- Plusieurs utilisateurs, partage avec une autre personne, synchronisation en direct entre deux appareils.
- iOS / iPad.
- Serveur OpenClue : il n'y en a pas.
- IA (prévue plus tard via OpenRouter : il faudrait alors la permission Internet, à activer seulement si l'utilisatrice le demande).
- Contraception : les prévisions sont des estimations, affichées comme telles, jamais comme une méthode.

## Anti-objectifs (échec même si « ça marche »)

- Une donnée de santé lisible en clair hors du téléphone (sauvegardes, sauvegarde Google automatique, journaux).
- Une requête réseau, quelle qu'elle soit : en v1 l'appli **ne demande pas la permission Internet** (vérifiable par tous dans la fiche Play Store / F-Droid).
- Un traceur, une bibliothèque de statistiques ou de publicité, Google Play Services.
- Une saisie perdue sans qu'elle le sache (sauvegarde jamais faite ou en échec sans alerte).
- Une appli plus pénible que Clue au quotidien (code à chaque ouverture, bouton « Envoyer »…).

## Comment fait Signal (modèle repris)

- Signal **a** des serveurs, mais seulement pour faire transiter les messages chiffrés ; l'historique n'existe que sur les téléphones.
- Sauvegarde Android de Signal : un fichier chiffré écrit chaque jour dans un dossier choisi par l'utilisateur, protégé par un code de 30 chiffres affiché une fois. Pour changer de téléphone : transfert direct entre les deux appareils, ou ce fichier + le code. Signal propose aussi depuis 2025 une sauvegarde chiffrée sur ses serveurs, avec une clé de récupération.
- OpenClue fait pareil, sans aucun serveur : fichier chiffré + phrase de récupération, vers l'endroit que l'utilisatrice choisit.

## Décisions

### Technique
- **Kotlin + Jetpack Compose**, Android 8.0 et plus (minSdk 26). Base SQLite locale (Room). Aucune dépendance réseau, aucun Google Play Services.
- `android:allowBackup="false"` et règles d'extraction vides : la sauvegarde Google automatique et le transfert Google ne copient rien. Seule la sauvegarde OpenClue existe.
- Pas de permission Internet. Les sauvegardes passent par le sélecteur de fichiers d'Android (Storage Access Framework), qui écrit dans le dossier ou le service choisi sans que l'appli ait besoin du réseau.
- Rappels (plus tard) : notifications locales, sans serveur.

### Chiffrement (Android Keystore + javax.crypto, aucune bibliothèque)
- **Secret maître** : 32 octets aléatoires créés au premier lancement. Gardé sur le téléphone enveloppé par une clé **Android Keystore** non exportable (matérielle si le téléphone le permet). Dans la suite, « la clé » = ce secret maître.
- **Données locales** : chaque journée = un bloc chiffré AES-256-GCM avec une clé dérivée (HKDF-SHA-256) du secret maître ; la date sert de donnée associée pour qu'un bloc ne puisse pas changer de jour. Réglages et catégories personnalisées : un bloc à part. Pas de code à l'ouverture (déverrouillage du téléphone suffit) ; verrouillage par empreinte en option plus tard.
- **Phrase de récupération** : **6 mots** tirés au hasard dans une liste de 7 776 mots français (≈ 77 bits ; 6 plutôt que 5 car les fichiers de sauvegarde peuvent finir dans un cloud). Affichée au premier lancement, à ranger dans un gestionnaire de mots de passe ou sur papier. Boutons « Imprimer » (système d'impression d'Android, qui permet aussi d'enregistrer en PDF ; aucun réseau) et « Copier ».
- **Fichier de sauvegarde** `.openclue` : en-tête (version, sel de 16 octets, itérations) + secret maître chiffré par une clé dérivée de la phrase (PBKDF2-HMAC-SHA-256, 600 000 itérations) + tous les blocs chiffrés. Illisible sans la phrase, où qu'il soit stocké.
- **Restauration** (nouveau téléphone, appli réinstallée) : choisir le fichier, taper les 6 mots → même secret maître, tout l'historique revient.
- **Changer de phrase** : nouvelle enveloppe du secret maître ; les anciennes sauvegardes restent ouvrables avec l'ancienne phrase (à signaler à l'écran).
- **Phrase compromise** : nouveau secret maître, tout est rechiffré, anciennes sauvegardes à supprimer.

### Langues
- **Projet public en anglais** (décidé 2026-12-12) : README, code, commentaires, messages de commit, issues, fiche Play Store principale. Les échanges avec Claude restent en français.
- **Appli en anglais et en français** dès la v1 : une seule appli, textes traduits avec les ressources Android (`values/strings.xml` en anglais, `values-fr/strings.xml` en français), langue suivant celle du téléphone. Sur le Play Store : une seule fiche, traduite en deux langues (pas deux applis).
- `docs/` (conception, état) reste en français pour l'instant ; à traduire avant la publication.

### Saisie
- Enregistrement automatique en local à chaque touche ; « Enregistré » s'affiche. Pas de bouton « Envoyer ».

### Sauvegarde et transfert
- **Sauvegarder maintenant** : écrit un fichier `.openclue` daté là où l'utilisatrice choisit (Téléchargements, clé USB, Drive, Nextcloud…).
- **Sauvegarde automatique** (optionnelle, réglée au premier lancement) : chaque jour, ou après chaque modification, dans un dossier choisi une fois ; garde les 10 derniers fichiers. Exemples de destination : un dossier synchronisé par **Syncthing** vers le PC (pair à pair, sans serveur, le plus proche de l'idée de départ), un dossier Nextcloud, ou Google Drive (le fichier reste chiffré).
- **Alerte** si la dernière sauvegarde réussie a plus de 7 jours, ou si le dossier n'est plus accessible.
- **Changer de téléphone** : dernier fichier + phrase. Plus tard (pas en v1) : transfert direct entre deux téléphones par QR code et Wi-Fi local.
- Premier usage : sauvegarde automatique vers un dossier Syncthing synchronisé avec le PC du développeur (à confirmer).

### Prévisions
Sources et chiffres : [rapport de recherche](../reports/Algorithmes%20prévision%20cycle%20menstruel.md) (2026-12-12). Aucun algorithme publié ne fait nettement mieux qu'une médiane ; on soigne plutôt les oublis, la marge et le retard. Seuils = choix de conception, non validés cliniquement.

- **Début de règles** = premier jour avec flux léger ou plus (le spotting ne compte pas) après au moins 10 jours sans flux. **Cycle** = du 1er jour de règles au suivant.
- **Dates** : stockées et comparées en numéros de jour entiers (jours depuis une époque, UTC), en Kotlin `LocalDate.toEpochDay()`, jamais d.heure locale (changements d.heure).
- **Durée prévue** : médiane des 6 derniers cycles retenus, rapprochée de 29 j quand il y a peu de cycles : μ = (n·médiane + 2·29) / (n + 2).
- **Cycles douteux** (oubli de saisie probable) :
  - exclus d'office : > 90 j ou < 15 j ;
  - signalés : écart avec le cycle précédent > écart médian + 10 j, ou longueur ≈ 2 à 3 × la médiane (±20 %) ;
  - un cycle signalé déclenche une question (« as-tu oublié de noter des règles ? ») plutôt qu'une exclusion silencieuse ; exclusion manuelle possible.
- **Marge** : ±max(2, arrondi(1,4826 × MAD)) jours ; affichage « entre le X et le Y », jamais une date seule.
- **Peu d'historique** : 0 cycle → aucune date ; 1–2 cycles → prévision « provisoire », marge ±3–4 j ; ≥ 3 cycles → prévision normale.
- **Retard** : date prévue dépassée → « en retard de N jours » + question sur un oubli ; nouvelle estimation à partir des cycles passés plus longs que le jour actuel.
- **Ovulation** : prochaines règles − 13 jours, affichée comme une plage (même marge).
- **Fenêtre fertile** : de (ovulation la plus tôt − 5) à (ovulation la plus tard + 1). Mention permanente « estimation, pas une contraception ».
- **Plus tard (pas en v1)** : température et tests d'ovulation (LH) en catégories optionnelles. Température : règle « 3 au-dessus de 6 » (Sensiplan, réécrite d'après la spécification) ; LH positif → ovulation ≈ lendemain ; règles suivantes = ovulation + phase lutéale propre à l'utilisatrice. Seul signal au gain mesuré (erreur 1,90 → 1,70 j).
- **Algorithme de Clue** : non publié, méthode calendrier du même ordre. Test prévu : rejouer les cycles passés de l'utilisatrice (import Clue) et mesurer l'écart en jours de notre méthode.

### Statistiques
- Médiane, minimum et maximum des cycles ; durée médiane des règles.
- Régularité : écart entre cycle le plus court et le plus long sur 6 et 12 mois, comparé au repère FIGO (≤ 7 j de 26 à 41 ans, ≤ 9 j de 18 à 25 et de 42 à 45 ans) ; nombre de cycles hors 24–38 j.
- Variabilité : écart médian entre deux cycles successifs (« très variable » au-delà de 9 j).
- Symptômes par phase, à partir de 3 cycles : alignés sur le début des règles (flux, crampes) et à rebours sur les règles suivantes (symptômes prémenstruels). Fréquence = jours avec le symptôme / jours où quelque chose a été noté. Présentés comme des tendances personnelles, pas des normes.

### Alertes (sans diagnostic)
- Sur les 6 derniers mois, critères repris d'Apple : écart ≥ 17 j entre cycle le plus court et le plus long ; 1 ou 2 règles seulement ; règles de 10 j ou plus au moins 2 fois ; spotting dans au moins 2 cycles.
- Chaque alerte invite d'abord à vérifier les saisies, puis « si cela persiste, parles-en à un·e professionnel·le ». Désactivables (grossesse, contraception, post-partum).

### Code réutilisable
- Directement en Kotlin/Java : **Mensinator** (Kotlin, MIT, Android) : modèle pour la phase lutéale personnelle et l'architecture Android ; **Periodical** (Java Android, GPL-3.0+) : calculs de cycle.
- À porter de JavaScript : cyclia (MIT) pour les statistiques et la marge, drip et sympto (GPL/AGPL) pour la prévision et les règles symptothermiques. Tous réutilisables grâce à l'AGPL d'OpenClue, en gardant leurs mentions de copyright.

### Licence
- **AGPL-3.0-or-later** (décidé 2026-12-12). But : qu'OpenClue reste complet et ouvert, que n'importe qui puisse l'héberger, et que personne ne puisse en faire une version fermée. L'usage commercial reste permis par l'AGPL, mais toute version modifiée doit publier son code. Une licence « non commerciale » a été écartée : elle n'est pas open source et empêcherait de reprendre le code GPL/AGPL.
- Dans le dépôt : fichier `LICENSE` (texte AGPL), en-tête de licence dans chaque fichier source, crédits du code repris dans un fichier `CREDITS`.

### Import / export
- Import Clue : le fichier d'export Clue est lu sur le téléphone et converti. Format exact à vérifier sur un vrai export de l'utilisatrice avant de coder l'import.
- Export lisible : JSON complet + CSV, en clair, à la demande seulement, avec un avertissement (« ce fichier n'est pas chiffré »).

### Publication
- Play Store : compte développeur Google (25 $ une fois), politique de confidentialité, fiche « Sécurité des données » (aucune donnée collectée), déclaration des applis santé. Un compte personnel récent doit d'abord passer un test fermé avec des testeurs pendant 14 jours (règle Google, nombre de testeurs à vérifier au moment de publier).
- Aussi : APK signé dans les versions GitHub, et F-Droid (build reproductible, AGPL).

### Design
- Maquettes v1 (accueil, saisie du jour, calendrier, statistiques, première ouverture) faites pour l'appli web : à adapter à Android (Material 3, bouton retour, écran « Sauvegardes » à ajouter, première ouverture avec 6 mots et choix de la sauvegarde automatique). Look propre à l'appli, pas une copie de Clue.

## Reste au choix du développeur
Structure du projet Gradle, schéma Room (`jours(date, contenu_chiffre, maj)` + `reglages`), format exact du fichier `.openclue`, liste de mots, tests (chiffrement aller-retour, sauvegarde → restauration, prévisions), recettes `just` (build, tests, installation sur le téléphone par adb).

## À trancher
- Destination de la sauvegarde automatique de l'utilisatrice test (Syncthing vers le PC proposé).
- Marque : « Clue » est le nom déposé de l'appli de BioWink. Pour un usage privé, aucun souci ; avant un partage public, vérifier ou changer de nom.
