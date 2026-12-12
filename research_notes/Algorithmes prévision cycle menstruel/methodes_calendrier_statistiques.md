# Algorithmes de prévision du cycle à partir des seules dates de début de règles (méthodes calendrier et statistiques)

## 1. Règles calendrier : Knaus-Ogino (rythme), Standard Days Method / CycleBeads, TwoDay

### Takeaway
Knaus-Ogino (shortest−18 / longest−11) and SDM (days 8–19, for cycles of 26–32 days) are trivial to code from period dates only. SDM is the only one with a solid prospective efficacy trial: 4.8 pregnancies per 100 women-years with correct use, 12 with typical use. TwoDay needs daily secretion observations, so it cannot run from period dates alone.

### Cited Findings
- **Knaus-Ogino / calendar rhythm rule**: first fertile day = (shortest cycle of the last 6–12 cycles) − 18; last fertile day = (longest cycle) − 11. Worked example: shortest 26 and longest 32 give fertile days 8–21. — [Mayo Clinic](https://www.mayoclinic.org/tests-procedures/rhythm-method/about/pac-20390918); [AAFP 2012 Natural Family Planning](https://www.aafp.org/pubs/afp/issues/2012/1115/p924.html)
- Effectiveness of the calendar rhythm method: typical use about 76% (about 24–25 pregnancies per 100 women-years for FABMs overall). The evidence comes from low-quality uncontrolled trials. — [AAFP 2012](https://www.aafp.org/pubs/afp/issues/2012/1115/p924.html); [Wikipedia, Calendar-based methods](https://wikipedia.com/wiki/Rhythm_Method) (secondary)
- Cleveland Clinic advises against the rhythm method if cycles are < 26 or > 32 days. — [Cleveland Clinic](https://my.clevelandclinic.org/health/treatments/17900-rhythm-method)
- In Johnson 2018 (949 women, LH surge measured over one cycle), the rhythm method included the ovulation day in 89% of cases but gave a window averaging 11 days. The "simple calendar method" gave a 2-day window that contained ovulation in only 22% of cases. — [Johnson, Marriott, Zinaman 2018, Curr Med Res Opin 34(9):1587-94](https://www.tandfonline.com/doi/10.1080/03007995.2018.1475348) (authors employed by SPD/Clearblue: conflict of interest)
- **Standard Days Method (SDM)**: women whose cycles are usually 26–32 days long treat cycle days 8–19 (12 days, day 1 = first day of bleeding) as fertile. — [Arévalo, Jennings, Sinai 2002, Contraception (IRH PDF)](https://www.irh.org/wp-content/uploads/2013/04/Efficacy_SDM_2002.pdf)
- SDM design: a computer simulation combined day-specific conception probabilities with the distribution of the ovulation day. For cycles of 26–32 days, the maximum daily probability of pregnancy outside days 8–19 is 0.007, and 0.011 if all cycles are included. The method stays "almost as effective" when at most 2 cycles in 12 months fall outside 26–32. — [Arévalo 2002](https://www.irh.org/wp-content/uploads/2013/04/Efficacy_SDM_2002.pdf)
- SDM trial: 478 women aged 18–39 (Bolivia, Peru, Philippines), 4,035 cycles. First-year pregnancy rate: **4.8 (95% CI 2.33–7.11) with correct use**, 5.7 counting condom/withdrawal on fertile days, and **12 (CI 8.47–15.33) for all cycles (typical use)**. Exit rule: removed from the study after **2 cycles outside 26–32 days**, which happened to 28% of the sample. — [Arévalo 2002](https://www.irh.org/wp-content/uploads/2013/04/Efficacy_SDM_2002.pdf)
- CycleBeads: 32 colour-coded beads, one per day, with beads 8–19 marked white (fertile). — [IRH via search results / clinician.com](https://www.clinician.com/articles/66525-standard-days-method-family-planning-option)
- **TwoDay Method**: the woman considers herself fertile if she notices secretions (anything other than blood or semen) **today or yesterday**. Trial: 450 women aged 18–39, up to 13 cycles. Correct-use pregnancy rate is about 3.5 per 100 per year (figure from a news report, not checked against the full text). — [Arévalo et al. 2004, Fertil Steril 82(4):885-92, IRH](https://www.irh.org/wp-content/uploads/2013/04/TwoDay_Method_Efficacy_2004.pdf); [IRH summary](https://irh.org/resource-library/efficacy-of-the-new-twoday-method-of-family-planning/)

### Inferences
- In JS, SDM is `fertile = day >= 8 && day <= 19`, plus an eligibility flag `cycles out of [26,32] in last 12 months >= 2 → SDM not applicable`.
- Knaus-Ogino: `start = min(last6to12) - 18; end = max(last6to12) - 11`. The window widens quickly when cycles vary: a 7-day spread gives about 14 fertile days.
- TwoDay is out of scope for an app that uses only period dates (it needs a daily secretion entry).
- The efficacy figures are contraceptive efficacy. They do not measure how accurately the window is predicted. An app that displays these windows should not present them as contraception without a medical framework.

### Gaps
- I could not find a primary RCT of the Knaus-Ogino rule itself. The effectiveness numbers are pooled FABM figures from secondary sources.
- The 3.5/100 figure for TwoDay is not confirmed from the full text.

## 2. Simple predictors (mean, median, EMA, last cycle) and handling of outliers/skips

### Takeaway
On Clue data (186,108 users, 10 cycles → predict the 11th), the mean and the median of past cycles perform almost identically (RMSE 7.50 vs 7.49 days). A hierarchical model that handles skipped logging gains only a little at day 0 (7.38). The large RMSE comes from rare outliers (forgotten logging). For regular users, the median absolute error is about 1.5 days.

### Cited Findings
- Li, Urteaga, Shea, Vitzthum, Wiggins, Elhadad 2021, "A generative, predictive model for menstrual cycle lengths that accounts for potential self-tracking artifacts in mobile health data" (arXiv 2102.12439, extending a NeurIPS 2020 ML4MH workshop paper). Clue data: 378,694 users and 117M events. Cohort: ages 21–33, no hormonal contraception, ≥ 11 cycles, giving 186,108 users and 2,047,166 cycles; cycle length 30.71 ± 7.90 (median 29). Cycles with no period logged within 90 days were removed. — [arXiv 2102.12439](https://arxiv.org/abs/2102.12439)
- Baselines: "Mean and median baselines: the predicted next cycle for each user is the average (or median) of their previously observed cycle lengths", plus CNN, LSTM and RNN. — [arXiv 2102.12439 (PDF)](https://arxiv.org/pdf/2102.12439)
- **RMSE at day 0 (I = 186K)**: Mean 7.497 · Median 7.489 · CNN 8.027 · LSTM 7.402 · RNN 7.763 · proposed model with s = 0 7.562 · **full proposed model 7.382**. — [arXiv 2102.12439](https://arxiv.org/pdf/2102.12439)
- **RMSE at day 40 of the cycle with no period yet**: Mean 21.9 · Median 23.4 · LSTM 22.7 · **proposed 11.8**. Updating the prediction as days pass, and allowing for a skipped log, makes a large difference once the predicted date is past. — [arXiv 2102.12439](https://arxiv.org/pdf/2102.12439)
- Users with "non-variable" cycles: median absolute error **1.5 days**. Error rises with the user's median CLD (median of |d_c − d_{c−1}|; e.g. [30,40,25,30] gives CLD [10,15,5] and median 10). A prior study reached RMSE 1.6 on "standard" cycles only, in an app for athletes. — [arXiv 2102.12439](https://arxiv.org/pdf/2102.12439)
- The authors note that a few users who had never skipped but did skip the last cycle "skew RMSE computations". RMSE is therefore dominated by outliers. — [arXiv 2102.12439](https://arxiv.org/pdf/2102.12439)
- Urteaga et al. 2021 (MLHC, PMLR 149), 50,000 Clue users, 10 → 11th cycle. Poisson (mode): MAE 3.451, MedianAE 2.0. Generalized Poisson (mode): MAE 3.459, MedianAE 2.0. LSTM: MAE 3.626, MedianAE 2.071. CNN: MAE 4.379. This paper has no mean/median baseline. — [Urteaga et al. 2021, PMC8782440](https://pmc.ncbi.nlm.nih.gov/articles/PMC8782440/); [PMLR](https://proceedings.mlr.press/v149/urteaga21a.html)
- Bortot, Masarotto, Scarpa 2010 (Biostatistics 11:741-755) fitted a per-woman state-space model for sequential prediction of cycle length. I did not get access to the numeric results. — [UniPD record](https://www.research.unipd.it/handle/11577/2450338)
- Expected variability: the per-user SD of cycle length is 2.6 ± 2.5 days (Natural Cycles, 124,648 users). — [Bull et al. 2019, npj Digit Med](https://pmc.ncbi.nlm.nih.gov/articles/PMC6710244/)
- Soumpasis 2020 (32,595 users, 75,982 cycles): 87% of cycles are 23–35 days, and more than half of users have cycles that vary by ≥ 5 days. — [Soumpasis, Grace, Johnson 2020, Hum Reprod Open](https://pubmed.ncbi.nlm.nih.gov/32328534/)

### Inferences
- Mean and median give the same accuracy on average. The median is more robust to an isolated outlier (a double cycle from a missed log), so it is the right default. Recommended: **median of the last 6 cycles** (or a trimmed mean), after excluding the outliers below.
- Simple JS skip/outlier detection, inspired by Li's model where an observed cycle ≈ (s+1)·λ: if `len ≈ k × median` (k = 2 or 3, ±20%) → probably a missed log; exclude it or split it. Also exclude cycles > 90 days (Li's criterion) and < ~15 days (Bull: < 1% of cycles are 15–20 days).
- Uncertainty band: next period = last start + median ± max(2, round(SD or MAD×1.4826 of the last cycles)). Bull's per-user SD of 2.6 days implies ±2–3 days is an irreducible floor for an average user.
- Online update (the key lesson from Li): when the predicted date has passed, do not keep showing a date in the past. Recompute it conditionally (P(cycle > days elapsed)), or offer "late / forgot to log?".
- The hierarchical Bayesian model (Gamma-Poisson + Beta-Geometric) can be done in JS: the population hyperparameters are fixed once (from the literature) and per-user inference is a sum over s = 0..S. The gain at day 0, though, is small (RMSE 7.38 vs 7.49).

### Gaps
- No primary source found that compares **EMA/weighted average** and **last cycle** against mean/median with % within ±1/±2/±3 days. The "75% within ±2 days" figures I found come from unsourced blogs, so I did not use them.
- No published MAE for the mean/median in Li 2021 (only RMSE). The Li and Urteaga hyperparameters fitted on Clue are not published in the text.

## 3. Hierarchical Bayesian / statistical models

### Takeaway
The Columbia/Clue models (Li 2021; Urteaga 2021) model each observed length as Poisson or Generalized Poisson with mean λ_i·(s+1), where s is the number of unlogged cycles ~ truncated Geometric(π_i). They use Gamma/Beta priors, hyperparameters fitted by type-II maximum likelihood, and a predictive distribution that is updated day by day. The Generalized Poisson gives much narrower and better-calibrated intervals.

### Cited Findings
- **Li 2021**: d_{i,c} ~ Pois(λ_i (s_{i,c}+1)); s_{i,c} ~ truncated Geometric(π_i) on {0..S}, p(s) = π^s(1−π)/(1−π^{S+1}); λ_i ~ Gamma(α, β); π_i ~ Beta(γ, δ). Hyperparameters by type-II ML, with a Monte Carlo approximation of the marginal likelihood. Once the hyperparameters are learned, a new user can be predicted without other users' data, which the authors present as a privacy benefit. — [arXiv 2102.12439](https://arxiv.org/pdf/2102.12439)
- **Urteaga 2021**: replaces the Poisson with a Generalized Poisson GP(x|λ,ξ) = λ(λ+ξx)^{x−1} e^{−λ−ξx}/x!. ξ < 0 gives under-dispersion, which suits cycles that are more regular than Poisson (variance = mean ≈ 29 days would be far too wide). Priors: λ_i ~ Gamma(κ, γ), ξ_i | λ_i ~ shifted/scaled Beta, π_i ~ Beta(α, β); observed x ~ GP((s+1)λ, ξ). — [PMC8782440](https://pmc.ncbi.nlm.nih.gov/articles/PMC8782440/)
- Width of the central prediction interval at day 0 (in days), Poisson vs GP: 2.925 vs **1.846** for 20% mass, 7.835 vs **4.940** for 50%, 15.248 vs **9.692** for 80%. (The paper's table labels these α = 0.8/0.5/0.2.) Scores (higher is better), Poisson vs GP: Brier −0.931 vs −0.910, CRPS −2.922 vs −2.740. Neural networks are poorly calibrated. Training time: Poisson 393 s vs GP 36,094 s. — [PMC8782440](https://pmc.ncbi.nlm.nih.gov/articles/PMC8782440/)
- Calibration was evaluated with PIT histograms, marginal calibration plots, and Brier/spherical/log/CRPS scores. — [PMC8782440](https://pmc.ncbi.nlm.nih.gov/articles/PMC8782440/)
- Bortot et al. 2010: a state-space (dynamic) model of the cycle-length series per woman. — [UniPD](https://www.research.unipd.it/handle/11577/2450338); [Fukaya et al. 2017 (citing context)](https://arxiv.org/pdf/1606.02536v1)

### Inferences
- In JS without a library, the per-user posterior predictive is computed by summing over a grid of λ (or by Gamma-Poisson conjugacy when s = 0 is fixed, which gives a negative binomial). Marginalising over s = 0..2 is a 3-term loop. This is feasible: a few hundred operations.
- A simpler pragmatic alternative that keeps calibration: an empirical distribution of the user's cycles shrunk toward a population prior (e.g. mean 29, SD ~ 2.6–5), giving the next start date as a probability per day.
- Training the hyperparameters is not feasible on the phone and not needed: plug in values from the literature (e.g. population mean ~29–30 days).

### Gaps
- The fitted hyperparameter values (α, β, γ, δ, κ, ξ) are not given in the text I read, so they would have to be re-estimated or taken from population statistics (Bull 2019).
- Bull et al. 2019 does not propose a predictive model of cycle length; it is descriptive.

## 4. Ovulation estimate: "next period − 14", luteal-phase variability, fertile window

### Takeaway
The luteal phase is more stable (12.4 ± 2.4 days in Bull, 14.13 ± 1.41 in Lenton) than the follicular phase (16.9 ± 5.3), which justifies "predicted next period − 12 to 14". Ovulation day still varies by about 10 days for the same cycle length, so a calendar-based fertile window (Wilcox: the 6 days ending on ovulation) is unreliable for a given woman.

### Cited Findings
- Bull 2019 (612,613 ovulatory cycles, 124,648 Natural Cycles users; ovulation = last low temperature before the BBT rise, ± LH): cycle 29.3 ± 5.2; **follicular 16.9 ± 5.3 (95% CI 10–30)**; **luteal 12.4 ± 2.4 (95% CI 7–17)**; 18% of cycles have luteal < 11 days. For 28-day cycles: follicular 15.4, luteal 12.6. Cycle length falls by 0.18 days/year from age 25 to 45, driven by the follicular phase; the luteal phase does not change with age. The authors state that ovulation on day 14 "is not correct". — [Bull et al. 2019, npj Digit Med 2:83, PMC6710244](https://pmc.ncbi.nlm.nih.gov/articles/PMC6710244/)
- Lenton 1984: 327 luteal phases (day after the LH peak → day before menses), **mean 14.13 ± 1.41 days**; short luteal phases 5.2%. The figure comes from a secondary summary and the abstract. — [Lenton et al. 1984, BJOG, PubMed 6743610](https://pubmed.ncbi.nlm.nih.gov/6743610/)
- Fehring, Schneider, Raviele 2006 (141 women with regular cycles, hormonal markers via a fertility monitor): the follicular phase contributes most of the variability. Within a woman, the follicular phase varied by > 7 days in 33.6% of women versus 9% for the luteal phase (secondary figure). The often-cited means are luteal ~13.3 and follicular ~15.7 days. — [Fehring et al. 2006, JOGNN 35(3):376-84, PubMed 16700687](https://pubmed.ncbi.nlm.nih.gov/16700687/); [Marquette repository](https://epublications.marquette.edu/nursing_fac/11)
- Soumpasis 2020 (connected LH test): for 28-day cycles, ovulation days spread over **10 days**; the most common day is **day 15**. Authors employed by the manufacturer. — [Soumpasis et al. 2020, Hum Reprod Open hoaa011](https://pubmed.ncbi.nlm.nih.gov/32328534/)
- Johnson 2018: ovulation day varies widely for any given cycle length, so calendar/app methods that use cycle length alone cannot accurately predict the ovulation day. — [Johnson et al. 2018](https://www.tandfonline.com/doi/10.1080/03007995.2018.1475348)
- **Wilcox 1995 NEJM** (221 women, daily urinary hormones): conception occurred only from intercourse within the **6 days ending on the day of ovulation**. Probability per act ranged from 0.10 at day −5 to 0.33 on ovulation day. — [Wilcox, Weinberg, Baird 1995, NEJM 333:1517-21](https://www.ovid.com/journals/nejm/pdf/10.1056/nejm199512073332301~timing-of-sexual-intercourse-in-relation-to-ovulation---)
- **Wilcox 2000 BMJ** (221 women, 696 cycles): on **every day from day 6 to day 21**, the probability of being in the fertile window is ≥ 10%. Only about **30%** of women have their window entirely within days 10–17. Probability is 1–6% on the day the next period is expected, even for "regular" cycles. Ovulation was observed from day 8 to day 60. — [Wilcox, Dunson, Baird 2000, BMJ 321:1259, PMC27529](https://pmc.ncbi.nlm.nih.gov/articles/PMC27529)

### Inferences
- Recommended JS formula: `ovulation = predictedNextStart − 13` (between Bull's 12.4 and Lenton/Fehring's 13.3–14), and `fertileWindow = [ovulation − 5, ovulation]` (Wilcox). Show it as an approximate range with a ±2–3 day margin, never as a precise date.
- The ovulation uncertainty combines the next-period prediction error (SD about 2.6 days for a typical user) and the luteal variability (SD 1.4–2.4), so roughly √(2.6² + 2²) ≈ 3.3 days. This matches Johnson's ~20% hit rate for a single predicted day.

### Gaps
- No source gives the exact % of ovulations on day 14 (the "13%" figure comes from a University of Sydney article, which is secondary: [Sydney 2024](https://sydney.edu.au/news-opinion/news/2024/10/02/can-you-trust-your-period-tracking-app-.html)).

## 5. Measured accuracy of commercial apps vs simple methods

### Takeaway
Independent studies are rare and often funded by makers of LH tests. With a standard 28-day cycle, most apps give the correct "day 14/15" ovulation but rarely the exact fertile window (Setton). On real cycles measured by LH, calendar apps hit the ovulation day ≤ 21% of the time (Johnson).

### Cited Findings
- Setton, Tierney, Tsai 2016 (Obstet Gynecol 128(1):58-63): 20 websites and 33 apps, hypothetical case (regular 28-day cycle; reference = ovulation day + the 5 days before). Only **1 website and 3 apps** predicted the exact fertile window. Predicted ovulation day was correct for 8/10 websites and 20/23 apps. Window width varied from 4 to 12 days. — [MedicalXpress summary](https://medicalxpress.com/news/2016-06-websites-apps-accurate-fertile-window.html); [NEJM Journal Watch](https://clinician.nejm.org/nejm-jw.NA41559)
- Johnson 2018: 949 women, LH surge over one cycle. Apps' accuracy for the ovulation day was **≤ 21%**. Rhythm method: 89% inclusion with an 11-day window. Simple calendar: 22% inclusion with a 2-day window. — [Johnson et al. 2018](https://www.tandfonline.com/doi/10.1080/03007995.2018.1475348)
- A 2021 review of period-tracking apps notes the lack of independent multi-app validation of ovulation predictions against users' measurements. — [PMC8504278](https://pmc.ncbi.nlm.nih.gov/articles/PMC8504278/)
- Model error on the next cycle length (Clue): median absolute error 2.0 days and MAE ≈ 3.45 days on the whole cohort; ~1.5 days for regular users. — [Urteaga 2021](https://pmc.ncbi.nlm.nih.gov/articles/PMC8782440/); [Li 2021](https://arxiv.org/pdf/2102.12439)

### Inferences
- For a JS app, a robust median plus outlier detection should match published model performance (median error ~2 days) for most users. Complex models mainly bring better uncertainty handling and handling of forgotten logs.
- Every fertility or ovulation display should carry the caveat that predictions based on dates alone cannot locate ovulation precisely and are not contraception.

### Gaps
- No independent peer-reviewed study found that gives % within ±1/±2/±3 days for the **next period** predicted by commercial apps (Flo, Clue, Apple Health). Figures such as "75% within ±2 days" circulate only on unsourced blogs/vendor pages ([periodtools](https://periodtools.com/blog/period-tracking-apps-accuracy), [phases-cycle](https://phases-cycle.me/blog/period-tracker-accuracy-science)), so treat them as unreliable.
- The JMIR 2017 study (7,043 women, Japanese app; method better than "mid-cycle") could not be read in full (page blocked): [JMIR 2017 e391](https://www.jmir.org/2017/11/e391/).
