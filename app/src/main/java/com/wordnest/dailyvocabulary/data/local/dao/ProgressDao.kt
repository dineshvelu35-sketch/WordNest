package com.wordnest.dailyvocabulary.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.wordnest.dailyvocabulary.data.local.entity.UserWordProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {

    @Upsert
    suspend fun upsert(progress: UserWordProgressEntity)

    @Query("SELECT * FROM word_progress WHERE wordId = :wordId")
    suspend fun getForWord(wordId: Int): UserWordProgressEntity?

    @Query("SELECT * FROM word_progress")
    fun observeAll(): Flow<List<UserWordProgressEntity>>

    @Query("SELECT * FROM word_progress WHERE status = :status")
    suspend fun getByStatus(status: String): List<UserWordProgressEntity>

    @Query("SELECT COUNT(*) FROM word_progress WHERE status = :status")
    fun observeCountByStatus(status: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM word_progress WHERE isLearned = 1")
    fun observeLearnedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM word_progress WHERE isLearned = 1")
    suspend fun countLearnedOnce(): Int

    @Query(
        "SELECT * FROM word_progress WHERE nextReviewAt IS NOT NULL AND nextReviewAt <= :nowMillis " +
            "ORDER BY nextReviewAt ASC LIMIT :limit"
    )
    suspend fun getDueForReview(nowMillis: Long, limit: Int): List<UserWordProgressEntity>

    @Query("SELECT COUNT(*) FROM word_progress WHERE nextReviewAt IS NOT NULL AND nextReviewAt <= :nowMillis")
    suspend fun countDueForReview(nowMillis: Long): Int

    @Query("DELETE FROM word_progress")
    suspend fun clearAll()
}
