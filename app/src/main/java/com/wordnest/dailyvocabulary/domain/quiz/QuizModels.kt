package com.wordnest.dailyvocabulary.domain.quiz

/** The ten question types from section 9 of the master spec. */
enum class QuizQuestionType {
    CHOOSE_MEANING,
    IDENTIFY_WORD_FROM_MEANING,
    FIND_SYNONYM,
    FIND_ANTONYM,
    FILL_IN_BLANK,
    IDENTIFY_SPELLING,
    MATCH_WORD_MEANING,
    IDENTIFY_PART_OF_SPEECH,
    CHOOSE_CORRECT_SENTENCE,
    TRANSLATE_MEANING
}

data class QuizOption(val id: String, val text: String)

data class QuizQuestion(
    val wordId: Int,
    val type: QuizQuestionType,
    /** Human-readable prompt, already filled in with the word/meaning — see
     *  QuizGenerator for how each type builds this. */
    val prompt: String,
    val options: List<QuizOption>,
    val correctOptionId: String,
    val explanation: String,
    /** The word this question is about, so the screen can show its meaning in the learner's language. */
    val source: com.wordnest.dailyvocabulary.data.local.entity.WordEntity? = null
)
