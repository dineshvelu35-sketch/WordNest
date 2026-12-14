package com.wordnest.dailyvocabulary.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.wordnest.dailyvocabulary.data.local.entity.QuizAttemptEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QuizDao {
    @Insert
    suspend fun insert(attempt: QuizAttemptEntity): Long

    @Query("SELECT * FROM quiz_attempts ORDER BY completedAt DESC")
    fun observeAll(): Flow<List<QuizAttemptEntity>>

    @Query("SELECT COUNT(*) FROM quiz_attempts")
    fun observeCompletedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM quiz_attempts")
    suspend fun countCompletedOnce(): Int

    @Query("SELECT SUM(totalQuestions) FROM quiz_attempts")
    suspend fun totalQuestionsAnswered(): Int?

    @Query("SELECT SUM(correctCount) FROM quiz_attempts")
    suspend fun totalCorrectAnswers(): Int?

    @Query("DELETE FROM quiz_attempts")
    suspend fun clearAll()
}
