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
    /** Very common words (WordNet import only) that are never offered as new daily words. */
    const val FAMILIAR = "familiar"
    const val BEGINNER = "beginner"
    const val INTERMEDIATE = "intermediate"
    const val ADVANCED = "advanced"

    /** WordNet idiom and phrasal-verb rows replaced by the phrase pool. The rows stay, so a
     *  bookmark or an old day that points at one still opens, but they are never offered again. */
    const val RETIRED = "retired"
}

const val WORDNET_FIRST_ID = 100000

const val POS_PHRASAL_VERB = "phrasal verb"
const val POS_VERB_PREPOSITION = "verb + preposition"

/** Idioms and phrasal verbs from tools/phrases (assets/seed/phrases.tsv.gz). */
const val PHRASE_FIRST_ID = 200000

/** Hand-picked Wiktionary words that WordNet lacks (assets/seed/wiktionary_words.tsv.gz). */
const val WIKTIONARY_FIRST_ID = 300000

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
    val isPhrasalVerb: Boolean = false,
    /** A second, different meaning (idioms and phrasal verbs often have two). */
    val meaningAlt: String? = null
) {
    /** A plain verb + preposition pair (depend on, apply for). Stored with the phrasal verbs but
     *  never called one: the preposition only introduces the object. */
    val isVerbPreposition: Boolean get() = isPhrasalVerb && partOfSpeech == POS_VERB_PREPOSITION

    val synonymList: List<String> get() = synonyms.toListOrEmpty()
    val antonymList: List<String> get() = antonyms.toListOrEmpty()
    val relatedWordList: List<String> get() = relatedWords.toListOrEmpty()
    val commonCombinationList: List<String> get() = commonCombinations.toListOrEmpty()
    val commonMistakeList: List<String> get() = commonMistakes.toListOrEmpty()
    val examTagList: List<String> get() = examTags.toListOrEmpty()

    /** Hand-written meaning in [languageCode], or the English meaning when this word has none
     *  (WordNet words: the screen then shows an on-device translation, see TranslationRepository). */
    fun meaningFor(languageCode: String): String = regionalMeaning(languageCode) ?: meaningEnglish

    /** The hand-written Tamil/Telugu/Hindi meaning, or null when there is none. */
    fun regionalMeaning(languageCode: String): String? = when (languageCode) {
        "ta" -> meaningTamil
        "te" -> meaningTelugu
        "hi" -> meaningHindi
        else -> null
    }?.takeIf { it.isNotBlank() }

    fun hasRegional(languageCode: String): Boolean = regionalMeaning(languageCode) != null

    /** True for the large Open English WordNet pool (ids from 100000), false for curated words. */
    val isWordNet: Boolean get() = id >= WORDNET_FIRST_ID

    val hasExample: Boolean get() = exampleSimple.isNotBlank()

    fun exampleTranslationFor(languageCode: String): String? = when (languageCode) {
        "ta" -> exampleSimpleTamil
        "te" -> exampleSimpleTelugu
        "hi" -> exampleSimpleHindi
        else -> null
    }?.takeIf { it.isNotBlank() }
}

private fun String?.toListOrEmpty(): List<String> =
    this?.split("|")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
