package com.wordnest.dailyvocabulary.data.repository

import android.content.Context
import com.wordnest.dailyvocabulary.data.local.dao.WordDao
import com.wordnest.dailyvocabulary.data.local.dao.WordOfDayDao
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.local.entity.WordOfDayHistoryEntity
import com.wordnest.dailyvocabulary.data.seed.SeedDataLoader
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * The vocabulary database itself: seeding on first launch, search/browse, and
 * the "Word of the Day" selection described in section 4 of the master spec
 * (stable for the whole day, never repeats until the pool is exhausted).
 */
class VocabularyRepository(
    private val wordDao: WordDao,
    private val wordOfDayDao: WordOfDayDao
) {
    /**
     * Idempotent. Seeds on first run, and again whenever the bundled seed file
     * changes (an app update that ships more words), without touching user data:
     * progress, bookmarks and custom words live in other tables keyed by word id,
     * and seed ids are stable across versions.
     */
    suspend fun ensureSeeded(context: Context) {
        val prefs = context.getSharedPreferences(SEED_PREFS, Context.MODE_PRIVATE)
        val json = SeedDataLoader.readAsset(context)
        val signature = "${json.length}:${json.hashCode()}"
        if (wordDao.count() == 0 || prefs.getString(SEED_SIGNATURE_KEY, null) != signature) {
            wordDao.upsertAll(SeedDataLoader.parseWords(json))
            prefs.edit().putString(SEED_SIGNATURE_KEY, signature).apply()
        }
    }

    private companion object {
        const val SEED_PREFS = "wordnest_seed"
        const val SEED_SIGNATURE_KEY = "signature"
    }

    suspend fun wordOfDay(today: LocalDate = LocalDate.now()): WordEntity {
        val todayIso = today.toString()
        wordOfDayDao.get(todayIso)?.let { history ->
            wordDao.getById(history.wordId)?.let { return it }
        }

        val alreadyFeatured = wordOfDayDao.allFeaturedWordIds()
        // Falls back to any random word once the whole pool has been featured,
        // which naturally restarts the no-repeat cycle (section 4).
        val chosen = wordDao.randomExcluding(alreadyFeatured) ?: wordDao.random()
        ?: error("Word pool is empty — ensureSeeded() must run before wordOfDay().")

        wordOfDayDao.insert(WordOfDayHistoryEntity(todayIso, chosen.id))
        return chosen
    }

    suspend fun wordOfDayHistory(): List<WordEntity> = wordOfDayDao.history()

    fun observeAll(): Flow<List<WordEntity>> = wordDao.observeAll()

    fun observeById(id: Int): Flow<WordEntity?> = wordDao.observeById(id)

    suspend fun getById(id: Int): WordEntity? = wordDao.getById(id)

    suspend fun search(query: String): List<WordEntity> =
        if (query.isBlank()) emptyList() else wordDao.search(query.trim())

    fun observeByCategory(category: String): Flow<List<WordEntity>> = wordDao.observeByCategory(category)

    fun observeByDifficulty(difficulty: String): Flow<List<WordEntity>> = wordDao.observeByDifficulty(difficulty)

    suspend fun randomWord(): WordEntity? = wordDao.random()

    suspend fun idioms(): List<WordEntity> = wordDao.getIdioms()

    suspend fun phrasalVerbs(): List<WordEntity> = wordDao.getPhrasalVerbs()

    suspend fun allWords(): List<WordEntity> = wordDao.getAllOnce()
}
