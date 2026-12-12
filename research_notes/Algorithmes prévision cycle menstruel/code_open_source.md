# Code open source de suivi du cycle menstruel : algorithmes de prévision et statistiques (lus dans le code source)

Date de collecte : 2026-12-12. Tous les extraits ci-dessous ont été lus dans les fichiers sources (raw GitHub / Codeberg / tarball npm), pas seulement dans les README. Les numéros de ligne correspondent à la branche par défaut au moment de la lecture.

## 1. drip + sympto : comment la prévision des règles et le statut de fertilité sont calculés

### Takeaway
drip prévoit les règles à partir de la **moyenne arrondie de TOUS les cycles enregistrés** (≥ 3 cycles, cycles > 99 j exclus), avec une marge de **±1 jour si l'écart-type < 1,5, sinon ±2 jours**, sur 3 cycles futurs. La fertilité est calculée par la lib **sympto** (règles Sensiplan : 6 températures basses / 3 hautes avec deux règles d'exception, pic de glaire + 3 jours, règle des 5 jours ou « −8 »). drip est GPL-3.0, sympto est **AGPL-3.0-or-later** : aucune réutilisation de code possible dans un projet MIT, seulement réimplémentation de la logique (les règles Sensiplan ne sont pas protégeables, le code l'est).

### Cited Findings
**Métadonnées**
- drip : JavaScript / React Native, licence GPL-3.0, dernier push 2026-12-06, actif — [GitHub API bloodyhealth/drip](https://github.com/bloodyhealth/drip)
- drip dépend de `"sympto": "2.0.0"` (npm) — [package.json](https://github.com/bloodyhealth/drip/blob/HEAD/package.json)
- sympto : dépôt sur GitLab (pas GitHub), licence `AGPL-3.0-or-later` (champ `license` du package npm 2.0.0 + fichier LICENSE = GNU AGPL v3), dernière activité GitLab 2026-08-24 — [gitlab.com/bloodyhealth/sympto](https://gitlab.com/bloodyhealth/sympto) ; [npm sympto](https://www.npmjs.com/package/sympto)
- Note : l'URL github.com/bloodyhealth/sympto citée dans la consigne n'existe pas sous cette forme ; la source est sur GitLab — [npm registry sympto (champ repository)](https://registry.npmjs.org/sympto)

**Prévision des règles — `lib/cycle.js`, fonction `getPredictedMenses()` (l. 191-223)**
- Paramètres par défaut : `maxBreakInBleeding = 1`, `maxCycleLength = 99`, `minCyclesForPrediction = 3` (l. 20-22) — [lib/cycle.js](https://github.com/bloodyhealth/drip/blob/HEAD/lib/cycle.js)
- Longueurs de cycle : `getAllCycleLengths()` = écarts en jours entre débuts de règles consécutifs, **tous les cycles de l'historique**, filtrés `length && length <= maxCycleLength` (rejet des cycles > 99 j ; c'est le seul traitement des valeurs aberrantes) — [lib/cycle.js](https://github.com/bloodyhealth/drip/blob/HEAD/lib/cycle.js)
- Si < 3 longueurs : pas de prévision (`return []`) — idem
- `periodDistance = Math.round(cycleInfo.mean)` (moyenne, pas médiane) — idem
- Marge : `stdDeviation === null → 2` ; `stdDeviation < 1.5 → 1` (commentaire « threshold is chosen a little arbitrarily ») ; sinon `2` — idem
- Si `periodDistance - 5 < periodStartVariation` → pas de prévision (« otherwise predictions overlap ») — idem
- Boucle sur **3 cycles futurs** : date = dernier début + k × periodDistance, plus les jours ±1..±variation → fenêtre de 3 jours (±1) ou 5 jours (±2) — idem
- Détection d'un début de règles (`isMensesStart`) : saignement non exclu sans autre jour de saignement dans les `maxBreakInBleeding + 1` = 2 jours précédents (une pause d'1 jour ne crée pas de nouveau cycle) — idem
- Les jours marqués `exclude` (saignement/température/glaire exclus par l'utilisatrice) sont ignorés — idem et [lib/sympto-adapter.js](https://github.com/bloodyhealth/drip/blob/HEAD/lib/sympto-adapter.js)

**Statistiques — `lib/cycle-length.js`, `getCycleLengthStats()`**
- Calcule minimum, maximum, moyenne (arrondie à 2 décimales), médiane (classique pair/impair), et **écart-type corrigé (n−1)** ; `stdDeviation = null` si un seul cycle — [lib/cycle-length.js](https://github.com/bloodyhealth/drip/blob/HEAD/lib/cycle-length.js)
- Écran stats (`components/stats.js`) : affiche moyenne, min, max, écart-type et nombre de cycles — [components/stats.js](https://github.com/bloodyhealth/drip/blob/HEAD/components/stats.js)

**Présentation de l'incertitude à l'utilisatrice — `i18n/en/labels.js`, `bleedingPrediction`**
- « Your next period is likely to start in ${startDays} to ${endDays} days. » ; « …likely to start today or within the next N days » ; et rétrospectivement « Based on your documented data, your period was likely to start between X and Y. » — [i18n/en/labels.js](https://github.com/bloodyhealth/drip/blob/HEAD/i18n/en/labels.js)

**Fertilité — sympto 2.0.0 (`index.js`, `temperature.js`, `mucus.js`, `pre-ovulatory.js`, `minus-8-day-rule.js`)** — [sympto sur GitLab](https://gitlab.com/bloodyhealth/sympto) (lu dans le tarball npm 2.0.0)
- Sortie : `status.phases.{preOvulatory, periOvulatory, postOvulatory}` + `temperatureShift`, `mucusShift` ou `cervixShift`. Symptôme secondaire `mucus` (défaut) ou `cervix` (`index.js`).
- Phase pré-ovulatoire (infertile) **seulement si le cycle précédent a eu un décalage thermique détecté** (`if (!excludePreOvu && previousCycle)` puis `statusForLast.temperatureShift`) (`index.js`).
- Longueur par défaut de la phase pré-ovulatoire : **5 jours** (`pre-ovulatory.js`, `preOvuPhaseLength = 5`), coupée au premier jour de glaire fertile (`mucus > 1`) ou de col ouvert/mou (`opening > 0 || firmness > 0`).
- Règle « −8 » (`minus-8-day-rule.js`) : `preOvuLength = min(jours du 1er relevé haut des cycles précédents) − 8` ; appliquée si < 5 dans tous les cas ; elle ne peut **allonger** la phase au-delà de 5 j que si **≥ 12 cycles** avec 1er relevé haut connus.
- Température (`temperature.js`) : arrondi au 0,05 °C ; il faut ≥ 6 températures avant ; **LTL = max des 6 températures précédentes** ; candidat « first high measurement » si temp > LTL ; puis :
  - règle normale (rule 0) : les 2 suivantes > LTL et la 3ᵉ haute ≥ LTL + 0,2 °C → évaluation terminée au 3ᵉ jour haut ;
  - exception 1 (rule 1) : 3 suivantes > LTL (la 3ᵉ n'atteint pas +0,2) → 4ᵉ jour haut ;
  - exception 2 (rule 2) : exactement une des 2 suivantes ≤ LTL (ignorée) et la 4ᵉ ≥ LTL + 0,2 → fin au 4ᵉ.
  - marge flottante `errorMargin = 0.0001`.
- Glaire (`mucus.js`) : échelle 0-4 ; pic = meilleure qualité vue (≥ 2), suivie de 3 jours de qualité inférieure, et aucune meilleure qualité jusqu'à la fin de l'évaluation thermique ; fin d'évaluation = 3ᵉ jour après le pic.
- Phase post-ovulatoire (infertile) : commence le soir (`time: '18:00'`) du plus tardif des deux jours de fin d'évaluation (température vs glaire/col) — double contrôle Sensiplan (`index.js`).
- Particularité de code relevée : `index.js` compare `secondarySymptom > tempOver` (une chaîne 'mucus' à une date) au lieu de `secondarySymptomOver > tempOver` ; en pratique 'mucus' > '2…' est vrai donc le résultat est correct, mais c'est une coquille — [sympto index.js](https://gitlab.com/bloodyhealth/sympto)

### Inferences
- La prévision de drip est volontairement simple et transparente : moyenne de tout l'historique, sans fenêtre glissante ni pondération ; l'incertitude n'est pas un intervalle statistique mais un seuil binaire sur l'écart-type (±1/±2).
- L'utilisation de toute l'historique rend la prévision lente à s'adapter si les cycles évoluent (ex. contraception arrêtée, périménopause).
- `minus-8-day-rule.js` calcule l'écart via `LocalDate.compareTo(...) + 1` (js-joda) : selon l'implémentation js-joda, `compareTo` peut renvoyer une différence d'année/mois plutôt qu'un nombre de jours ; à vérifier avant de s'en inspirer (non testé ici).

### Gaps
- Je n'ai pas lu le dépôt GitLab sympto à sa dernière révision (seulement le tarball npm 2.0.0 utilisé par drip) ; la version GitLab peut différer.
- Les validations médicales des seuils (1,5 ; ±2) ne sont pas documentées dans le code.

## 2. Autres applications : Periodical, Mensinator, Euki, Peri, log28, Bluelight, Clue, OpenCycle, femtrack

### Takeaway
Toutes les applis lues utilisent une **moyenne arithmétique** des longueurs de cycle (pas de médiane, pas d'exclusion statistique d'aberrants hormis un plafond de longueur) et, pour la fertilité, soit **Knaus-Ogino** (plus court − 18 / plus long − 11 : Periodical, HA cyclist), soit **ovulation = longueur − 14** (Peri, Mensinator option, cyclia). Seules **Peri (TypeScript, MIT)** et **Mensinator (Kotlin, MIT)** sont réutilisables sous licence permissive.

### Cited Findings
**Periodical (Android, Java)**
- Source : Codeberg `askaaron/periodical` (pas GitHub), licence GPL-3.0-or-later, dernière mise à jour du dépôt 2026-11-15, version F-Droid 1.97 — [F-Droid metadata](https://gitlab.com/fdroid/fdroiddata/-/raw/master/metadata/de.arnowelzel.android.periodical.yml) ; [codeberg.org/askaaron/periodical](https://codeberg.org/askaaron/periodical) ; [F-Droid API](https://f-droid.org/api/v1/packages/de.arnowelzel.android.periodical)
- Fichier : `app/src/main/java/de/arnowelzel/android/periodical/PeriodicalDatabase.java`, méthode `loadCalculatedData()` (~l. 608-835) — [PeriodicalDatabase.java](https://codeberg.org/askaaron/periodical/src/branch/main/app/src/main/java/de/arnowelzel/android/periodical/PeriodicalDatabase.java)
- Défauts : `DEFAULT_PERIOD_LENGTH = 4`, `DEFAULT_LUTEAL_LENGTH = 14`, `DEFAULT_CYCLE_LENGTH = 183` (= longueur max de cycle prise en compte, plancher 60) — idem
- Moyenne : somme de **toutes** les longueurs ≤ `maximumcyclelength`, division entière (`cycleAverage /= count`) — idem
- Plus court / plus long : calculés sur les **~12 derniers cycles** (`countlimit = nbDébuts − 13`, commentaire « for the last 12 entries ») ; valeurs initiales 28/28 — idem
- Fenêtre fertile (méthode Ogino, commentaire « Ogino Method ») : `day >= cycleShortest − luteallength − 4` et `day <= cycleLongest − luteallength + 3` (soit plus court − 18 / plus long − 11 avec luteal = 14) ; ovulation = `length − luteallength` — idem
- Méthode des jours fixes (J8-J19) présente mais commentée — idem
- Prévision : **3 cycles futurs** de longueur `cycleAverage`, règles prévues = `periodlength` premiers jours ; pas d'intervalle d'incertitude — idem
- Cycles marqués `PERIOD_START_NOCALC` : affichés mais exclus des calculs (gestion manuelle des aberrants, ex. grossesse) — idem
- Particularité : pour les cycles futurs, `ovulationday` garde la valeur `length − luteallength` du **dernier cycle passé**, pas de la moyenne (variable non recalculée après la boucle) — idem (lecture du code, non testé)

**Mensinator (Android, Kotlin)**
- `EmmaTellblom/Mensinator`, MIT, dernier push 2026-11-01 — [GitHub](https://github.com/EmmaTellblom/Mensinator)
- `business/CalculationsHelper.kt`, `calculateNextPeriod()` : mode basique = **moyenne des N derniers intervalles** (`period_history`, défaut **5**), prochaine date = dernier début + `average.toLong()` (troncature) — [CalculationsHelper.kt](https://github.com/EmmaTellblom/Mensinator/blob/HEAD/app/src/main/java/com/mensinator/app/business/CalculationsHelper.kt)
- Mode avancé (`luteal_period_calculation == 1`) : moyenne de la phase lutéale sur les N dernières ovulations saisies (`ovulation_history`, défaut 5) ; prochaine règle = dernière ovulation + lutéale moyenne, ou, si des règles ont commencé après la dernière ovulation, début + phase folliculaire moyenne (`averageFollicalGrowthInDays`) + lutéale moyenne — idem
- `PeriodPrediction.kt` : aucune prévision si < 2 règles enregistrées — [PeriodPrediction.kt](https://github.com/EmmaTellblom/Mensinator/blob/HEAD/app/src/main/java/com/mensinator/app/business/PeriodPrediction.kt)
- `OvulationPrediction.kt` : ovulation prévue = début de règles (réel ou prévu) + phase folliculaire moyenne ; nécessite ≥ 2 ovulations saisies manuellement (pas de détection thermique) — [OvulationPrediction.kt](https://github.com/EmmaTellblom/Mensinator/blob/HEAD/app/src/main/java/com/mensinator/app/business/OvulationPrediction.kt)
- Statistiques : `averageCycleLength`, `averagePeriodLength`, `averageLutealLength`, `averageFollicalGrowthInDays` (arrondi 2 déc.) ; pas d'écart-type ni d'intervalle — [CalculationsHelper.kt](https://github.com/EmmaTellblom/Mensinator/blob/HEAD/app/src/main/java/com/mensinator/app/business/CalculationsHelper.kt)

**Euki (Android Java / iOS Swift)**
- `Euki-Inc/Euki-Android` et `Euki-iOS`, GPL-3.0, dernier push 2026-05-12 — [GitHub Euki-Android](https://github.com/Euki-Inc/Euki-Android)
- `manager/converter/CyclePeriodDataConverter.java` : jours de saignement séparés de **> 14 jours** = nouvelles règles ; moyenne sur les **5 derniers cycles** ; « variation » = max − min sur tous les cycles ; cycles masqués par l'utilisatrice (`hiddenCyclePeriods`) exclus — [CyclePeriodDataConverter.java](https://github.com/Euki-Inc/Euki-Android/blob/HEAD/app/src/main/java/com/kollectivemobile/euki/manager/converter/CyclePeriodDataConverter.java)
- `manager/CalendarManagerImpl.java`, `getPredictionRange()` : **4 périodes futures**, début = dernier début + k × `averageCycleLength.intValue()`, durée = durée moyenne des règles ; pas de marge d'incertitude — [CalendarManagerImpl.java](https://github.com/Euki-Inc/Euki-Android/blob/HEAD/app/src/main/java/com/kollectivemobile/euki/manager/CalendarManagerImpl.java)

**Peri (PWA/Ionic, TypeScript)**
- `IraSoro/peri`, MIT, dernier push 2026-12-09 — [GitHub](https://github.com/IraSoro/peri)
- `src/state/CalculationLogics.ts` : `getAverageLengthOfCycle` = moyenne arrondie des `maxDisplayedCycles` derniers cycles (cycle en cours de longueur 0 exclu via `length − 1`) ; `getForecastPeriodDates` = **6 cycles futurs** (+ le prochain) ; en cas de retard, le prochain cycle est prévu « à partir d'aujourd'hui » — [CalculationLogics.ts](https://github.com/IraSoro/peri/blob/HEAD/src/state/CalculationLogics.ts)
- Ovulation = longueur − 14 (`lutealPhaseLength = 14`) ; fenêtre affichée = 4 jours commençant à longueur − 16 ; phase « ovulation » = ±2 jours (`ovulationOnError = 2`) — idem ; doc [info/CALCULATION.md](https://github.com/IraSoro/peri/blob/HEAD/info/CALCULATION.md)
- Avec un seul cycle : affiche « Period is possible today » plutôt qu'un retard — idem
- Dépend de `date-fns` (fonctions `addDays`, `format`) — idem

**log28 (Android, Kotlin)**
- `wildeyedskies/log28`, LGPL-3.0, dernier push 2025-08-20 — [GitHub](https://github.com/wildeyedskies/log28)
- `CycleOverview.kt` : affichage basé sur `cycleLength` / `periodLength` (défauts 28 / 5) ; aucune logique de prévision avancée trouvée dans ce fichier — [CycleOverview.kt](https://github.com/wildeyedskies/log28/blob/HEAD/app/src/main/java/com/log28/CycleOverview.kt)

**Autres petits projets JS (MIT)** : `getify/youperiod.app` (JS, MIT, dernier push 2023-09-15), `electricg/period-tracker` (JS, MIT, 2025-03-18) — [recherche GitHub](https://github.com/search?q=period+tracker&type=repositories) ; algorithmes non lus.

### Inferences
- Le standard de fait dans l'open source est « moyenne des N derniers cycles + projection linéaire » ; seule drip (± selon l'écart-type) et cyclia (voir §3) affichent une marge d'incertitude.
- Le choix de la fenêtre (tout l'historique vs 5 derniers) est le paramètre qui varie le plus.

### Gaps
- **Period Tracker by Simplified / Bluelight** : application propriétaire, aucun code source public trouvé.
- **Clue** : pas d'application open source trouvée (Clue publie des recherches, pas son algorithme).
- **OpenCycle**, **femtrack** : aucun dépôt identifiable trouvé par la recherche GitHub/npm effectuée ; non vérifiés.
- Euki iOS non lu (supposé identique à Android).

## 3. Bibliothèques JS/TS (npm) et intégrations Gadgetbridge / Home Assistant

### Takeaway
Une seule bibliothèque npm sérieuse et permissive a été lue : **cyclia** (MIT, sans dépendance) qui propose moyenne, médiane, écart-type, moyenne mobile pondérée et une fenêtre d'incertitude ±max(2, round(σ)) avec un score de confiance. Côté Home Assistant, plusieurs intégrations Python existent (cyclist : Ogino + règle BBT 3/6 simplifiée ; licence non standard). Rien trouvé pour Gadgetbridge.

### Cited Findings
**cyclia (npm 1.2.0, MIT, aucune dépendance)**
- Dépôt `NextFutureHub/cyclia`, MIT, dernier push 2025-10-03 — [npm cyclia](https://www.npmjs.com/package/cyclia) ; [GitHub](https://github.com/NextFutureHub/cyclia)
- `dist/index.js` (source `src/utils/stats.ts`, `src/core/analytics.ts`) : `mean`, `median`, `stddev` (**population, division par n**), `weightedMovingAverage(xs, window)` avec poids 1..n (le plus récent pèse le plus) — [cyclia tarball](https://registry.npmjs.org/cyclia/-/cyclia-1.2.0.tgz)
- `analyzeHistory` : `irregular = sd > irregularityStdThreshold` (défaut **4 jours**) ; `dataQuality` = high si ≥ 6 intervalles, medium si ≥ 3, sinon low — idem
- Stratégies : `calendar` (moyenne de tous les intervalles, fenêtre ±2 j, confiance = min(1, n/10)) ; `wma` (défaut, moyenne pondérée des **5 derniers** intervalles, fenêtre ±3 j, confiance n/10 + 0,1) — idem
- Ajustement d'irrégularité : rayon = `max(2, round(std))`, confiance diminuée de 0,05 par jour de rayon au-delà de 2 (max −0,5) — idem
- Fertilité : ovulation = prochaines règles − `lutealPhaseDays` (défaut 14) ; fenêtre fertile = ovulation −5 j à +1 j — idem

**vani-cycle (npm 0.1.4)** : pas de licence déclarée, dépend de `date-fns` — [npm vani-cycle](https://www.npmjs.com/package/vani-cycle) ; non réutilisable faute de licence.

**@apiverve/menstrualcycle / ovulationcalculator** : clients d'une API distante (envoi des données à un serveur) — incompatible « privacy-first » — [npm @apiverve/menstrualcycle](https://www.npmjs.com/package/@apiverve/menstrualcycle)

**Home Assistant**
- `ringleader/cyclist` (licence « Other »/NOASSERTION, dernier push 2026-05-01) : `custom_components/cyclist/cycle_math.py` — fenêtre fertile = longueur − 18 à longueur − 11 (zone « basse » ±2 j autour), ovulation estimée = longueur − 14, `detect_bbt_shift` = 3 températures consécutives > moyenne des 6 précédentes + 0,1 (règle 3/6 simplifiée, sans règles d'exception Sensiplan), détection pic de glaire et LH — [cycle_math.py](https://github.com/ringleader/cyclist/blob/HEAD/custom_components/cyclist/cycle_math.py)
- `sjfehlen/flow-meter` (MIT, 2026-02-18) et `nremey/HA_menstrual_gauge` (MIT, marqué « deprecated », 2026-03-07) — [recherche GitHub](https://github.com/search?q=menstrual+home+assistant&type=repositories) ; algorithmes non lus.

**Projet de recherche** : `iurteaga/menstrual_cycle_analysis` (Python, MIT, 2023) — modèle statistique de recherche (Clue data), non lu en détail — [GitHub](https://github.com/iurteaga/menstrual_cycle_analysis)

### Inferences
- cyclia est la seule source permissive qui modélise explicitement l'incertitude ; son code est court et sans dépendance, donc facilement réécrit/repris en JS natif.
- La règle BBT de cyclist (moyenne des 6) diffère de Sensiplan (max des 6 + 0,2 °C) : moins rigoureuse.

### Gaps
- **Gadgetbridge** : aucune fonction de suivi menstruel trouvée dans cette recherche (non vérifié dans son code).
- Licence de `ringleader/cyclist` non standard : non lue.

## 4. Implications de licence et code réutilisable pour une PWA JS sans dépendance, potentiellement open source

### Takeaway
Réutilisable tel quel (avec mention du copyright MIT) : **cyclia**, **Peri**, **Mensinator**. **drip (GPL-3.0), Periodical (GPL-3.0+), Euki (GPL-3.0), sympto (AGPL-3.0+)** : la copie de code imposerait de publier la PWA sous GPL/AGPL ; on peut en revanche réimplémenter les règles (méthodes, seuils, formules) à partir de leur description, ce qui n'est pas couvert par le droit d'auteur.

### Cited Findings
- Licences relevées : drip GPL-3.0 [GitHub](https://github.com/bloodyhealth/drip) ; sympto AGPL-3.0-or-later [npm](https://registry.npmjs.org/sympto) ; Periodical GPL-3.0-or-later [F-Droid](https://gitlab.com/fdroid/fdroiddata/-/raw/master/metadata/de.arnowelzel.android.periodical.yml) ; Euki GPL-3.0 [GitHub](https://github.com/Euki-Inc/Euki-Android) ; log28 LGPL-3.0 [GitHub](https://github.com/wildeyedskies/log28) ; Peri MIT [GitHub](https://github.com/IraSoro/peri) ; Mensinator MIT [GitHub](https://github.com/EmmaTellblom/Mensinator) ; cyclia MIT [npm](https://www.npmjs.com/package/cyclia)
- L'AGPL ajoute l'obligation de fournir le source aux utilisateurs d'un service réseau — pertinent pour une PWA servie en ligne — [texte AGPL v3 (fichier LICENSE de sympto)](https://gitlab.com/bloodyhealth/sympto)

### Inferences
- Recette recommandée pour une PWA MIT sans dépendance :
  1. Stats (drip `getCycleLengthStats`, à réécrire) : min, max, moyenne, médiane, écart-type n−1.
  2. Prévision : moyenne pondérée des 5-6 derniers cycles (cyclia, MIT) ou médiane ; exclure les cycles > 99 j (drip) et permettre l'exclusion manuelle d'un cycle (Periodical `NOCALC`, Euki « hidden », drip `exclude`).
  3. Incertitude : fenêtre ±max(2, round(σ)) (cyclia) ou ±1/±2 selon σ < 1,5 (drip) ; aucune prévision sous 3 cycles (drip) ; texte « vos règles devraient commencer dans X à Y jours » (drip).
  4. Fertilité calendaire : Knaus-Ogino plus court − 18 / plus long − 11 sur les 12 derniers cycles (Periodical) ; afficher comme estimation, pas comme contraception.
  5. Symptothermie : réimplémenter Sensiplan d'après la spécification (6 basses, LTL = max, +0,2 °C, 2 exceptions, pic de glaire +3, règle des 5 jours / −8 avec ≥ 12 cycles) — sans copier sympto (AGPL).
- Attention aux points relevés dans le code GPL qu'il ne faut pas reproduire : coquille `secondarySymptom > tempOver` (sympto), `compareTo` js-joda pour un nombre de jours (sympto, à vérifier), ovulation future basée sur le dernier cycle et non la moyenne (Periodical), division entière/troncature des moyennes (Periodical, Mensinator).

### Gaps
- Pas d'avis juridique : la frontière entre « réimplémenter une règle » et « œuvre dérivée » relève d'un juriste ; l'inférence ci-dessus suit la pratique courante (les idées/méthodes ne sont pas protégées).
