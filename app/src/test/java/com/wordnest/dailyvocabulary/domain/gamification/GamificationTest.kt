package com.wordnest.dailyvocabulary.domain.gamification

import org.junit.Assert.assertEquals
import org.junit.Test

class GamificationTest {
    @Test fun emptyHistoryIsZeroStreak() {
        assertEquals(StreakCalculator.StreakResult(0, 0), StreakCalculator.calculate(emptyList(), "2026-12-14"))
    }

    @Test fun streakSurvivesUntilEndOfTheFollowingDay() {
        val r = StreakCalculator.calculate(listOf("2026-12-11", "2026-12-12", "2026-12-13"), "2026-12-14")
        assertEquals(3, r.current)
        assertEquals(3, r.longest)
    }

    @Test fun streakBrokenAfterTwoMissedDaysButLongestRemembered() {
        val r = StreakCalculator.calculate(listOf("2026-12-01", "2026-12-02", "2026-12-03", "2026-12-12"), "2026-12-14")
        assertEquals(0, r.current)
        assertEquals(3, r.longest)
    }

    @Test fun duplicatesAndUnorderedDatesAreFine() {
        val r = StreakCalculator.calculate(listOf("2026-12-14", "2026-12-13", "2026-12-14", "2026-12-12"), "2026-12-14")
        assertEquals(3, r.current)
    }

    @Test fun xpConstantsMatchSpec() {
        assertEquals(10, XpRules.NEW_WORD_XP)
        assertEquals(5, XpRules.FLASHCARD_REVIEW_XP)
        assertEquals(10, XpRules.QUIZ_CORRECT_ANSWER_XP)
        assertEquals(50, XpRules.DAILY_GOAL_BONUS_XP)
        assertEquals(100, XpRules.WEEKLY_CHALLENGE_BONUS_XP)
        assertEquals(35, XpRules.weeklyChallengeTarget(5))
    }

    private fun stats(spelling: Int = 0, words: Int = 0, streak: Int = 0) = UserStatsSnapshot(
        wordsLearnedTotal = words, quizzesCompleted = 0, totalCorrectQuizAnswers = 0,
        spellingBeeHighScore = spelling, longestStreak = streak
    )

    @Test fun spellingMasterIsReachableWithinAnEightRoundGame() {
        // A perfect 8-round game scores 8 * 5 = 40, so the badge threshold must be <= 40.
        assertEquals(true, BadgeId.SPELLING_MASTER in Badges.unlockedBadgeIds(stats(spelling = 40)))
        assertEquals(true, BadgeId.SPELLING_MASTER in Badges.unlockedBadgeIds(stats(spelling = 35)))
        assertEquals(false, BadgeId.SPELLING_MASTER in Badges.unlockedBadgeIds(stats(spelling = 30)))
    }

    @Test fun wordAndStreakBadgesUnlockAtThresholds() {
        val ids = Badges.unlockedBadgeIds(stats(words = 100, streak = 30))
        assertEquals(true, BadgeId.FIRST_WORD in ids && BadgeId.VOCABULARY_BUILDER in ids && BadgeId.STREAK_30 in ids)
        assertEquals(false, BadgeId.WORD_CHAMPION in ids || BadgeId.STREAK_100 in ids)
    }
}
