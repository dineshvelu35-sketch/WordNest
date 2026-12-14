package com.wordnest.dailyvocabulary.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.wordnest.dailyvocabulary.data.local.entity.GameHighScoreEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GameHighScoreDao {
    @Upsert
    suspend fun upsert(score: GameHighScoreEntity)

    @Query("SELECT * FROM game_high_scores WHERE gameId = :gameId")
    suspend fun get(gameId: String): GameHighScoreEntity?

    @Query("SELECT * FROM game_high_scores WHERE gameId = :gameId")
    fun observe(gameId: String): Flow<GameHighScoreEntity?>

    @Query("DELETE FROM game_high_scores")
    suspend fun clearAll()

    @Transaction
    suspend fun submitScore(gameId: String, score: Int, nowMillis: Long) {
        val existing = get(gameId)
        if (existing == null || score > existing.bestScore) {
            upsert(GameHighScoreEntity(gameId, score, nowMillis))
        }
    }
}
