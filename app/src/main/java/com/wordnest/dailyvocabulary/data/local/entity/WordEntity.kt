package com.wordnest.dailyvocabulary.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** One of the 20 categories from the master spec (section 6), stored as a stable slug. */
object Category {
    const val EVERYDAY = "everyday_english"
    const val SPOKEN = "spoken_english"
    const val ACADEMIC = "academic_english"
    const val BUSINESS = "business_english"
    const val PROFESSIONAL_COMMUNICATION = "professional_communication"
    const val INTERVIEW = "interview_vocabulary"
    const val PLACEMENT = "placement_preparation"
    const val COMPETITIVE_EXAMS = "competitive_examinations"
    const val TECHNOLOGY = "technology"
    const val SCIENCE = "science"
    const val TRAVEL = "travel"
    const val HEALTH_LIFESTYLE = "health_and_lifestyle"
    const val EMOTIONS = "emotions_and_feelings"
    const val PERSONALITY = "personality_and_behaviour"
    const val FOOD_NATURE = "food_and_nature"
    const val IDIOMS = "idioms_and_phrases"
    const val PHRASAL_VERBS = "phrasal_verbs"
    const val CONFUSING_WORDS = "confusing_english_words"
    const val MISSPELLED = "frequently_misspelled_words"
    const val ADVANCED = "advanced_english_vocabulary"

    val ALL = listOf(
        EVERYDAY, SPOKEN, ACADEMIC, BUSINESS, PROFESSIONAL_COMMUNICATION, INTERVIEW,
        PLACEMENT, COMPETITIVE_EXAMS, TECHNOLOGY, SCIENCE, TRAVEL, HEALTH_LIFESTYLE,
        EMOTIONS, PERSONALITY, FOOD_NATURE, IDIOMS, PHRASAL_VERBS, CONFUSING_WORDS,
        MISSPELLED, ADVANCED
    )
}

object Difficulty {
    const val BEGINNER = "beginner"
    const val INTERMEDIATE = "intermediate"
    const val ADVANCED = "advanced"
}

/**
 * Core vocabulary entry. See docs/DATABASE_VALIDATION_REPORT.md for the actual
 * seeded entry count and how it was validated — the 10,000-word target in the
 * master spec is a future-scaling goal, not something this starter dataset
 * claims to meet.
 *
 * List-like fields (synonyms, antonyms, ...) are stored "|"-delimited rather
 * than as a separate child table or a Room TypeConverter, to keep the schema
 * simple and dependency-free; [synonymList] etc. below do the splitting.
 */
@Entity(tableName = "words")
data class WordEntity(
    @PrimaryKey val id: Int,
    val word: String,
    val ipa: String,
    val partOfSpeech: String,
    val meaningEnglish: String,
    val meaningTamil: String,
    val meaningTelugu: String,
    val meaningHindi: String,
    val exampleSimple: String,
    val exampleSimpleTamil: String? = null,
    val exampleSimpleTelugu: String? = null,
    val exampleSimpleHindi: String? = null,
    val exampleProfessional: String? = null,
    val synonyms: String? = null,
    val antonyms: String? = null,
    val relatedWords: String? = null,
    val commonCombinations: String? = null,
    val commonMistakes: String? = null,
    val mnemonic: String? = null,
    val difficulty: String,
    val category: String,
    val examTags: String? = null,
    val isIdiom: Boolean = false,
    val isPhrasalVerb: Boolean = false
) {
    val synonymList: List<String> get() = synonyms.toListOrEmpty()
    val antonymList: List<String> get() = antonyms.toListOrEmpty()
    val relatedWordList: List<String> get() = relatedWords.toListOrEmpty()
    val commonCombinationList: List<String> get() = commonCombinations.toListOrEmpty()
    val commonMistakeList: List<String> get() = commonMistakes.toListOrEmpty()
    val examTagList: List<String> get() = examTags.toListOrEmpty()

    fun meaningFor(languageCode: String): String = when (languageCode) {
        "ta" -> meaningTamil
        "te" -> meaningTelugu
        "hi" -> meaningHindi
        else -> meaningEnglish
    }

    fun exampleTranslationFor(languageCode: String): String? = when (languageCode) {
        "ta" -> exampleSimpleTamil
        "te" -> exampleSimpleTelugu
        "hi" -> exampleSimpleHindi
        else -> null
    }
}

private fun String?.toListOrEmpty(): List<String> =
    this?.split("|")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
