package com.wordnest.dailyvocabulary.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.wordnest.dailyvocabulary.data.local.entity.DailyPlanEntity
import com.wordnest.dailyvocabulary.data.local.entity.ServedItemEntity
import com.wordnest.dailyvocabulary.data.local.entity.TranslationEntity

@Dao
interface ServedDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<ServedItemEntity>)

    @Query("SELECT COUNT(*) FROM served_items WHERE kind = :kind")
    suspend fun count(kind: String): Int

    @Query("SELECT itemKey FROM served_items WHERE kind = :kind")
    suspend fun keys(kind: String): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM served_items WHERE kind = :kind AND itemKey = :key)")
    suspend fun isServed(kind: String, key: String): Boolean

    /** Marks words as seen again today, so the next revision day takes the ones after them. */
    @Query("UPDATE served_items SET servedDate = :date WHERE kind = :kind AND itemKey IN (:keys)")
    suspend fun touch(kind: String, keys: List<String>, date: String)

    @Query("DELETE FROM served_items")
    suspend fun clearAll()
}

@Dao
interface DailyPlanDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<DailyPlanEntity>)

    @Query("SELECT * FROM daily_plan WHERE dateIso = :dateIso AND slot = :slot ORDER BY position ASC")
    suspend fun items(dateIso: String, slot: String): List<DailyPlanEntity>

    /** Words planned on days on or after [fromIso], newest first (the quiz revises these). */
    @Query("SELECT itemKey FROM daily_plan WHERE slot = :slot AND dateIso >= :fromIso ORDER BY dateIso DESC, position ASC")
    suspend fun recentKeys(slot: String, fromIso: String): List<String>

    @Query("DELETE FROM daily_plan")
    suspend fun clearAll()
}

@Dao
interface TranslationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TranslationEntity)

    @Query("SELECT translated FROM translations WHERE sourceText = :source AND lang = :lang")
    suspend fun get(source: String, lang: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<TranslationEntity>)

    @Query("SELECT COUNT(*) FROM translations WHERE lang = :lang")
    suspend fun count(lang: String): Int
}
