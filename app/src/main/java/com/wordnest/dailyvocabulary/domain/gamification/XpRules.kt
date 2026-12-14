package com.wordnest.dailyvocabulary.domain.gamification

/** XP amounts from section 14 of the master spec. Pure constants — kept in one
 *  place so every award site (repositories, quiz/flashcard/game screens)
 *  agrees on the same numbers. */
object XpRules {
    const val NEW_WORD_XP = 10
    const val FLASHCARD_REVIEW_XP = 5
    const val QUIZ_CORRECT_ANSWER_XP = 10
    const val DAILY_GOAL_BONUS_XP = 50
    const val WEEKLY_CHALLENGE_BONUS_XP = 100

    /** A week is considered "challenged" at 7x the user's daily word goal. */
    fun weeklyChallengeTarget(dailyGoalWords: Int): Int = dailyGoalWords * 7
}
