package com.wordnest.dailyvocabulary.ui.util

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.local.entity.Category

/**
 * Maps a [Category] slug to its localized display string. An explicit `when`
 * (rather than `resources.getIdentifier("category_$slug", ...)`) so a typo in
 * a slug fails to compile instead of silently showing a blank label at
 * runtime — worth the extra lines given this project can't be run here to
 * catch that kind of mistake another way.
 */
@StringRes
fun categoryLabelRes(category: String): Int = when (category) {
    Category.EVERYDAY -> R.string.category_everyday_english
    Category.SPOKEN -> R.string.category_spoken_english
    Category.ACADEMIC -> R.string.category_academic_english
    Category.BUSINESS -> R.string.category_business_english
    Category.PROFESSIONAL_COMMUNICATION -> R.string.category_professional_communication
    Category.INTERVIEW -> R.string.category_interview_vocabulary
    Category.PLACEMENT -> R.string.category_placement_preparation
    Category.COMPETITIVE_EXAMS -> R.string.category_competitive_examinations
    Category.TECHNOLOGY -> R.string.category_technology
    Category.SCIENCE -> R.string.category_science
    Category.TRAVEL -> R.string.category_travel
    Category.HEALTH_LIFESTYLE -> R.string.category_health_and_lifestyle
    Category.EMOTIONS -> R.string.category_emotions_and_feelings
    Category.PERSONALITY -> R.string.category_personality_and_behaviour
    Category.FOOD_NATURE -> R.string.category_food_and_nature
    Category.IDIOMS -> R.string.category_idioms_and_phrases
    Category.PHRASAL_VERBS -> R.string.category_phrasal_verbs
    Category.CONFUSING_WORDS -> R.string.category_confusing_english_words
    Category.MISSPELLED -> R.string.category_frequently_misspelled_words
    Category.ADVANCED -> R.string.category_advanced_english_vocabulary
    else -> R.string.category_everyday_english
}

@Composable
fun categoryLabel(category: String): String = stringResource(categoryLabelRes(category))
