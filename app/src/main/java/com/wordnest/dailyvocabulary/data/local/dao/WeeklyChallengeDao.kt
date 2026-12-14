package com.wordnest.dailyvocabulary.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.wordnest.dailyvocabulary.data.local.entity.WeeklyChallengeEntity

@Dao
interface WeeklyChallengeDao {
    @Upsert
    suspend fun upsert(entity: WeeklyChallengeEntity)

    @Query("SELECT * FROM weekly_challenge WHERE weekStartIso = :weekStartIso")
    suspend fun get(weekStartIso: String): WeeklyChallengeEntity?

    @Query("DELETE FROM weekly_challenge")
    suspend fun clearAll()
}
