package com.wordnest.dailyvocabulary.data.repository

import android.content.Context
import com.wordnest.dailyvocabulary.data.local.dao.CategoryCount
import com.wordnest.dailyvocabulary.data.local.dao.WordDao
import com.wordnest.dailyvocabulary.data.local.dao.WordHead
import com.wordnest.dailyvocabulary.data.local.dao.WordOfDayDao
import com.wordnest.dailyvocabulary.data.local.entity.Difficulty
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.prefs.EnglishLevel
import com.wordnest.dailyvocabulary.data.seed.PhraseLoader
import com.wordnest.dailyvocabulary.data.seed.SeedDataLoader
import com.wordnest.dailyvocabulary.data.seed.WordNetLoader
import com.wordnest.dailyvocabulary.domain.level.LevelPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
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
    @Suppress("unused") private val wordOfDayDao: WordOfDayDao,
    /** The learner's level, for games that do not pass one in. */
    private val currentLevel: suspend () -> EnglishLevel = { EnglishLevel.BEGINNER }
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

    /**
     * Loads the idiom and phrasal-verb pool (once per data version), then hides the old WordNet
     * copies of idioms and phrasal verbs. Rows are only added or refreshed, never deleted, so My
     * Words, history and quiz results keep working.
     */
    suspend fun ensurePhrasesSeeded(context: Context) {
        val prefs = context.getSharedPreferences(SEED_PREFS, Context.MODE_PRIVATE)
        if (prefs.getInt(PHRASES_VERSION_KEY, 0) != PhraseLoader.DATA_VERSION || wordDao.countPhrasePool() == 0) {
            val rows = PhraseLoader.readAll(context)
            // Entries dropped from a newer pool stay (history and My Words still open them) but are
            // hidden; the upsert brings back every entry that is still in the pool. If the app stops
            // half way, the version is not saved yet, so the next launch simply repeats this.
            if (rows.isNotEmpty()) {
                wordDao.retireAllPhrasePool()
                rows.chunked(1000).forEach { wordDao.upsertAll(it) }
            }
            prefs.edit().putInt(PHRASES_VERSION_KEY, PhraseLoader.DATA_VERSION).apply()
        }
        retireOldPhrases()
        _phrasesReady.value = true
    }

    /** Cheap; run again after every WordNet load, which brings the old idiom flags back. */
    suspend fun retireOldPhrases() {
        wordDao.retireWordNetPhrases()
    }

    suspend fun ensureWiktionarySeeded(context: Context) {
        val prefs = context.getSharedPreferences(SEED_PREFS, Context.MODE_PRIVATE)
        if (prefs.getInt(WIKTIONARY_VERSION_KEY, 0) != WordNetLoader.WIKTIONARY_DATA_VERSION || wordDao.countWiktionary() == 0) {
            WordNetLoader.forEachBatch(context, asset = WordNetLoader.WIKTIONARY_ASSET) { batch -> wordDao.upsertAll(batch) }
            prefs.edit().putInt(WIKTIONARY_VERSION_KEY, WordNetLoader.WIKTIONARY_DATA_VERSION).apply()
        }
    }

    private val _phrasesReady = MutableStateFlow(false)

    /** True once the idiom and phrasal-verb pool is loaded. */
    val phrasesReady: StateFlow<Boolean> = _phrasesReady.asStateFlow()

    fun observeById(id: Int): Flow<WordEntity?> = wordDao.observeById(id)

    suspend fun getById(id: Int): WordEntity? = wordDao.getById(id)

    suspend fun getByIds(ids: List<Int>): List<WordEntity> =
        if (ids.isEmpty()) emptyList() else ids.chunked(500).flatMap { wordDao.getByIds(it) }

    suspend fun search(query: String): List<WordEntity> =
        if (query.isBlank()) emptyList() else wordDao.search(query.trim())

    /** A category's words at the learner's level only. */
    fun observeByCategory(category: String): Flow<List<WordEntity>> =
        flow { emitAll(wordDao.observeByCategory(category, slugFor(currentLevel()))) }

    suspend fun countInCategory(category: String): Int = wordDao.countInCategory(category, slugFor(currentLevel()))

    suspend fun countsByCategory(): List<CategoryCount> = wordDao.countsByCategory()

    /** A random word of the learner's level (Explore). */
    suspend fun randomWord(): WordEntity? = wordDao.random(slugFor(currentLevel()))

    /** Row counts for the start-up log (lets the airplane-mode test check the full load). */
    suspend fun seedCounts(): String =
        "words=${wordDao.countAll()} wordnet=${wordDao.countWordNet()} phrases=${wordDao.countPhrasePool()} " +
            "wiktionary=${wordDao.countWiktionary()}"

    /** Words for games at the learner's level only. */
    suspend fun gameWords(level: EnglishLevel, count: Int = 300): List<WordEntity> =
        wordDao.sampleWords(levelsAround(level), count)

    suspend fun gameWordsWithSynonyms(level: EnglishLevel, count: Int = 200): List<WordEntity> =
        wordDao.sampleWithSynonyms(levelsAround(level), count)

    suspend fun gameWordsWithAntonyms(level: EnglishLevel, count: Int = 200): List<WordEntity> =
        wordDao.sampleWithAntonyms(levelsAround(level), count)

    suspend fun gameWordsWithExample(level: EnglishLevel, count: Int = 200): List<WordEntity> =
        wordDao.sampleWithExample(levelsAround(level), count)

    /** A random sample of the learner's own level (word scramble, puzzle and match games). */
    suspend fun mixedSample(count: Int = 400): List<WordEntity> =
        wordDao.sampleWords(levelsAround(currentLevel()), count)

    suspend fun sampleIdioms(level: EnglishLevel, count: Int): List<WordEntity> = wordDao.sampleIdioms(slugFor(level), count)

    suspend fun samplePhrasal(level: EnglishLevel, count: Int): List<WordEntity> = wordDao.samplePhrasal(slugFor(level), count)

    suspend fun sampleInCategory(category: String, level: EnglishLevel, count: Int): List<WordEntity> =
        wordDao.sampleInCategory(category, slugFor(level), count)

    suspend fun allHeads(): List<WordHead> = wordDao.allHeads()

    suspend fun findByWords(words: List<String>): List<WordEntity> =
        if (words.isEmpty()) emptyList() else wordDao.findByWords(words.map { it.lowercase() })

    companion object {
        private const val SEED_PREFS = "wordnest_seed"
        private const val SEED_SIGNATURE_KEY = "signature"
        private const val WORDNET_VERSION_KEY = "wordnet_version"
        private const val WIKTIONARY_VERSION_KEY = "wiktionary_version"
        private const val PHRASES_VERSION_KEY = "phrases_version"

        fun slugFor(level: EnglishLevel): String = LevelPolicy.slugFor(level)

        /** Words for games, quizzes and flashcards come from the learner's own level only. */
        fun levelsAround(level: EnglishLevel): List<String> = LevelPolicy.wordLevels(level)

        fun phraseLevelOrder(level: EnglishLevel): List<String> = LevelPolicy.phraseLevelOrder(level)
    }
}
