# suivi-cycle

**OpenClue** : appli Android native de suivi de cycle (d'abord pour un usage personnel, publiable pour d'autres). Données uniquement sur le téléphone, chiffrées ; sauvegardes chiffrées vers l'endroit choisi (modèle de Signal, sans serveur). Remplace Clue.

## État (2026-12-12)

- Téléphone de l'utilisatrice test : Android (confirmé 2026-12-12).
- **Conception Android validée** (2026-12-12) : [conception.md](conception.md). L'appli web hébergée est abandonnée. Rien n'est codé ni installé.
- **Maquettes v2 Android** (2026-12-12), à valider : https://claude.ai/artifact/FmZUiBHqo8nT9Nj6tzXoZB (6 écrans : accueil, saisie, calendrier, statistiques, première ouverture avec 6 mots, réglages et sauvegardes ; données d'exemple). Polices Bricolage Grotesque + DM Sans : dans l'appli, embarquées dans l'APK (licence OFL).
- Prochaines étapes : 1) validation des maquettes v2 (développeur + utilisatrice test) ; 2) plan d’implémentation, puis code.
- Nom : **OpenClue**. Licence : **AGPL-3.0-or-later**. Dépôt : https://github.com/Syns369/openclue (privé, branche `main`).
- À trancher : destination de la sauvegarde automatique de l'utilisatrice test (Syncthing → PC proposé), nom à vérifier (marque Clue) avant publication.
- Recherche sur les algorithmes de prévision : [rapport](../reports/Algorithmes%20prévision%20cycle%20menstruel.md), reporté dans la conception (Prévisions, Statistiques, Alertes).
- Pour l'import Clue : obtenir un vrai fichier d'export réel.

- README racine = page en anglais pour les futures utilisatrices (GitHub) ; ce fichier = état du projet pour le développement. Projet public en anglais, appli FR + EN (voir conception, « Langues »).

## Contexte utile

- Pour développer : Android Studio (SDK + émulateur) sur le PC du développeur, téléphone en débogage USB pour tester.
