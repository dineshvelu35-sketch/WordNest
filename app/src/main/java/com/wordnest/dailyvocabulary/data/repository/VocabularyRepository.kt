package com.wordnest.dailyvocabulary.data.repository

import android.content.Context
import com.wordnest.dailyvocabulary.data.local.dao.CategoryCount
import com.wordnest.dailyvocabulary.data.local.dao.WordDao
import com.wordnest.dailyvocabulary.data.local.dao.WordHead
import com.wordnest.dailyvocabulary.data.local.dao.WordOfDayDao
import com.wordnest.dailyvocabulary.data.local.entity.Difficulty
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.prefs.EnglishLevel
import com.wordnest.dailyvocabulary.data.seed.SeedDataLoader
import com.wordnest.dailyvocabulary.data.seed.WordNetLoader
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The vocabulary database: seeding (2,540 curated words, then about 52,000 Open English WordNet
 * words in the background), search, browsing and word samples for games. What is shown each day
 * lives in [DailyContentRepository].
 */
class VocabularyRepository(
    private val wordDao: WordDao,
    @Suppress("unused") private val wordOfDayDao: WordOfDayDao
) {
    private val _curatedReady = MutableStateFlow(false)

    /** True once the curated words are in the database; daily content waits for this. */
    val curatedReady: StateFlow<Boolean> = _curatedReady.asStateFlow()

    private val _wordNetReady = MutableStateFlow(false)

    /** True once the big WordNet pool is in the database (first launch takes a few seconds). */
    val wordNetReady: StateFlow<Boolean> = _wordNetReady.asStateFlow()

    /**
     * Idempotent. Seeds the curated words on first run and whenever the bundled seed file changes,
     * without touching user data: progress, bookmarks and custom words live in other tables keyed
     * by word id, and seed ids are stable across versions.
     */
    suspend fun ensureSeeded(context: Context) {
        val prefs = context.getSharedPreferences(SEED_PREFS, Context.MODE_PRIVATE)
        val json = SeedDataLoader.readAsset(context)
        val signature = "${json.length}:${json.hashCode()}"
        if (wordDao.count() == 0 || prefs.getString(SEED_SIGNATURE_KEY, null) != signature) {
            wordDao.upsertAll(SeedDataLoader.parseWords(json))
            prefs.edit().putString(SEED_SIGNATURE_KEY, signature).apply()
        }
        _curatedReady.value = true
    }

    /** Loads the WordNet pool once per data version. Safe to call on every launch. */
    suspend fun ensureWordNetSeeded(context: Context) {
        val prefs = context.getSharedPreferences(SEED_PREFS, Context.MODE_PRIVATE)
        val loaded = prefs.getInt(WORDNET_VERSION_KEY, 0)
        if (loaded == WordNetLoader.DATA_VERSION && wordDao.countWordNet() > 0) {
            _wordNetReady.value = true
            return
        }
        WordNetLoader.forEachBatch(context) { batch -> wordDao.upsertAll(batch) }
        prefs.edit().putInt(WORDNET_VERSION_KEY, WordNetLoader.DATA_VERSION).apply()
        _wordNetReady.value = true
    }

    fun observeById(id: Int): Flow<WordEntity?> = wordDao.observeById(id)

    suspend fun getById(id: Int): WordEntity? = wordDao.getById(id)

    suspend fun getByIds(ids: List<Int>): List<WordEntity> =
        if (ids.isEmpty()) emptyList() else ids.chunked(500).flatMap { wordDao.getByIds(it) }

    suspend fun search(query: String): List<WordEntity> =
        if (query.isBlank()) emptyList() else wordDao.search(query.trim())

    fun observeByCategory(category: String): Flow<List<WordEntity>> = wordDao.observeByCategory(category)

    suspend fun countInCategory(category: String): Int = wordDao.countInCategory(category)

    suspend fun countsByCategory(): List<CategoryCount> = wordDao.countsByCategory()

    suspend fun randomWord(): WordEntity? = wordDao.random()

    /** Words for games at the learner's level (and the level around it, for variety). */
    suspend fun gameWords(level: EnglishLevel, count: Int = 300): List<WordEntity> =
        wordDao.sampleWords(levelsAround(level), count)

    suspend fun gameWordsWithSynonyms(level: EnglishLevel, count: Int = 200): List<WordEntity> =
        wordDao.sampleWithSynonyms(levelsAround(level), count)

    suspend fun gameWordsWithAntonyms(level: EnglishLevel, count: Int = 200): List<WordEntity> =
        wordDao.sampleWithAntonyms(levelsAround(level) + Difficulty.FAMILIAR, count)

    suspend fun gameWordsWithExample(level: EnglishLevel, count: Int = 200): List<WordEntity> =
        wordDao.sampleWithExample(levelsAround(level), count)

    /** A random mix of all levels (for games that are not tied to the learner's level). */
    suspend fun mixedSample(count: Int = 400): List<WordEntity> =
        wordDao.sampleWords(listOf(Difficulty.BEGINNER, Difficulty.INTERMEDIATE, Difficulty.ADVANCED), count)

    suspend fun sampleIdioms(count: Int): List<WordEntity> = wordDao.sampleIdioms(count)

    suspend fun samplePhrasal(count: Int): List<WordEntity> = wordDao.samplePhrasal(count)

    suspend fun sampleInCategory(category: String, count: Int): List<WordEntity> =
        wordDao.sampleInCategory(category, count)

    suspend fun allHeads(): List<WordHead> = wordDao.allHeads()

    suspend fun findByWords(words: List<String>): List<WordEntity> =
        if (words.isEmpty()) emptyList() else wordDao.findByWords(words.map { it.lowercase() })

    companion object {
        private const val SEED_PREFS = "wordnest_seed"
        private const val SEED_SIGNATURE_KEY = "signature"
        private const val WORDNET_VERSION_KEY = "wordnet_version"

        fun slugFor(level: EnglishLevel): String = when (level) {
            EnglishLevel.BEGINNER -> Difficulty.BEGINNER
            EnglishLevel.INTERMEDIATE -> Difficulty.INTERMEDIATE
            EnglishLevel.ADVANCED -> Difficulty.ADVANCED
        }

        fun levelsAround(level: EnglishLevel): List<String> = when (level) {
            EnglishLevel.BEGINNER -> listOf(Difficulty.BEGINNER, Difficulty.INTERMEDIATE)
            EnglishLevel.INTERMEDIATE -> listOf(Difficulty.INTERMEDIATE, Difficulty.BEGINNER, Difficulty.ADVANCED)
            EnglishLevel.ADVANCED -> listOf(Difficulty.ADVANCED, Difficulty.INTERMEDIATE)
        }
    }
}
