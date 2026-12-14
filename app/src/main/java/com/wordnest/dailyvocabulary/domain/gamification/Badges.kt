package com.wordnest.dailyvocabulary.domain.gamification

/** Stable ids for the eleven badges in section 14 — map 1:1 to the badge_* string resources. */
object BadgeId {
    const val FIRST_WORD = "first_word"
    const val WORD_EXPLORER = "word_explorer" // 50 words
    const val VOCABULARY_BUILDER = "vocabulary_builder" // 100 words
    const val WORD_CHAMPION = "word_champion" // 500 words
    const val VOCABULARY_MASTER = "vocabulary_master" // 1,000 words
    const val QUIZ_CHAMPION = "quiz_champion"
    const val SPELLING_MASTER = "spelling_master"
    const val STREAK_7 = "streak_7"
    const val STREAK_30 = "streak_30"
    const val STREAK_100 = "streak_100"
    const val STREAK_365 = "streak_365"
}

/** The stats a badge might be unlocked by — a deliberately small, flat snapshot
 *  so [Badges.unlockedBadgeIds] stays a pure function with no DB access. */
data class UserStatsSnapshot(
    val wordsLearnedTotal: Int,
    val quizzesCompleted: Int,
    val totalCorrectQuizAnswers: Int,
    /** Best score ever recorded in the Spelling Bee game (0 until it has been
     *  played). A perfect 8-round game scores 40. */
    val spellingBeeHighScore: Int,
    val longestStreak: Int
)

object Badges {

    const val SPELLING_MASTER_MIN_SCORE = 35

    /** Threshold-based unlock rules. Order doesn't matter; all are evaluated every time. */
    private val RULES: List<Pair<String, (UserStatsSnapshot) -> Boolean>> = listOf(
        BadgeId.FIRST_WORD to { it.wordsLearnedTotal >= 1 },
        BadgeId.WORD_EXPLORER to { it.wordsLearnedTotal >= 50 },
        BadgeId.VOCABULARY_BUILDER to { it.wordsLearnedTotal >= 100 },
        BadgeId.WORD_CHAMPION to { it.wordsLearnedTotal >= 500 },
        BadgeId.VOCABULARY_MASTER to { it.wordsLearnedTotal >= 1000 },
        BadgeId.QUIZ_CHAMPION to { it.quizzesCompleted >= 30 },
        // Spelling Bee: 8 rounds x 5 points, so 35 means at least 7 of 8 spelled correctly.
        BadgeId.SPELLING_MASTER to { it.spellingBeeHighScore >= SPELLING_MASTER_MIN_SCORE },
        BadgeId.STREAK_7 to { it.longestStreak >= 7 },
        BadgeId.STREAK_30 to { it.longestStreak >= 30 },
        BadgeId.STREAK_100 to { it.longestStreak >= 100 },
        BadgeId.STREAK_365 to { it.longestStreak >= 365 }
    )

    /** Every badge id whose condition [stats] currently satisfies. */
    fun unlockedBadgeIds(stats: UserStatsSnapshot): Set<String> =
        RULES.filter { (_, condition) -> condition(stats) }.map { it.first }.toSet()
}
