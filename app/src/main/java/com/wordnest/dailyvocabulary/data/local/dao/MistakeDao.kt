package com.wordnest.dailyvocabulary.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.wordnest.dailyvocabulary.data.local.entity.MistakeEntity
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MistakeDao {
    @Upsert
    suspend fun upsert(mistake: MistakeEntity)

    @Query("SELECT * FROM mistakes WHERE wordId = :wordId")
    suspend fun get(wordId: Int): MistakeEntity?

    @Query(
        """
        SELECT words.* FROM words
        INNER JOIN mistakes ON mistakes.wordId = words.id
        ORDER BY mistakes.missCount DESC, mistakes.lastMissedAt DESC
        """
    )
    fun observeMistakeWords(): Flow<List<WordEntity>>

    @Transaction
    suspend fun recordMiss(wordId: Int, nowMillis: Long) {
        val existing = get(wordId)
        upsert(
            if (existing == null) {
                MistakeEntity(wordId = wordId, missCount = 1, lastMissedAt = nowMillis)
            } else {
                existing.copy(missCount = existing.missCount + 1, lastMissedAt = nowMillis)
            }
        )
    }
}
