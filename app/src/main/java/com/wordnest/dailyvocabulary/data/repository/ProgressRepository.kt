package com.wordnest.dailyvocabulary.data.repository

import com.wordnest.dailyvocabulary.data.local.dao.ActivityDao
import com.wordnest.dailyvocabulary.data.local.dao.MistakeDao
import com.wordnest.dailyvocabulary.data.local.dao.ProgressDao
import com.wordnest.dailyvocabulary.data.local.entity.UserWordProgressEntity
import com.wordnest.dailyvocabulary.domain.srs.SpacedRepetitionEngine
import kotlinx.coroutines.flow.Flow

/**
 * Owns per-word mastery state (data/local/entity/UserWordProgressEntity.kt),
 * delegating the actual spaced-repetition math to
 * [SpacedRepetitionEngine] and recording same-day activity for the streak
 * and progress dashboard. Deliberately does *not* award XP itself — XP
 * amounts differ by context (quiz vs. flashcard vs. game), so the caller
 * (ViewModel) asks [GamificationRepository] for that after calling here.
 */
class ProgressRepository(
    private val progressDao: ProgressDao,
    private val mistakeDao: MistakeDao,
    private val activityDao: ActivityDao
) {
    fun observeAllProgress(): Flow<List<UserWordProgressEntity>> = progressDao.observeAll()

    fun observeCountByStatus(status: String): Flow<Int> = progressDao.observeCountByStatus(status)

    fun observeLearnedCount(): Flow<Int> = progressDao.observeLearnedCount()

    suspend fun progressFor(wordId: Int): UserWordProgressEntity? = progressDao.getForWord(wordId)

    suspend fun countDue(nowMillis: Long = System.currentTimeMillis()): Int =
        progressDao.countDueForReview(nowMillis)

    suspend fun dueForRevision(limit: Int = 50, nowMillis: Long = System.currentTimeMillis()) =
        progressDao.getDueForReview(nowMillis, limit)

    suspend fun answerCorrect(wordId: Int, nowMillis: Long = System.currentTimeMillis()) {
        val current = progressDao.getForWord(wordId) ?: UserWordProgressEntity(wordId = wordId)
        progressDao.upsert(SpacedRepetitionEngine.onCorrectAnswer(current, nowMillis))
        activityDao.recordWordReviewed(todayIso(nowMillis))
    }

    suspend fun answerIncorrect(wordId: Int, nowMillis: Long = System.currentTimeMillis()) {
        val current = progressDao.getForWord(wordId) ?: UserWordProgressEntity(wordId = wordId)
        progressDao.upsert(SpacedRepetitionEngine.onIncorrectAnswer(current, nowMillis))
        mistakeDao.recordMiss(wordId, nowMillis)
        activityDao.recordWordReviewed(todayIso(nowMillis))
    }

    /** Flashcard "Hard" response — see [SpacedRepetitionEngine.onHardAnswer]. */
    suspend fun answerHard(wordId: Int, nowMillis: Long = System.currentTimeMillis()) {
        val current = progressDao.getForWord(wordId) ?: UserWordProgressEntity(wordId = wordId)
        progressDao.upsert(SpacedRepetitionEngine.onHardAnswer(current, nowMillis))
        activityDao.recordWordReviewed(todayIso(nowMillis))
    }

    /** Flashcard "Easy" response — see [SpacedRepetitionEngine.onEasyAnswer]. */
    suspend fun answerEasy(wordId: Int, nowMillis: Long = System.currentTimeMillis()) {
        val current = progressDao.getForWord(wordId) ?: UserWordProgressEntity(wordId = wordId)
        progressDao.upsert(SpacedRepetitionEngine.onEasyAnswer(current, nowMillis))
        activityDao.recordWordReviewed(todayIso(nowMillis))
    }

    /** @return true the *first* time this word is marked learned — callers use
     *  this to decide whether the one-time "new word" XP should be awarded. */
    suspend fun markLearned(wordId: Int, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val current = progressDao.getForWord(wordId) ?: UserWordProgressEntity(wordId = wordId)
        val wasAlreadyLearned = current.isLearned
        progressDao.upsert(SpacedRepetitionEngine.markLearned(current, nowMillis))
        if (!wasAlreadyLearned) {
            activityDao.recordWordLearned(todayIso(nowMillis))
        }
        return !wasAlreadyLearned
    }

    /** "Reset progress" (section 20 settings): clears mastery state only —
     *  bookmarks, custom words and the mistake book are a separate personal
     *  notebook (section 16) and are deliberately left untouched. */
    suspend fun clearAllProgress() = progressDao.clearAll()

    private fun todayIso(nowMillis: Long): String =
        java.time.Instant.ofEpochMilli(nowMillis)
            .atZone(java.time.ZoneId.systemDefault())
            .toLocalDate()
            .toString()
}
