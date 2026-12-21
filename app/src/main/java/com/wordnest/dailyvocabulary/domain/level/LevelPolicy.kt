package com.wordnest.dailyvocabulary.domain.level

import com.wordnest.dailyvocabulary.data.local.entity.Difficulty
import com.wordnest.dailyvocabulary.data.prefs.EnglishLevel

/**
 * Which difficulty levels each feature may use. The learner's level is a promise: daily words,
 * flashcards, quizzes and games use that level only, and nothing here ever changes it.
 */
object LevelPolicy {

    fun slugFor(level: EnglishLevel): String = when (level) {
        EnglishLevel.BEGINNER -> Difficulty.BEGINNER
        EnglishLevel.INTERMEDIATE -> Difficulty.INTERMEDIATE
        EnglishLevel.ADVANCED -> Difficulty.ADVANCED
    }

    /** Picture words are everyday beginner nouns, so picture games are offered at Beginner only. */
    fun offersPictureGames(level: EnglishLevel): Boolean = level == EnglishLevel.BEGINNER

    /** Levels for daily words, flashcards, quizzes and games: the learner's own level only. */
    fun wordLevels(level: EnglishLevel): List<String> = listOf(slugFor(level))

    /**
     * Order in which idioms and phrasal verbs are taken: the learner's level, then the nearest
     * level, then the last. Each level holds about a third of the pool, so this keeps every
     * phrase new for over ten years. Only the order of phrases changes, never the setting.
     */
    fun phraseLevelOrder(level: EnglishLevel): List<String> = when (level) {
        EnglishLevel.BEGINNER -> listOf(Difficulty.BEGINNER, Difficulty.INTERMEDIATE, Difficulty.ADVANCED)
        EnglishLevel.INTERMEDIATE -> listOf(Difficulty.INTERMEDIATE, Difficulty.BEGINNER, Difficulty.ADVANCED)
        EnglishLevel.ADVANCED -> listOf(Difficulty.ADVANCED, Difficulty.INTERMEDIATE, Difficulty.BEGINNER)
    }
}
