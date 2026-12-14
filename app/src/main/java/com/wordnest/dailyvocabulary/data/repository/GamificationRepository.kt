package com.wordnest.dailyvocabulary.data.repository

import com.wordnest.dailyvocabulary.data.local.dao.AchievementDao
import com.wordnest.dailyvocabulary.data.local.dao.ActivityDao
import com.wordnest.dailyvocabulary.data.local.dao.GameHighScoreDao
import com.wordnest.dailyvocabulary.data.local.dao.ProgressDao
import com.wordnest.dailyvocabulary.data.local.dao.QuizDao
import com.wordnest.dailyvocabulary.data.local.dao.WeeklyChallengeDao
import com.wordnest.dailyvocabulary.data.local.entity.AchievementEntity
import com.wordnest.dailyvocabulary.data.local.entity.DailyActivityEntity
import com.wordnest.dailyvocabulary.data.local.entity.GameId
import com.wordnest.dailyvocabulary.data.local.entity.WeeklyChallengeEntity
import com.wordnest.dailyvocabulary.domain.gamification.Badges
import com.wordnest.dailyvocabulary.domain.gamification.StreakCalculator
import com.wordnest.dailyvocabulary.domain.gamification.UserStatsSnapshot
import com.wordnest.dailyvocabulary.domain.gamification.XpRules
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId

/**
 * XP, streaks and badge unlocking (section 14 of the master spec). Each
 * "prevent repeated actions from generating unlimited XP" guard is called
 * out in the method it protects — see the spec's own wording for why each
 * guard exists.
 */
class GamificationRepository(
    private val activityDao: ActivityDao,
    private val achievementDao: AchievementDao,
    private val quizDao: QuizDao,
    private val progressDao: ProgressDao,
    private val weeklyChallengeDao: WeeklyChallengeDao,
    private val gameHighScoreDao: GameHighScoreDao
) {
    fun observeTotalXp(): Flow<Int> = activityDao.observeTotalXp()

    fun observeAllActivity(): Flow<List<DailyActivityEntity>> = activityDao.observeAll()

    suspend fun awardNewWordXp(nowMillis: Long = System.currentTimeMillis()) =
        activityDao.addXp(todayIso(nowMillis), XpRules.NEW_WORD_XP)

    suspend fun awardFlashcardReviewXp(nowMillis: Long = System.currentTimeMillis()) =
        activityDao.addXp(todayIso(nowMillis), XpRules.FLASHCARD_REVIEW_XP)

    suspend fun awardQuizCorrectAnswerXp(nowMillis: Long = System.currentTimeMillis()) =
        activityDao.addXp(todayIso(nowMillis), XpRules.QUIZ_CORRECT_ANSWER_XP)

    suspend fun recordQuizCompleted(nowMillis: Long = System.currentTimeMillis()) =
        activityDao.recordQuizCompleted(todayIso(nowMillis))

    /**
     * +50 XP once per day, the first time that day's words-learned count
     * reaches [dailyGoalWords]. [DailyActivityEntity.dailyGoalBonusAwarded]
     * is the guard that stops it being paid out again if the user keeps
     * learning more words, or revisits the goal screen, on the same day.
     */
    suspend fun evaluateDailyGoalBonus(dailyGoalWords: Int, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val today = todayIso(nowMillis)
        val activity = activityDao.get(today) ?: return false
        if (activity.dailyGoalBonusAwarded || dailyGoalWords <= 0) return false
        if (activity.wordsLearned < dailyGoalWords) return false

        activityDao.upsert(
            activity.copy(
                dailyGoalBonusAwarded = true,
                xpEarned = activity.xpEarned + XpRules.DAILY_GOAL_BONUS_XP
            )
        )
        return true
    }

    /**
     * +100 XP once per calendar week, the first time this week's total words
     * learned reaches 7x the daily goal. [WeeklyChallengeEntity.bonusAwarded]
     * is the guard against repeat payouts within the same week.
     */
    suspend fun evaluateWeeklyChallengeBonus(dailyGoalWords: Int, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val monday = today.with(DayOfWeek.MONDAY)
        val sunday = monday.plusDays(6)
        val weekStartIso = monday.toString()

        val existing = weeklyChallengeDao.get(weekStartIso)
        if (existing?.bonusAwarded == true) return false

        val weekRows = activityDao.getRangeOnce(weekStartIso, sunday.toString())
        val weekWordsLearned = weekRows.sumOf { it.wordsLearned }
        val target = XpRules.weeklyChallengeTarget(dailyGoalWords)
        if (target <= 0 || weekWordsLearned < target) return false

        weeklyChallengeDao.upsert(WeeklyChallengeEntity(weekStartIso, bonusAwarded = true))
        activityDao.addXp(todayIso(nowMillis), XpRules.WEEKLY_CHALLENGE_BONUS_XP)
        return true
    }

    /** @return the badge ids newly unlocked by this call (for a celebration UI). */
    suspend fun evaluateBadges(nowMillis: Long = System.currentTimeMillis()): Set<String> {
        val stats = buildStatsSnapshot()
        val newlyUnlocked = mutableSetOf<String>()
        for (badgeId in Badges.unlockedBadgeIds(stats)) {
            if (!achievementDao.isUnlocked(badgeId)) {
                achievementDao.insert(AchievementEntity(badgeId, nowMillis))
                newlyUnlocked += badgeId
            }
        }
        return newlyUnlocked
    }

    fun observeUnlockedBadges(): Flow<List<AchievementEntity>> = achievementDao.observeAll()

    suspend fun currentAndLongestStreak(nowMillis: Long = System.currentTimeMillis()): StreakCalculator.StreakResult {
        val activeDates = activityDao.getAllActiveDatesOnce()
        return StreakCalculator.calculate(activeDates, todayIso(nowMillis))
    }

    private suspend fun buildStatsSnapshot(): UserStatsSnapshot {
        val streak = currentAndLongestStreak()
        return UserStatsSnapshot(
            wordsLearnedTotal = progressDao.countLearnedOnce(),
            quizzesCompleted = quizDao.countCompletedOnce(),
            totalCorrectQuizAnswers = quizDao.totalCorrectAnswers() ?: 0,
            spellingBeeHighScore = gameHighScoreDao.get(GameId.SPELLING_BEE)?.bestScore ?: 0,
            longestStreak = streak.longest
        )
    }

    /** "Reset progress" (section 20 settings): clears streak/XP history,
     *  quiz history, weekly-challenge state and badges/high-scores — the
     *  gamification half of the reset; see [ProgressRepository.clearAllProgress]
     *  for the mastery-state half. */
    suspend fun resetAllGamificationData() {
        activityDao.clearAll()
        quizDao.clearAll()
        achievementDao.clearAll()
        weeklyChallengeDao.clearAll()
        gameHighScoreDao.clearAll()
    }

    private fun todayIso(nowMillis: Long): String =
        Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()).toLocalDate().toString()
}
