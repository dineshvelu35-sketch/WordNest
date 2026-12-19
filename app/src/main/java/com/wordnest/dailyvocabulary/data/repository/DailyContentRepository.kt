package com.wordnest.dailyvocabulary.data.repository

import androidx.room.withTransaction
import com.wordnest.dailyvocabulary.data.local.WordNestDatabase
import com.wordnest.dailyvocabulary.data.local.entity.DailyPlanEntity
import com.wordnest.dailyvocabulary.data.local.entity.PlanSlot
import com.wordnest.dailyvocabulary.data.local.entity.ServedItemEntity
import com.wordnest.dailyvocabulary.data.local.entity.ServedKind
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.prefs.EnglishLevel
import com.wordnest.dailyvocabulary.data.prefs.UserPreferencesRepository
import com.wordnest.dailyvocabulary.domain.quiz.QuizGenerator
import com.wordnest.dailyvocabulary.domain.quiz.QuizQuestion
import com.wordnest.dailyvocabulary.domain.quiz.QuizQuestionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import kotlin.random.Random

/** What one day shows. [reviewCount] words are revision words: every new word of the learner's
 *  level has already been shown, and the level is never changed automatically. */
data class TodayContent(
    val date: LocalDate,
    val words: List<WordEntity>,
    val idiom: WordEntity?,
    val phrasal: WordEntity?,
    val level: EnglishLevel,
    val reviewCount: Int = 0
) {
    val wordOfDay: WordEntity? get() = words.firstOrNull()
}

/**
 * The daily schedule. Every day gets its own words (as many as the daily goal: 1, 3, 5 or 10),
 * one idiom, one phrasal verb and ten quiz questions. Rules:
 *
 *  - Nothing shown as new is ever shown as new again while unused content is left (the
 *    served_items table). With about 48,000 learnable words this lasts 13 years at 10 words a day.
 *  - Words come from the learner's level only, and the level is only ever changed by the learner
 *    in Settings. When every word of the level has been shown, the words seen longest ago come
 *    back as revision (marked on Home) instead of switching level.
 *  - Idioms and phrasal verbs take the learner's level first, then the nearest level, so none
 *    repeats for over ten years (see VocabularyRepository.phraseLevelOrder).
 *  - Very common "familiar" words never appear as new words.
 *  - A day's choice is stored in daily_plan, so it stays the same all day.
 *  - Quiz questions are keyed "TYPE:wordId" and never repeat either; they revise the words of
 *    the last two weeks first, then new words of the learner's level.
 */
class DailyContentRepository(
    private val database: WordNestDatabase,
    private val preferences: UserPreferencesRepository,
    private val progressRepository: ProgressRepository,
    private val vocabularyRepository: VocabularyRepository
) {
    private val wordDao = database.wordDao()
    private val servedDao = database.servedDao()
    private val planDao = database.dailyPlanDao()
    private val mutex = Mutex()

    /** True once idioms and phrasal verbs can be picked; Home refreshes when it turns true. */
    val phrasesReady get() = vocabularyRepository.phrasesReady

    suspend fun today(date: LocalDate = LocalDate.now()): TodayContent = mutex.withLock {
        // Never plan a day against a half-seeded database (it would look like every level is used up).
        vocabularyRepository.curatedReady.first { it }
        val settings = preferences.settings.first()
        val iso = date.toString()
        val wanted = settings.dailyGoal.wordsPerDay
        val level = settings.englishLevel
        val slug = VocabularyRepository.slugFor(level)

        val planned = planDao.items(iso, PlanSlot.WORDS).mapNotNull { it.itemKey.toIntOrNull() }.toMutableList()
        if (planned.size < wanted) {
            val fresh = wordDao.pickNewWords(listOf(slug), wanted - planned.size)
            // Revision words only once the whole pool is loaded: on the very first launch
            // (WordNet still loading) a short day simply shows fewer words.
            val review = if (fresh.size < wanted - planned.size && vocabularyRepository.wordNetReady.value) {
                wordDao.oldestSeenWords(slug, wanted - planned.size - fresh.size, planned + fresh.map { it.id } + listOf(-1))
            } else emptyList()
            val picked = fresh + review
            database.withTransaction {
                planDao.insertAll(picked.mapIndexed { i, w ->
                    DailyPlanEntity(iso, PlanSlot.WORDS, planned.size + i, w.id.toString())
                })
                servedDao.insertAll(fresh.map { ServedItemEntity(ServedKind.WORD, it.id.toString(), iso) })
                if (review.isNotEmpty()) {
                    val reviewedBefore = planDao.items(iso, PlanSlot.REVIEW).size
                    planDao.insertAll(review.mapIndexed { i, w -> DailyPlanEntity(iso, PlanSlot.REVIEW, reviewedBefore + i, w.id.toString()) })
                    servedDao.touch(ServedKind.WORD, review.map { it.id.toString() }, iso)
                }
            }
            planned += picked.map { it.id }
        }
        val ids = planned.take(wanted)
        val byId = wordDao.getByIds(ids).associateBy { it.id }
        val words = ids.mapNotNull { byId[it] }
        val reviewIds = planDao.items(iso, PlanSlot.REVIEW).mapNotNull { it.itemKey.toIntOrNull() }.toSet()

        // Idioms and phrasal verbs are only picked once their pool is loaded (a second or two after
        // the very first launch); until then the day simply has none, and Home refreshes when the
        // pool is ready (see phrasesReady). Nothing here waits while holding the lock.
        val order = VocabularyRepository.phraseLevelOrder(level)
        val canPick = vocabularyRepository.phrasesReady.value
        val idiom = plannedOrPick(iso, PlanSlot.IDIOM, ServedKind.IDIOM) {
            if (canPick) wordDao.pickNewIdiom(order[0], order[1], order[2]) else null
        }
        val phrasal = plannedOrPick(iso, PlanSlot.PHRASAL, ServedKind.PHRASAL) {
            if (canPick) wordDao.pickNewPhrasal(order[0], order[1], order[2]) else null
        }

        TodayContent(date, words, idiom, phrasal, level, reviewCount = words.count { it.id in reviewIds })
    }

    private suspend fun plannedOrPick(
        iso: String,
        slot: String,
        kind: String,
        pick: suspend () -> WordEntity?
    ): WordEntity? {
        planDao.items(iso, slot).firstOrNull()?.itemKey?.toIntOrNull()?.let { id ->
            return wordDao.getById(id)
        }
        val chosen = pick() ?: return null
        database.withTransaction {
            planDao.insertAll(listOf(DailyPlanEntity(iso, slot, 0, chosen.id.toString())))
            servedDao.insertAll(listOf(ServedItemEntity(kind, chosen.id.toString(), iso)))
        }
        return chosen
    }

    /**
     * Today's ten quiz questions. Built once per day and rebuilt identically when reopened, since
     * every random choice is seeded from the date and the question key.
     */
    suspend fun dailyQuiz(languageCode: String, date: LocalDate = LocalDate.now(), count: Int = 10): List<QuizQuestion> {
        val content = today(date)
        return mutex.withLock {
            val iso = date.toString()
            var keys = planDao.items(iso, PlanSlot.QUIZ).map { it.itemKey }
            if (keys.size < count) {
                val recent = planDao.recentKeys(PlanSlot.WORDS, date.minusDays(14).toString()).mapNotNull { it.toIntOrNull() }
                val due = progressRepository.dueForRevision(limit = 20).map { it.wordId }
                val fresh = wordDao.sampleWords(VocabularyRepository.levelsAround(content.level), 60).map { it.id }
                val candidateIds = (recent + due + fresh).distinct()
                val newKeys = chooseQuestionKeys(candidateIds, count - keys.size, iso, content.level, exclude = keys.toSet())
                database.withTransaction {
                    planDao.insertAll(newKeys.mapIndexed { i, k -> DailyPlanEntity(iso, PlanSlot.QUIZ, keys.size + i, k) })
                    servedDao.insertAll(newKeys.map { ServedItemEntity(ServedKind.QUESTION, it, iso) })
                }
                keys = keys + newKeys
            }
            buildQuestions(keys, iso, content.level, languageCode)
        }
    }

    /**
     * Quiz for one category (Explore). Same never-repeat rule as the daily quiz, but not tied to a
     * day: each run gets questions that were never asked before.
     */
    suspend fun categoryQuiz(category: String, languageCode: String, count: Int = 10): List<QuizQuestion> = mutex.withLock {
        val level = preferences.settings.first().englishLevel
        val iso = LocalDate.now().toString()
        val candidates = wordDao.sampleInCategory(category, VocabularyRepository.slugFor(level), 80)
            .filter { !it.isIdiom || category.contains("idiom") }
        val keys = chooseQuestionKeys(candidates.map { it.id }, count, "$iso-$category-${System.nanoTime()}", level, emptySet())
        servedDao.insertAll(keys.map { ServedItemEntity(ServedKind.QUESTION, it, iso) })
        buildQuestions(keys, "$iso-$category", level, languageCode, extraPool = candidates)
    }

    private suspend fun chooseQuestionKeys(
        candidateIds: List<Int>,
        count: Int,
        seedText: String,
        level: EnglishLevel,
        exclude: Set<String>
    ): List<String> {
        if (count <= 0 || candidateIds.isEmpty()) return emptyList()
        val random = Random(seedText.hashCode())
        // Questions are only ever about words of the learner's level (revision lists and recent
        // days could hold words from an earlier level setting).
        val slug = VocabularyRepository.slugFor(level)
        val words = wordDao.getByIds(candidateIds.take(400)).filter { it.difficulty == slug }.associateBy { it.id }
        val pool = distractorPool(seedText, level) + words.values
        val chosen = ArrayList<String>()
        val usedWords = HashSet<Int>()
        val types = QuizQuestionType.entries
        for (id in candidateIds) {
            if (chosen.size >= count) break
            val word = words[id] ?: continue
            if (id in usedWords) continue
            for (type in types.shuffled(random)) {
                val key = "${type.name}:$id"
                if (key in exclude || servedDao.isServed(ServedKind.QUESTION, key)) continue
                // Only keep a question that can really be built (enough options, an example, etc.).
                if (QuizGenerator.buildFor(type, word, pool, "en", Random(key.hashCode())) == null) continue
                chosen += key
                usedWords += id
                break
            }
        }
        return chosen
    }

    private suspend fun buildQuestions(
        keys: List<String>,
        seedText: String,
        level: EnglishLevel,
        languageCode: String,
        extraPool: List<WordEntity> = emptyList()
    ): List<QuizQuestion> {
        val parsed = keys.mapNotNull { key ->
            val type = runCatching { QuizQuestionType.valueOf(key.substringBefore(':')) }.getOrNull()
            val id = key.substringAfter(':').toIntOrNull()
            if (type == null || id == null) null else Triple(key, type, id)
        }
        val words = wordDao.getByIds(parsed.map { it.third }).associateBy { it.id }
        val pool = distractorPool(seedText, level) + words.values + extraPool
        return parsed.mapNotNull { (key, type, id) ->
            val word = words[id] ?: return@mapNotNull null
            QuizGenerator.buildFor(type, word, pool, languageCode, Random((seedText + key).hashCode()))
                ?: QuizGenerator.buildFor(QuizQuestionType.CHOOSE_MEANING, word, pool, languageCode, Random(key.hashCode()))
        }
    }

    private suspend fun distractorPool(seedText: String, level: EnglishLevel): List<WordEntity> {
        val bucket = Math.floorMod(seedText.hashCode(), POOL_MOD)
        return wordDao.stableSlice(VocabularyRepository.levelsAround(level), POOL_MOD, bucket, 160)
    }

    /** Fresh words of the learner's own level for the flashcard deck, never shown before
     *  (very common "familiar" words are never included). */
    suspend fun newFlashcardWords(count: Int = 10): List<WordEntity> = mutex.withLock {
        val level = preferences.settings.first().englishLevel
        wordDao.pickNewWords(listOf(VocabularyRepository.slugFor(level)), count)
    }

    /** Called once a flashcard has been seen, so it never comes back as a new word. */
    suspend fun markWordsSeen(ids: Collection<Int>) {
        val iso = LocalDate.now().toString()
        servedDao.insertAll(ids.map { ServedItemEntity(ServedKind.WORD, it.toString(), iso) })
    }

    /** How many never-shown words are left at [level] (shown in Progress). */
    suspend fun wordsLeft(level: EnglishLevel): Int = wordDao.countNewWords(listOf(VocabularyRepository.slugFor(level)))

    /** Idioms and phrasal verbs of [level] not shown yet (Progress screen). */
    suspend fun phrasesLeft(level: EnglishLevel): Pair<Int, Int> {
        val slug = VocabularyRepository.slugFor(level)
        return wordDao.countNewPhrases(slug, 1, ServedKind.IDIOM) to wordDao.countNewPhrases(slug, 0, ServedKind.PHRASAL)
    }

    suspend fun resetHistory() {
        servedDao.clearAll()
        planDao.clearAll()
    }

    private companion object {
        const val POOL_MOD = 61
    }
}
