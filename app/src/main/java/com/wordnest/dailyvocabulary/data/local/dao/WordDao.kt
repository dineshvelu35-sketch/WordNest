package com.wordnest.dailyvocabulary.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WordDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(words: List<WordEntity>)

    /** Inserts new seed words and refreshes corrected ones; the words table holds seed content only, so replacing rows is safe. */
    @Upsert
    suspend fun upsertAll(words: List<WordEntity>)

    @Query("SELECT COUNT(*) FROM words")
    suspend fun count(): Int

    @Query("SELECT * FROM words WHERE id = :id")
    suspend fun getById(id: Int): WordEntity?

    @Query("SELECT * FROM words WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<Int>): List<WordEntity>

    @Query("SELECT * FROM words WHERE id = :id")
    fun observeById(id: Int): Flow<WordEntity?>

    @Query("SELECT * FROM words ORDER BY word ASC")
    fun observeAll(): Flow<List<WordEntity>>

    /** One-shot snapshot (no Flow subscription) — used where callers just need
     *  the current full pool once, e.g. as the distractor pool for quiz generation. */
    @Query("SELECT * FROM words")
    suspend fun getAllOnce(): List<WordEntity>

    @Query(
        """
        SELECT * FROM words
        WHERE word LIKE '%' || :query || '%'
           OR meaningEnglish LIKE '%' || :query || '%'
           OR meaningTamil LIKE '%' || :query || '%'
           OR meaningTelugu LIKE '%' || :query || '%'
           OR meaningHindi LIKE '%' || :query || '%'
        ORDER BY word ASC
        LIMIT 100
        """
    )
    suspend fun search(query: String): List<WordEntity>

    @Query("SELECT * FROM words WHERE category = :category ORDER BY word ASC")
    fun observeByCategory(category: String): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE difficulty = :difficulty ORDER BY word ASC")
    fun observeByDifficulty(difficulty: String): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE isIdiom = 1 ORDER BY id ASC")
    suspend fun getIdioms(): List<WordEntity>

    @Query("SELECT * FROM words WHERE isPhrasalVerb = 1 ORDER BY id ASC")
    suspend fun getPhrasalVerbs(): List<WordEntity>

    @Query("SELECT * FROM words WHERE id NOT IN (:excludedIds) ORDER BY RANDOM() LIMIT 1")
    suspend fun randomExcluding(excludedIds: List<Int>): WordEntity?

    @Query("SELECT * FROM words ORDER BY RANDOM() LIMIT 1")
    suspend fun random(): WordEntity?

    @Query("SELECT * FROM words ORDER BY RANDOM() LIMIT :count")
    suspend fun randomSample(count: Int): List<WordEntity>

    @Query("SELECT * FROM words WHERE difficulty = :difficulty ORDER BY RANDOM() LIMIT :count")
    suspend fun randomSampleByDifficulty(difficulty: String, count: Int): List<WordEntity>

    @Query("SELECT DISTINCT category FROM words")
    suspend fun allCategoriesUsed(): List<String>
}
