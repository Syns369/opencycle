# Symptômes/signaux au-delà des dates de règles, et statistiques descriptives à montrer

## 1. Grands jeux de données d'apps de suivi : ce qu'ils ont trouvé

### Takeaway
Les données Clue et Natural Cycles donnent des repères chiffrés solides : cycle moyen ~29-30 j, règles ~4 j, variabilité intra-personne ~2,6 j (écart-type), phase lutéale ~12,4 j (pas 14), et la variabilité vient surtout de la phase folliculaire. L'humeur, les signes vitaux et la sexualité varient nettement avec le cycle ; le sommeil beaucoup moins.

### Cited Findings
- Li et al. 2020 (npj Digit Med, Clue) : 378 694 utilisatrices, 4,9 M cycles naturels. Métrique proposée : CLD (cycle length difference) = |longueur cycle n − longueur cycle n−1| — [Li et al. 2020, PMC7250828](https://pmc.ncbi.nlm.nih.gov/articles/PMC7250828)
- Li 2020 : groupe « consistently highly variable » = CLD médian > 9 jours (seuil choisi au coude de la distribution cumulée) ; 7,68 % des utilisatrices — [PMC7250828](https://pmc.ncbi.nlm.nih.gov/articles/PMC7250828)
- Li 2020 : cycle toutes utilisatrices moyenne 29,73 ± 5,73 j (médiane 29) ; groupe non variable 29,45 ± 4,98 (méd. 29) ; groupe très variable 37,04 ± 13,71 (méd. 34). Durée des règles 4,08 ± 1,76 j (méd. 4), presque identique entre groupes (4,07 vs 4,28). CLD médian moyen : 3,04 j (non variable) vs 17,48 j (très variable) — [PMC7250828](https://pmc.ncbi.nlm.nih.gov/articles/PMC7250828)
- Li 2020, nettoyage des oublis de saisie : cycles > 90 j exclus ; utilisatrices avec seulement 2 cycles exclues ; un cycle est marqué « atypiquement long » si son CLD dépasse le CLD médian de l'utilisatrice d'au moins 10 j (le plus long de la paire est exclu). 42 % des utilisatrices avaient ≥1 cycle marqué ; dans 89,18 % des cycles exclus, aucune saisie liée aux saignements dans la fenêtre attendue (= oubli probable) — [PMC7250828](https://pmc.ncbi.nlm.nih.gov/articles/PMC7250828)
- Li 2020 : les deux groupes diffèrent significativement dans les profils de saisie de symptômes (flux abondant, spotting, crampes, douleur d'ovulation, céphalées, seins sensibles, émotions/SPM) ; ex. le groupe très variable a plus souvent jamais saisi « règles abondantes » (OR 1,73) mais plus souvent saisi systématiquement spotting (OR 1,73), seins sensibles (OR 1,72), céphalées (OR 1,66) — [PMC7250828](https://pmc.ncbi.nlm.nih.gov/articles/PMC7250828)
- Bull et al. 2019 (npj Digit Med, Natural Cycles) : 612 613 cycles ovulatoires, 124 648 utilisatrices, cycle moyen 29,3 j ; phase folliculaire 16,9 ± 5,3 j (IC95 % 10-30), lutéale 12,4 ± 2,4 j (IC95 % 7-17) ; seulement 13 % des cycles font 28 j — [Bull 2019, PMC6710244](https://pmc.ncbi.nlm.nih.gov/articles/PMC6710244)
- Bull 2019 : variation intra-utilisatrice = écart-type de ses longueurs de cycle, moyenne 2,6 ± 2,5 j (≈2,9 j à 18-24 ans, ≈2,4 j à 40-45 ans) ; IMC > 35 : +0,4 j. Folliculaire de 10,4 j (cycles très courts) à 26,8 j (très longs) vs lutéale 8,0-12,9 j → la longueur du cycle dépend surtout de la phase folliculaire ; 18 % des cycles ont une lutéale < 11 j — [PMC6710244](https://pmc.ncbi.nlm.nih.gov/articles/PMC6710244)
- Bull 2019 : règles (hors spotting) 4,0 ± 1,5 j, de 4,2 j (18-24 ans) à 3,7 j (40-45 ans). BBT : hausse de 0,2-0,3 °C après l'ovulation. Les auteurs affirment que les apps calendaires (ovulation = règles suivantes − 14 j) ne sont pas fiables pour la fenêtre fertile. Étude financée par Natural Cycles — [PMC6710244](https://pmc.ncbi.nlm.nih.gov/articles/PMC6710244)
- Pierson et al. 2021 (Nature Human Behaviour, Clue) : 241 M observations, 3,3 M femmes, 109 pays, 15 dimensions. Le cycle menstruel a la plus forte amplitude (vs cycles quotidien, hebdo, saisonnier) pour 7/9 dimensions d'humeur/sexualité et les 3 signes vitaux ; sommeil et exercice plus stables sur le cycle (sommeil plutôt lié à la semaine). Baisse d'humeur juste avant les règles ; après le début des règles, énergie/concentration/sociabilité remontent. Effets de même direction dans tous les pays — [Stanford Medicine](https://med.stanford.edu/news/insights/2021/02/menstrual-cycle-more-powerful-than-daily-weekly-and-seasonal-cycles-in-command-of-mood-vital-signs.html) ; [article PDF](https://homes.cs.washington.edu/~althoff/docs/nature_human_behavior_cycles_2021.pdf)
- Symul et al. 2019 (npj Digit Med) : apps symptothermiques Sympto et Kindara, > 2,7 M cycles, > 30 M jours ; Sympto détecte automatiquement la fenêtre fertile, Kindara laisse l'utilisatrice interpréter ; ovulation estimée par modèle de Markov caché à partir de glaire + température — [Symul 2019 PDF EPFL](https://infosciences.epfl.ch/record/268599/files/s41746-019-0139-4.pdf) ; [EPFL news](https://actu.epfl.ch/news/are-fertility-apps-useful)

### Inferences
- Valeurs par défaut raisonnables pour un a priori (cold start) : cycle 29 j, règles 4 j, lutéale 12-13 j, écart-type intra 2-3 j.
- La règle Li 2020 (exclure un cycle si CLD > CLD médian + 10 j, et cycles > 90 j) est triviale en JS et utile pour ne pas fausser moyenne/variabilité avec des oublis ; mieux : demander à l'utilisatrice « avez-vous oublié de saisir des règles ? » plutôt qu'exclure en silence.

### Gaps
- Publications Flo : non trouvées/vérifiées dans cette recherche.
- Apple Women's Health Study : seuls les critères de déviation ont été consultés (voir §3), pas les résultats de cohorte.

## 2. Les symptômes/signaux améliorent-ils la prédiction des règles ou de l'ovulation ? De combien ?

### Takeaway
Le seul gain chiffré solide vient de la température (BBT ou capteur nocturne) : elle confirme l'ovulation a posteriori et améliore modestement la prédiction des règles suivantes (MAE 1,70 vs 1,90 j avec Apple Watch). Aucune preuve publiée trouvée que douleur, humeur, seins sensibles, peau, libido améliorent la prédiction de la date des règles ; leur intérêt est descriptif.

### Cited Findings
- Étude prospective Human Reproduction 2025 (Apple + chercheurs ; 260 participantes, 889 cycles ; vérité terrain = test LH positif + 1 j) : avec signal de température poignet ≥ 0,2 °C, ovulation estimée en cycle en cours MAE 1,59 j (80 % à ±2 j), en cycle terminé MAE 1,22 j (89 % à ±2 j) ; prochaine date des règles MAE 1,65 j (89,4 % à ±3 j) — [Human Reproduction 40(3):469](https://academic.oup.com/humrep/article/40/3/469/7997016)
- Même étude, toutes les données de température comprises, comparaison à la méthode calendaire : ovulation (en cours) 1,91 vs 2,35 j ; ovulation (terminé) 1,66 vs 2,03 j ; prochaines règles 1,70 vs 1,90 j (88 % vs 84 % à ±3 j). Algorithmes propriétaires non décrits — [Human Reproduction](https://academic.oup.com/humrep/article/40/3/469/7997016)
- Apple : estimation d'ovulation rétrospective via le décalage biphasique de température poignet ; il faut ~2 cycles de port nocturne ; l'ovulation peut survenir sans décalage visible — [Apple Support 120357](https://support.apple.com/120357)
- Oura (pilote, 22 femmes) : température cutanée nocturne du doigt plus élevée en phase lutéale (~0,3 °C), prometteuse pour suivre le cycle — [Maijala et al. 2019, BMC Womens Health](https://pmc.ncbi.nlm.nih.gov/articles/PMC6883568)
- Urteaga et al. (Clue, > 186 000 personnes, > 2 M cycles) : modèle génératif hiérarchique de la longueur du cycle avec variable s = nombre de cycles « sautés » (oubli de saisie) cachés dans un cycle observé ; en tenir compte réduit l'erreur de prédiction vs supposer le cycle saisi exact, et la prédiction se met à jour chaque jour du cycle en cours — [arXiv 2102.12439](https://arxiv.org/pdf/2102.12439) ; [JAMIA, PMC8714275](https://pmc.ncbi.nlm.nih.gov/articles/PMC8714275)
- Yu et al. 2022 (BBT + fréquence cardiaque, cycles irréguliers, ML) : prédiction des règles accuracy 75,9 %, sensibilité 36,3 %, spécificité 84,4 %, AUC 0,68 — gain faible — [Reprod Biol Endocrinol 2022](https://link.springer.com/10.1186/s12958-022-00993-4)
- Méthode symptothermique (BBT + glaire), Frank-Herrmann 2007 : 900 femmes, 17 638 cycles, 0,4-0,6 grossesse non prévue/100 femmes/an en usage correct — preuve que glaire + température localisent bien la fenêtre fertile — [Frank-Herrmann 2007, PubMed 17314078](https://pubmed.ncbi.nlm.nih.gov/17314078/)
- Règle de température « 3 au-dessus de 6 » : 3 relevés consécutifs au-dessus des 6 précédents, le 3e ≥ 0,2 °C au-dessus du plus haut des 6 ; une valeur basse peut être ignorée (exception) — [Daysy, règles NFP](https://daysy.me/learn-more/learn-your-cycle/nfp-rules/) (source commerciale, non officielle Sensiplan)
- Sensiplan fonctionne toujours en « double contrôle » (température + glaire/col), et observe aussi douleur d'ovulation, seins, saignements ; règles détaillées non publiées sur le site (livre/formation) — [Sensiplan](https://www.sensiplan.de/en/)
- Revue systématique 2026 (40 études) : majorité observationnelles, auto-déclarées ; la satisfaction est liée à la précision perçue, pas validée — [JMIR mHealth 2026](https://mhealth.jmir.org/2026/1/e92968/PDF)

### Inferences
- Implémentable simplement en JS : (1) détection du décalage thermique « 3 au-dessus de 6 + 0,2 °C » → jour d'ovulation estimé = dernier jour bas (définition Bull 2019) ; (2) une fois l'ovulation confirmée, prédire les règles = ovulation + lutéale personnelle (moyenne de ses lutéales passées, défaut 12-13 j) au lieu de la moyenne des cycles — cohérent avec le fait que la lutéale varie peu ; (3) test LH positif → ovulation ≈ J+1.
- Douleur, humeur, énergie, sommeil, peau, libido, seins : à présenter comme profils descriptifs par phase (§4), pas comme entrées de prédiction.
- Ne jamais présenter la fenêtre fertile comme contraceptive sans méthode validée.

### Gaps
- Règles Sensiplan officielles complètes (pic de glaire + 3e jour au soir, règle des 5 premiers jours, règle « −8 ») : non vérifiées sur source primaire.
- Billings/Creighton : non couverts.
- Pas de chiffre trouvé sur le gain de prédiction des règles apporté par la glaire seule ou par des symptômes non thermiques.

## 3. Définitions médicales pour les statistiques et signalement responsable des anomalies

### Takeaway
FIGO 2018 : fréquence normale 24-38 j (> 38 = peu fréquent, < 24 = fréquent) ; régularité = écart plus court/plus long cycle ≤ 7 j (26-41 ans) ou ≤ 9 j (18-25 et 42-45 ans). Apple applique des critères simples sur 6 mois qui sont un modèle direct pour des alertes non diagnostiques.

### Cited Findings
- FIGO 2018 (Munro, Critchley, Fraser, Int J Gynecol Obstet 2018;143:393-408) : fréquence normale 24-38 j ; > 38 j = peu fréquent ; < 24 j = fréquent ; régulier si (plus long − plus court) ≤ 7 j à 26-41 ans, ≤ 9 j à 18-25 ou 42-45 ans ; équivalence ±4 j autour de la moyenne — [StatPearls, Physiology Menstrual Cycle](https://pubmed.ncbi.nlm.nih.gov/29763196/) ; [Merck Manual, paramètres normaux](https://www.merckmanuals.com/professional/multimedia/table/normal-menstrual-parameters)
- Une table plus ancienne par percentiles donne une plage « régulière » plus large (±2 à 20 j) : les seuils ne sont pas universels — [OUP, normal limits](https://academic.oup.com/view-large/57261345)
- Apple « Cycle deviations » (sur les 6 derniers mois saisis) : cycles irréguliers = ≥ 17 j d'écart entre le plus court et le plus long ; règles peu fréquentes = 1 ou 2 règles en 6 mois ; règles prolongées = saignement ≥ 10 j survenu ≥ 2 fois ; spotting persistant = spotting dans ≥ 2 cycles — [HealthKit irregularMenstrualCycles](https://developer.apple.com/documentation/healthkit/hkcategorytypeidentifier/irregularmenstrualcycles.md) ; [prolongedMenstrualPeriods](https://developer.apple.com/documentation/healthkit/hkcategorytypeidentifier/prolongedmenstrualperiods.md) ; [infrequentMenstrualCycles](https://developer.apple.com/documentation/healthkit/hkcategorytypeidentifier/infrequentmenstrualcycles.md) ; [persistentIntermenstrualBleeding](https://developer.apple.com/documentation/healthkit/hkcategorytypeidentifier/persistentintermenstrualbleeding.md)
- Apple : la notification demande d'abord de vérifier l'historique saisi ; l'échantillon n'est enregistré que si l'utilisatrice confirme ; détection désactivée si un « facteur de cycle » (grossesse, contraception, etc.) récent/en cours est saisi — [Apple Support Cycle Tracking](https://support.apple.com/en-us/HT210407)
- Apple Women's Health Study : définitions de recherche différentes (règles prolongées = ≥ 2 règles ≥ 10 j sur 180 j ; spotting = au moins une fois dans chacune de 2 fenêtres de 90 j consécutives) — [PMC9877138](https://pmc.ncbi.nlm.nih.gov/articles/PMC9877138/) ; [Apple Newsroom 2023](https://www.apple.com/newsroom/2023/03/findings-from-apple-womens-health-study-advance-science-around-menstrual-cycles)
- Variabilité à afficher : CLD (|Δ| entre cycles successifs) et son médian, seuil « très variable » > 9 j — [Li 2020](https://pmc.ncbi.nlm.nih.gov/articles/PMC7250828) ; écart-type des longueurs (moyenne population 2,6 j) — [Bull 2019](https://pmc.ncbi.nlm.nih.gov/articles/PMC6710244)

### Inferences
- Statistiques simples en JS, toutes O(n) : moyenne/médiane/min/max de cycle et de règles ; écart (max − min) sur 6 mois et sur 12 mois ; écart-type ; CLD médian ; nombre de cycles hors 24-38 j ; jours de spotting hors règles par cycle.
- Signalement responsable : reprendre les critères Apple (ou FIGO) en langage non diagnostique (« votre historique montre X ; si cela persiste, en parler à un·e professionnel·le »), demander d'abord de vérifier les saisies (oublis), exiger un minimum de cycles (ex. ≥ 3-6), désactiver en cas de grossesse/contraception/post-partum, et utiliser médiane plutôt que moyenne.
- Durée de règles « normale » ≤ 8 j selon FIGO 2018 : connu mais non vérifié ici sur la source primaire (voir Gaps) ; le seuil Apple de 10 j est plus prudent.

### Gaps
- Texte original FIGO 2018 non consulté (NCBI bloqué) ; seuil de durée des règles (≤ 8 j) et définitions de volume non vérifiés.
- Statistiques affichées par Clue, Flo, drip : non vérifiées dans cette recherche.

## 4. Analyse des symptômes par phase

### Takeaway
La méthode standard des grandes études est d'aligner chaque jour sur le début des règles (jour 1, 2…) et/ou à rebours sur les règles suivantes (−1, −2…), puis de calculer pour chaque jour aligné la proportion de jours où un symptôme est saisi ; c'est simple à faire en JS.

### Cited Findings
- Pierson 2021 : comparaison des amplitudes de variation d'une dimension selon le cycle menstruel vs cycles quotidien/hebdo/saisonnier ; pics près du début des règles (humeur basse juste avant) — [Pierson 2021 PDF](https://homes.cs.washington.edu/~althoff/docs/nature_human_behavior_cycles_2021.pdf)
- Li 2020 : compare des proportions de saisie de symptômes par cycle et par utilisatrice (« rarement saisi » < 0,05 ; « toujours saisi » > 0,95) — [PMC7250828](https://pmc.ncbi.nlm.nih.gov/articles/PMC7250828)
- L'engagement de saisie biaise les données (un symptôme non saisi ≠ absent) — [Li 2020](https://pmc.ncbi.nlm.nih.gov/articles/PMC7250828)

### Inferences
- En JS : pour chaque jour saisi, calculer `jourDepuisDebut` et `joursAvantProchaines` ; tableau de fréquence symptôme × jour (ou × phase : règles, folliculaire, ovulation ±2 j, lutéale, 5 derniers jours avant règles) ; dénominateur = jours où l'utilisatrice a saisi quelque chose (pas tous les jours) pour limiter le biais d'engagement.
- Aligner sur les règles suivantes est préférable pour les symptômes prémenstruels (lutéale stable ~12-13 j), sur le début des règles pour flux/crampes.
- Afficher seulement après ≥ 3 cycles avec saisies, et formuler en « tendance observée chez vous », pas en norme.

### Gaps
- Méthode exacte de Pierson (modèle de régression) non lue en détail.
