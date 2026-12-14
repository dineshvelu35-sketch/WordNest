package com.wordnest.dailyvocabulary.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.local.entity.WordOfDayHistoryEntity

@Dao
interface WordOfDayDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: WordOfDayHistoryEntity)

    @Query("SELECT * FROM word_of_day_history WHERE dateIso = :dateIso")
    suspend fun get(dateIso: String): WordOfDayHistoryEntity?

    @Query("SELECT wordId FROM word_of_day_history")
    suspend fun allFeaturedWordIds(): List<Int>

    @Query(
        """
        SELECT words.* FROM words
        INNER JOIN word_of_day_history ON word_of_day_history.wordId = words.id
        ORDER BY word_of_day_history.dateIso DESC
        """
    )
    suspend fun history(): List<WordEntity>
}
