package com.wordnest.dailyvocabulary.di

import android.content.Context
import com.wordnest.dailyvocabulary.data.local.WordNestDatabase
import com.wordnest.dailyvocabulary.data.prefs.UserPreferencesRepository
import com.wordnest.dailyvocabulary.data.repository.GamificationRepository
import com.wordnest.dailyvocabulary.data.repository.ProgressRepository
import com.wordnest.dailyvocabulary.data.repository.QuizRepository
import com.wordnest.dailyvocabulary.data.repository.VocabularyRepository
import com.wordnest.dailyvocabulary.tts.PronunciationPlayer
import kotlinx.coroutines.flow.first

/**
 * Hand-rolled dependency container (no Hilt/Dagger) — deliberate, given this
 * project can't be compiled in the environment it was authored in: fewer
 * annotation-processing moving parts means fewer ways for something to be
 * subtly wrong that only an actual build would catch. One instance is
 * created in [com.wordnest.dailyvocabulary.WordNestApp] and lives for the
 * process lifetime.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    private val database = WordNestDatabase.getInstance(appContext)

    val preferencesRepository = UserPreferencesRepository(appContext)

    val vocabularyRepository = VocabularyRepository(
        wordDao = database.wordDao(),
        wordOfDayDao = database.wordOfDayDao(),
        currentLevel = { preferencesRepository.settings.first().englishLevel }
    )

    val contentRepository = com.wordnest.dailyvocabulary.data.content.ContentRepository(appContext)

    val progressRepository = ProgressRepository(
        progressDao = database.progressDao(),
        mistakeDao = database.mistakeDao(),
        activityDao = database.activityDao()
    )

    val gamificationRepository = GamificationRepository(
        activityDao = database.activityDao(),
        achievementDao = database.achievementDao(),
        quizDao = database.quizDao(),
        progressDao = database.progressDao(),
        weeklyChallengeDao = database.weeklyChallengeDao(),
        gameHighScoreDao = database.gameHighScoreDao()
    )


    // Exposed directly for screens whose needs are simple CRUD against one
    // table (bookmarks, custom words, flashcard collections, game scores) —
    // a repository wrapper would add a file and no behaviour.
    val activityDao = database.activityDao()
    val bookmarkDao = database.bookmarkDao()
    val customWordDao = database.customWordDao()
    val mistakeDao = database.mistakeDao()
    val flashcardCollectionDao = database.flashcardCollectionDao()
    val gameHighScoreDao = database.gameHighScoreDao()

    val pronunciationPlayer = PronunciationPlayer(appContext)

    val dailyContentRepository = com.wordnest.dailyvocabulary.data.repository.DailyContentRepository(
        database = database,
        preferences = preferencesRepository,
        progressRepository = progressRepository,
        vocabularyRepository = vocabularyRepository
    )

    val quizRepository = QuizRepository(
        dailyContentRepository = dailyContentRepository,
        quizDao = database.quizDao()
    )

    val translationRepository = com.wordnest.dailyvocabulary.data.repository.TranslationRepository(
        database.translationDao(),
        context
    )
}
