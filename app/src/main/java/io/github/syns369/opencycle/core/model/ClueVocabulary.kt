// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle.core.model

/**
 * Clue ids the importer keeps as they are (category key as stored -> option ids), so they can be
 * translated (ui/log/Labels.kt). For default categories only the extras Clue has and OpenCycle lacks.
 * Clue's known options (docs/clue-export-format.md). Unknown ids fall back to [displayName].
 */
val clueVocabulary: Map<String, List<String>> = mapOf(
    "pain" to listOf("leg", "joint", "ovulation", "pain_free"),
    "mood" to listOf("mood_swings", "insecure", "not_in_control", "indifferent", "grateful", "excited", "confident"),
    "skin" to listOf("itchy"),
    "sex_life" to listOf("protected", "unprotected", "withdrawal", "masturbation", "no_sex_today"),
    "mind" to listOf("calm", "stressed", "focused", "distracted", "motivated", "unmotivated", "productive", "unproductive", "creative", "forgetful", "brain_fog"),
    "digestion" to listOf("ok", "bloated", "gassy", "nauseous", "heartburn"),
    "stool" to listOf("ok", "constipation", "diarrhea"),
    "craving" to listOf("sweet", "salty", "carbs", "chocolate"),
    "hair" to listOf("good_hair", "ok_hair", "bad_hair", "oily_scalp", "dry_scalp"),
    "social_life" to listOf("sociable", "supportive", "withdrawn", "argumentative"),
    "exercise" to listOf("running", "cycling", "swimming", "walking", "yoga", "strength_training", "team_sports", "rest_day"),
    "collection_method" to listOf("pad", "panty_liner", "tampon", "menstrual_cup", "period_underwear"),
    "ailments" to listOf("cold_flu", "fever", "allergy", "injury"),
    "medication" to listOf("painkillers", "cold_or_flu_meds", "antibiotics", "antihistamines", "hormone_therapy", "estrogen_therapy"),
    "appointments" to listOf("general_check_up", "ob_gyn", "pap_smear", "date"),
    "partying" to listOf("alcohol", "cigarettes", "big_night", "hangover"),
    "leisure" to listOf("vacation", "travel"),
    "pms" to listOf("yes"),
    "iud" to listOf("inserted", "removed", "thread_checked"),
)

/** Clue types imported as their own categories (not OpenCycle default categories). */
val clueCategoryIds: Set<String> = clueVocabulary.keys - defaultCategories.map { it.id }.toSet()

/** Lookup key of a stored category or option: imports store Clue ids with spaces ("brain fog"). */
fun normId(s: String): String = s.trim().replace(' ', '_').lowercase()
