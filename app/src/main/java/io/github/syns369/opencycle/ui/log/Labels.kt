// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.ui.log

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.syns369.opencycle.R
import io.github.syns369.opencycle.core.model.displayName
import io.github.syns369.opencycle.core.model.normId

/** Static id -> string table (no reflection, so resource shrinking keeps every label). CategoriesTest checks it covers [io.github.syns369.opencycle.core.model.defaultCategories]. */
val categoryLabels: Map<String, Int> = mapOf(
    "pain" to R.string.cat_pain,
    "mood" to R.string.cat_mood,
    "energy" to R.string.cat_energy,
    "sleep" to R.string.cat_sleep,
    "skin" to R.string.cat_skin,
    "libido" to R.string.cat_libido,
    "discharge" to R.string.cat_discharge,
)

val optionLabels: Map<Pair<String, String>, Int> = mapOf(
    ("pain" to "period_cramps") to R.string.opt_pain_period_cramps,
    ("pain" to "headache") to R.string.opt_pain_headache,
    ("pain" to "lower_back") to R.string.opt_pain_lower_back,
    ("pain" to "breast_tenderness") to R.string.opt_pain_breast_tenderness,
    ("pain" to "belly") to R.string.opt_pain_belly,
    ("mood" to "happy") to R.string.opt_mood_happy,
    ("mood" to "calm") to R.string.opt_mood_calm,
    ("mood" to "sensitive") to R.string.opt_mood_sensitive,
    ("mood" to "irritable") to R.string.opt_mood_irritable,
    ("mood" to "sad") to R.string.opt_mood_sad,
    ("mood" to "anxious") to R.string.opt_mood_anxious,
    ("energy" to "low") to R.string.opt_energy_low,
    ("energy" to "normal") to R.string.opt_energy_normal,
    ("energy" to "high") to R.string.opt_energy_high,
    ("sleep" to "bad") to R.string.opt_sleep_bad,
    ("sleep" to "ok") to R.string.opt_sleep_ok,
    ("sleep" to "good") to R.string.opt_sleep_good,
    ("skin" to "clear") to R.string.opt_skin_clear,
    ("skin" to "acne") to R.string.opt_skin_acne,
    ("skin" to "dry") to R.string.opt_skin_dry,
    ("skin" to "oily") to R.string.opt_skin_oily,
    ("libido" to "low") to R.string.opt_libido_low,
    ("libido" to "normal") to R.string.opt_libido_normal,
    ("libido" to "high") to R.string.opt_libido_high,
    ("discharge" to "dry") to R.string.opt_discharge_dry,
    ("discharge" to "sticky") to R.string.opt_discharge_sticky,
    ("discharge" to "creamy") to R.string.opt_discharge_creamy,
    ("discharge" to "egg_white") to R.string.opt_discharge_egg_white,
)

/** Labels of the Clue ids in [io.github.syns369.opencycle.core.model.clueVocabulary]; ClueVocabularyTest checks coverage. */
val clueCategoryLabels: Map<String, Int> = mapOf(
    "sex_life" to R.string.clue_cat_sex_life,
    "mind" to R.string.clue_cat_mind,
    "digestion" to R.string.clue_cat_digestion,
    "stool" to R.string.clue_cat_stool,
    "craving" to R.string.clue_cat_craving,
    "hair" to R.string.clue_cat_hair,
    "social_life" to R.string.clue_cat_social_life,
    "exercise" to R.string.clue_cat_exercise,
    "collection_method" to R.string.clue_cat_collection_method,
    "ailments" to R.string.clue_cat_ailments,
    "medication" to R.string.clue_cat_medication,
    "appointments" to R.string.clue_cat_appointments,
    "partying" to R.string.clue_cat_partying,
    "leisure" to R.string.clue_cat_leisure,
    "pms" to R.string.clue_cat_pms,
    "iud" to R.string.clue_cat_iud,
)

val clueOptionLabels: Map<Pair<String, String>, Int> = mapOf(
    ("pain" to "leg") to R.string.clue_opt_pain_leg,
    ("pain" to "joint") to R.string.clue_opt_pain_joint,
    ("pain" to "ovulation") to R.string.clue_opt_pain_ovulation,
    ("pain" to "pain_free") to R.string.clue_opt_pain_pain_free,
    ("mood" to "mood_swings") to R.string.clue_opt_mood_mood_swings,
    ("mood" to "insecure") to R.string.clue_opt_mood_insecure,
    ("mood" to "not_in_control") to R.string.clue_opt_mood_not_in_control,
    ("mood" to "indifferent") to R.string.clue_opt_mood_indifferent,
    ("mood" to "grateful") to R.string.clue_opt_mood_grateful,
    ("mood" to "excited") to R.string.clue_opt_mood_excited,
    ("mood" to "confident") to R.string.clue_opt_mood_confident,
    ("skin" to "itchy") to R.string.clue_opt_skin_itchy,
    ("sex_life" to "protected") to R.string.clue_opt_sex_life_protected,
    ("sex_life" to "unprotected") to R.string.clue_opt_sex_life_unprotected,
    ("sex_life" to "withdrawal") to R.string.clue_opt_sex_life_withdrawal,
    ("sex_life" to "masturbation") to R.string.clue_opt_sex_life_masturbation,
    ("sex_life" to "no_sex_today") to R.string.clue_opt_sex_life_no_sex_today,
    ("mind" to "calm") to R.string.clue_opt_mind_calm,
    ("mind" to "stressed") to R.string.clue_opt_mind_stressed,
    ("mind" to "focused") to R.string.clue_opt_mind_focused,
    ("mind" to "distracted") to R.string.clue_opt_mind_distracted,
    ("mind" to "motivated") to R.string.clue_opt_mind_motivated,
    ("mind" to "unmotivated") to R.string.clue_opt_mind_unmotivated,
    ("mind" to "productive") to R.string.clue_opt_mind_productive,
    ("mind" to "unproductive") to R.string.clue_opt_mind_unproductive,
    ("mind" to "creative") to R.string.clue_opt_mind_creative,
    ("mind" to "forgetful") to R.string.clue_opt_mind_forgetful,
    ("mind" to "brain_fog") to R.string.clue_opt_mind_brain_fog,
    ("digestion" to "ok") to R.string.clue_opt_digestion_ok,
    ("digestion" to "bloated") to R.string.clue_opt_digestion_bloated,
    ("digestion" to "gassy") to R.string.clue_opt_digestion_gassy,
    ("digestion" to "nauseous") to R.string.clue_opt_digestion_nauseous,
    ("digestion" to "heartburn") to R.string.clue_opt_digestion_heartburn,
    ("stool" to "ok") to R.string.clue_opt_stool_ok,
    ("stool" to "constipation") to R.string.clue_opt_stool_constipation,
    ("stool" to "diarrhea") to R.string.clue_opt_stool_diarrhea,
    ("craving" to "sweet") to R.string.clue_opt_craving_sweet,
    ("craving" to "salty") to R.string.clue_opt_craving_salty,
    ("craving" to "carbs") to R.string.clue_opt_craving_carbs,
    ("craving" to "chocolate") to R.string.clue_opt_craving_chocolate,
    ("hair" to "good_hair") to R.string.clue_opt_hair_good_hair,
    ("hair" to "ok_hair") to R.string.clue_opt_hair_ok_hair,
    ("hair" to "bad_hair") to R.string.clue_opt_hair_bad_hair,
    ("hair" to "oily_scalp") to R.string.clue_opt_hair_oily_scalp,
    ("hair" to "dry_scalp") to R.string.clue_opt_hair_dry_scalp,
    ("social_life" to "sociable") to R.string.clue_opt_social_life_sociable,
    ("social_life" to "supportive") to R.string.clue_opt_social_life_supportive,
    ("social_life" to "withdrawn") to R.string.clue_opt_social_life_withdrawn,
    ("social_life" to "argumentative") to R.string.clue_opt_social_life_argumentative,
    ("exercise" to "running") to R.string.clue_opt_exercise_running,
    ("exercise" to "cycling") to R.string.clue_opt_exercise_cycling,
    ("exercise" to "swimming") to R.string.clue_opt_exercise_swimming,
    ("exercise" to "walking") to R.string.clue_opt_exercise_walking,
    ("exercise" to "yoga") to R.string.clue_opt_exercise_yoga,
    ("exercise" to "strength_training") to R.string.clue_opt_exercise_strength_training,
    ("exercise" to "team_sports") to R.string.clue_opt_exercise_team_sports,
    ("exercise" to "rest_day") to R.string.clue_opt_exercise_rest_day,
    ("collection_method" to "pad") to R.string.clue_opt_collection_method_pad,
    ("collection_method" to "panty_liner") to R.string.clue_opt_collection_method_panty_liner,
    ("collection_method" to "tampon") to R.string.clue_opt_collection_method_tampon,
    ("collection_method" to "menstrual_cup") to R.string.clue_opt_collection_method_menstrual_cup,
    ("collection_method" to "period_underwear") to R.string.clue_opt_collection_method_period_underwear,
    ("ailments" to "cold_flu") to R.string.clue_opt_ailments_cold_flu,
    ("ailments" to "fever") to R.string.clue_opt_ailments_fever,
    ("ailments" to "allergy") to R.string.clue_opt_ailments_allergy,
    ("ailments" to "injury") to R.string.clue_opt_ailments_injury,
    ("medication" to "painkillers") to R.string.clue_opt_medication_painkillers,
    ("medication" to "cold_or_flu_meds") to R.string.clue_opt_medication_cold_or_flu_meds,
    ("medication" to "antibiotics") to R.string.clue_opt_medication_antibiotics,
    ("medication" to "antihistamines") to R.string.clue_opt_medication_antihistamines,
    ("medication" to "hormone_therapy") to R.string.clue_opt_medication_hormone_therapy,
    ("medication" to "estrogen_therapy") to R.string.clue_opt_medication_estrogen_therapy,
    ("appointments" to "general_check_up") to R.string.clue_opt_appointments_general_check_up,
    ("appointments" to "ob_gyn") to R.string.clue_opt_appointments_ob_gyn,
    ("appointments" to "pap_smear") to R.string.clue_opt_appointments_pap_smear,
    ("appointments" to "date") to R.string.clue_opt_appointments_date,
    ("partying" to "alcohol") to R.string.clue_opt_partying_alcohol,
    ("partying" to "cigarettes") to R.string.clue_opt_partying_cigarettes,
    ("partying" to "big_night") to R.string.clue_opt_partying_big_night,
    ("partying" to "hangover") to R.string.clue_opt_partying_hangover,
    ("leisure" to "vacation") to R.string.clue_opt_leisure_vacation,
    ("leisure" to "travel") to R.string.clue_opt_leisure_travel,
    ("pms" to "yes") to R.string.clue_opt_pms_yes,
    ("iud" to "inserted") to R.string.clue_opt_iud_inserted,
    ("iud" to "removed") to R.string.clue_opt_iud_removed,
    ("iud" to "thread_checked") to R.string.clue_opt_iud_thread_checked,
)

/** String resource for a category id, built-in or Clue; null for a custom category. */
fun categoryLabelRes(categoryId: String): Int? = categoryLabels[categoryId] ?: clueCategoryLabels[normId(categoryId)]

/** String resource for an option, built-in or Clue; null for a custom option. */
fun optionLabelRes(categoryId: String, optionId: String): Int? =
    optionLabels[categoryId to optionId] ?: clueOptionLabels[normId(categoryId) to normId(optionId)]

@Composable
fun categoryLabel(categoryId: String): String = categoryLabelRes(categoryId)?.let { stringResource(it) } ?: displayName(categoryId)

@Composable
fun optionLabel(categoryId: String, optionId: String): String =
    optionLabelRes(categoryId, optionId)?.let { stringResource(it) } ?: displayName(optionId)

/** Same as [categoryLabel], outside Compose (the PDF report). [res] carries the app language. */
fun categoryLabel(res: Resources, categoryId: String): String =
    categoryLabelRes(categoryId)?.let { res.getString(it) } ?: displayName(categoryId)

/** Same as [optionLabel], outside Compose. */
fun optionLabel(res: Resources, categoryId: String, optionId: String): String =
    optionLabelRes(categoryId, optionId)?.let { res.getString(it) } ?: displayName(optionId)
