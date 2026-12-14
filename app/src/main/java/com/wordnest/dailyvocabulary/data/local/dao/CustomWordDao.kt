package com.wordnest.dailyvocabulary.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.wordnest.dailyvocabulary.data.local.entity.CustomWordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomWordDao {
    @Insert
    suspend fun insert(word: CustomWordEntity): Long

    @Update
    suspend fun update(word: CustomWordEntity)

    @Delete
    suspend fun delete(word: CustomWordEntity)

    @Query("SELECT * FROM custom_words ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomWordEntity>>
}
