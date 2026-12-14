package com.wordnest.dailyvocabulary.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.wordnest.dailyvocabulary.data.local.entity.DailyActivityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityDao {
    @Upsert
    suspend fun upsert(activity: DailyActivityEntity)

    @Query("SELECT * FROM daily_activity WHERE dateIso = :dateIso")
    suspend fun get(dateIso: String): DailyActivityEntity?

    @Query("SELECT * FROM daily_activity ORDER BY dateIso DESC")
    fun observeAll(): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    fun observeRange(startIso: String, endIso: String): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    suspend fun getRangeOnce(startIso: String, endIso: String): List<DailyActivityEntity>

    @Query("SELECT dateIso FROM daily_activity")
    suspend fun getAllActiveDatesOnce(): List<String>

    @Query("SELECT * FROM daily_activity ORDER BY dateIso DESC LIMIT :days")
    suspend fun recent(days: Int): List<DailyActivityEntity>

    @Query("SELECT COALESCE(SUM(xpEarned), 0) FROM daily_activity")
    fun observeTotalXp(): Flow<Int>

    @Query("DELETE FROM daily_activity")
    suspend fun clearAll()

    @androidx.room.Transaction
    suspend fun addXp(dateIso: String, xp: Int) {
        val existing = get(dateIso)
        upsert(
            (existing ?: DailyActivityEntity(dateIso = dateIso)).let {
                it.copy(xpEarned = it.xpEarned + xp)
            }
        )
    }

    @androidx.room.Transaction
    suspend fun recordWordLearned(dateIso: String) {
        val existing = get(dateIso)
        upsert(
            (existing ?: DailyActivityEntity(dateIso = dateIso)).let {
                it.copy(wordsLearned = it.wordsLearned + 1)
            }
        )
    }

    @androidx.room.Transaction
    suspend fun recordWordReviewed(dateIso: String) {
        val existing = get(dateIso)
        upsert(
            (existing ?: DailyActivityEntity(dateIso = dateIso)).let {
                it.copy(wordsReviewed = it.wordsReviewed + 1)
            }
        )
    }

    @androidx.room.Transaction
    suspend fun recordQuizCompleted(dateIso: String) {
        val existing = get(dateIso)
        upsert(
            (existing ?: DailyActivityEntity(dateIso = dateIso)).let {
                it.copy(quizzesCompleted = it.quizzesCompleted + 1)
            }
        )
    }
}
