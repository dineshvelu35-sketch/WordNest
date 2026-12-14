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
    private val vocabularyRepository: VocabularyRepository,
    private val progressRepository: ProgressRepository,
    private val quizDao: QuizDao,
    private val wordDao: WordDao
) {
    suspend fun buildQuiz(
        languageCode: String,
        questionCount: Int = 10,
        nowMillis: Long = System.currentTimeMillis()
    ): List<QuizQuestion> {
        val dueProgress = progressRepository.dueForRevision(limit = 30, nowMillis = nowMillis)
        val dueWords = wordDao.getByIds(dueProgress.map { it.wordId })
        val pool = vocabularyRepository.allWords()

        // Top up with other words (still skewed toward ones the user has
        // seen) so the quiz has a full 10 questions even on day one, when
        // almost nothing is "due" yet.
        val candidates = if (dueWords.size >= questionCount) {
            dueWords
        } else {
            val extra = pool.filter { word -> dueWords.none { it.id == word.id } }
                .shuffled()
                .take(questionCount * 2)
            dueWords + extra
        }

        return QuizGenerator.generate(
            candidateWords = candidates,
            distractorPool = pool,
            languageCode = languageCode,
            questionCount = questionCount
        )
    }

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
