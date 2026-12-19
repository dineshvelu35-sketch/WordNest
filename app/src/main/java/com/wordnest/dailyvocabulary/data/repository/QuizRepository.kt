package com.wordnest.dailyvocabulary.data.repository

import com.wordnest.dailyvocabulary.data.local.dao.QuizDao
import com.wordnest.dailyvocabulary.data.local.dao.WordDao
import com.wordnest.dailyvocabulary.data.local.entity.QuizAttemptEntity
import com.wordnest.dailyvocabulary.domain.quiz.QuizGenerator
import com.wordnest.dailyvocabulary.domain.quiz.QuizQuestion
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneId

/**
 * Builds the daily quiz (section 9: "based on recently learned vocabulary
 * and the user's revision schedule") and records completed attempts.
 */
class QuizRepository(
    private val dailyContentRepository: DailyContentRepository,
    private val quizDao: QuizDao
) {
    /** Today's quiz: ten questions never asked before (see DailyContentRepository). */
    suspend fun buildQuiz(
        languageCode: String,
        category: String? = null
    ): List<QuizQuestion> =
        if (category == null) dailyContentRepository.dailyQuiz(languageCode)
        else dailyContentRepository.categoryQuiz(category, languageCode)

    suspend fun recordAttempt(
        totalQuestions: Int,
        correctCount: Int,
        xpEarned: Int,
        isTimedMode: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        quizDao.insert(
            QuizAttemptEntity(
                dateIso = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()).toLocalDate().toString(),
                totalQuestions = totalQuestions,
                correctCount = correctCount,
                xpEarned = xpEarned,
                isTimedMode = isTimedMode,
                completedAt = nowMillis
            )
        )
    }

    fun observeAttempts(): Flow<List<QuizAttemptEntity>> = quizDao.observeAll()
}
