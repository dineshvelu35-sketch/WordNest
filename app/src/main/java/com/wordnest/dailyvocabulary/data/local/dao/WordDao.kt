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
        WHERE (word LIKE '%' || :query || '%'
           OR meaningEnglish LIKE '%' || :query || '%'
           OR meaningTamil LIKE '%' || :query || '%'
           OR meaningTelugu LIKE '%' || :query || '%'
           OR meaningHindi LIKE '%' || :query || '%')
          AND difficulty != 'retired'
        ORDER BY (LOWER(word) = LOWER(:query)) DESC, (word LIKE :query || '%') DESC, (id >= 100000) ASC, word ASC
        LIMIT 100
        """
    )
    suspend fun search(query: String): List<WordEntity>

    /** Curated words first, then WordNet words; capped so a big category stays light on memory. */
    @Query("SELECT * FROM words WHERE category = :category AND difficulty = :level ORDER BY (id >= 100000) ASC, word ASC LIMIT 400")
    fun observeByCategory(category: String, level: String): Flow<List<WordEntity>>

    @Query("SELECT COUNT(*) FROM words WHERE category = :category AND difficulty = :level")
    suspend fun countInCategory(category: String, level: String): Int

    @Query("SELECT * FROM words WHERE difficulty = :difficulty ORDER BY word ASC")
    fun observeByDifficulty(difficulty: String): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE isIdiom = 1 ORDER BY id ASC")
    suspend fun getIdioms(): List<WordEntity>

    @Query("SELECT * FROM words WHERE isPhrasalVerb = 1 ORDER BY id ASC")
    suspend fun getPhrasalVerbs(): List<WordEntity>

    @Query("SELECT * FROM words WHERE id NOT IN (:excludedIds) ORDER BY RANDOM() LIMIT 1")
    suspend fun randomExcluding(excludedIds: List<Int>): WordEntity?

    @Query("SELECT * FROM words WHERE difficulty = :level ORDER BY RANDOM() LIMIT 1")
    suspend fun random(level: String): WordEntity?

    @Query("SELECT COUNT(*) FROM words")
    suspend fun countAll(): Int

    @Query("SELECT * FROM words ORDER BY RANDOM() LIMIT :count")
    suspend fun randomSample(count: Int): List<WordEntity>

    @Query("SELECT * FROM words WHERE difficulty = :difficulty ORDER BY RANDOM() LIMIT :count")
    suspend fun randomSampleByDifficulty(difficulty: String, count: Int): List<WordEntity>

    @Query("SELECT DISTINCT category FROM words")
    suspend fun allCategoriesUsed(): List<String>

    // ---- daily content (see DailyContentRepository) ----------------------------------------

    /** New single words of [levels] that were never shown before; curated words come first. */
    @Query(
        """
        SELECT * FROM words
        WHERE difficulty IN (:levels) AND isIdiom = 0 AND isPhrasalVerb = 0
          AND CAST(id AS TEXT) NOT IN (SELECT itemKey FROM served_items WHERE kind = 'WORD')
        ORDER BY (id >= 100000) ASC, RANDOM()
        LIMIT :count
        """
    )
    suspend fun pickNewWords(levels: List<String>, count: Int): List<WordEntity>

    @Query(
        """
        SELECT COUNT(*) FROM words
        WHERE difficulty IN (:levels) AND isIdiom = 0 AND isPhrasalVerb = 0
          AND CAST(id AS TEXT) NOT IN (SELECT itemKey FROM served_items WHERE kind = 'WORD')
        """
    )
    suspend fun countNewWords(levels: List<String>): Int

    /**
     * Next idiom never shown before. The learner's own level comes first ([l1]); only when every
     * idiom of that level has been shown do the nearest levels follow ([l2], then [l3]), so a
     * phrase is never repeated. The level setting itself is never changed. Curated entries go
     * first, and an expression whose text was already shown (for example an old WordNet copy of
     * the same idiom) is never offered again.
     */
    @Query(
        """
        SELECT * FROM words w
        WHERE w.isIdiom = 1 AND w.difficulty IN (:l1, :l2, :l3) AND (w.id < 100000 OR w.id >= 200000)
          AND CAST(w.id AS TEXT) NOT IN (SELECT itemKey FROM served_items WHERE kind = 'IDIOM')
          AND LOWER(w.word) NOT IN (SELECT LOWER(x.word) FROM words x JOIN served_items s
                ON s.kind = 'IDIOM' AND s.itemKey = CAST(x.id AS TEXT))
        ORDER BY (CASE w.difficulty WHEN :l1 THEN 0 WHEN :l2 THEN 1 ELSE 2 END), (w.id >= 100000) ASC, RANDOM()
        LIMIT 1
        """
    )
    suspend fun pickNewIdiom(l1: String, l2: String, l3: String): WordEntity?

    @Query(
        """
        SELECT * FROM words w
        WHERE w.isPhrasalVerb = 1 AND w.difficulty IN (:l1, :l2, :l3) AND (w.id < 100000 OR w.id >= 200000)
          AND CAST(w.id AS TEXT) NOT IN (SELECT itemKey FROM served_items WHERE kind = 'PHRASAL')
          AND LOWER(w.word) NOT IN (SELECT LOWER(x.word) FROM words x JOIN served_items s
                ON s.kind = 'PHRASAL' AND s.itemKey = CAST(x.id AS TEXT))
        ORDER BY (w.partOfSpeech = 'verb + preposition'),
                 (CASE w.difficulty WHEN :l1 THEN 0 WHEN :l2 THEN 1 ELSE 2 END), (w.id >= 100000) ASC, RANDOM()
        LIMIT 1
        """
    )
    suspend fun pickNewPhrasal(l1: String, l2: String, l3: String): WordEntity?

    /** Idioms (or phrasal verbs) of [level] not shown yet, for the Progress screen. */
    @Query(
        """
        SELECT COUNT(*) FROM words w
        WHERE w.difficulty = :level AND ((:idioms = 1 AND w.isIdiom = 1) OR (:idioms = 0 AND w.isPhrasalVerb = 1))
          AND CAST(w.id AS TEXT) NOT IN (SELECT itemKey FROM served_items WHERE kind = :kind)
        """
    )
    suspend fun countNewPhrases(level: String, idioms: Int, kind: String): Int

    /**
     * Revision words for when every word of the learner's level has been shown: the words of
     * that same level seen longest ago come back first. The level is never changed.
     */
    @Query(
        """
        SELECT w.* FROM words w JOIN served_items s ON s.kind = 'WORD' AND s.itemKey = CAST(w.id AS TEXT)
        WHERE w.difficulty = :level AND w.isIdiom = 0 AND w.isPhrasalVerb = 0 AND w.id NOT IN (:excludeIds)
        ORDER BY s.servedDate ASC, w.id ASC
        LIMIT :count
        """
    )
    suspend fun oldestSeenWords(level: String, count: Int, excludeIds: List<Int>): List<WordEntity>

    /** Hides the old WordNet idiom and phrasal-verb rows once the phrase pool has replaced them. */
    @Query(
        """
        UPDATE words SET difficulty = 'retired', isIdiom = 0, isPhrasalVerb = 0
        WHERE id >= 100000 AND id < 200000 AND (isIdiom = 1 OR isPhrasalVerb = 1)
        """
    )
    suspend fun retireWordNetPhrases(): Int

    @Query("SELECT COUNT(*) FROM words WHERE id >= 200000 AND id < 300000 AND difficulty != 'retired'")
    suspend fun countPhrasePool(): Int

    /** Hides every phrase-pool row before a newer pool is loaded over it. */
    @Query("UPDATE words SET difficulty = 'retired', isIdiom = 0, isPhrasalVerb = 0 WHERE id >= 200000 AND id < 300000")
    suspend fun retireAllPhrasePool(): Int

    @Query("SELECT COUNT(*) FROM words WHERE id >= 300000")
    suspend fun countWiktionary(): Int

    /** A fixed, date-dependent slice of [levels] used as wrong answers, so a quiz rebuilt later
     *  the same day gets the same options. */
    @Query(
        """
        SELECT * FROM words
        WHERE difficulty IN (:levels) AND isIdiom = 0 AND isPhrasalVerb = 0 AND (id % :mod) = :bucket
        LIMIT :limit
        """
    )
    suspend fun stableSlice(levels: List<String>, mod: Int, bucket: Int, limit: Int): List<WordEntity>

    // ---- games and practice ----------------------------------------------------------------

    @Query(
        """
        SELECT * FROM words
        WHERE difficulty IN (:levels) AND isIdiom = 0 AND isPhrasalVerb = 0
        ORDER BY RANDOM() LIMIT :count
        """
    )
    suspend fun sampleWords(levels: List<String>, count: Int): List<WordEntity>

    @Query(
        """
        SELECT * FROM words
        WHERE difficulty IN (:levels) AND isIdiom = 0 AND isPhrasalVerb = 0 AND synonyms IS NOT NULL AND synonyms != ''
        ORDER BY RANDOM() LIMIT :count
        """
    )
    suspend fun sampleWithSynonyms(levels: List<String>, count: Int): List<WordEntity>

    @Query(
        """
        SELECT * FROM words
        WHERE difficulty IN (:levels) AND antonyms IS NOT NULL AND antonyms != ''
        ORDER BY RANDOM() LIMIT :count
        """
    )
    suspend fun sampleWithAntonyms(levels: List<String>, count: Int): List<WordEntity>

    @Query(
        """
        SELECT * FROM words
        WHERE difficulty IN (:levels) AND isIdiom = 0 AND isPhrasalVerb = 0 AND exampleSimple != ''
        ORDER BY RANDOM() LIMIT :count
        """
    )
    suspend fun sampleWithExample(levels: List<String>, count: Int): List<WordEntity>

    /** Idioms of one level, for the idiom game. */
    @Query("SELECT * FROM words WHERE isIdiom = 1 AND difficulty = :level AND (id < 100000 OR id >= 200000) ORDER BY RANDOM() LIMIT :count")
    suspend fun sampleIdioms(level: String, count: Int): List<WordEntity>

    /** Genuine phrasal verbs of one level (never a plain verb + preposition), for the particle game. */
    @Query(
        """
        SELECT * FROM words WHERE isPhrasalVerb = 1 AND partOfSpeech != 'verb + preposition' AND difficulty = :level
          AND (id < 100000 OR id >= 200000) ORDER BY RANDOM() LIMIT :count
        """
    )
    suspend fun samplePhrasal(level: String, count: Int): List<WordEntity>

    @Query("SELECT * FROM words WHERE category = :category AND difficulty = :level ORDER BY RANDOM() LIMIT :count")
    suspend fun sampleInCategory(category: String, level: String, count: Int): List<WordEntity>

    /** Light projection for features that scan every headword (Word Root Explorer). */
    @Query("SELECT id, word FROM words WHERE isIdiom = 0 AND isPhrasalVerb = 0 AND difficulty NOT IN ('familiar', 'retired')")
    suspend fun allHeads(): List<WordHead>

    @Query("SELECT * FROM words WHERE LOWER(word) IN (:lowerWords)")
    suspend fun findByWords(lowerWords: List<String>): List<WordEntity>

    @Query("SELECT COUNT(*) FROM words WHERE id >= 100000 AND id < 200000")
    suspend fun countWordNet(): Int

    @Query("SELECT category AS category, COUNT(*) AS total FROM words WHERE difficulty NOT IN ('familiar', 'retired') GROUP BY category")
    suspend fun countsByCategory(): List<CategoryCount>
}

data class WordHead(val id: Int, val word: String)

data class CategoryCount(val category: String, val total: Int)
