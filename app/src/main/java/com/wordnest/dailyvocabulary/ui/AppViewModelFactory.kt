package com.wordnest.dailyvocabulary.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import com.wordnest.dailyvocabulary.di.AppContainer

/**
 * Manual ViewModel factory (no Hilt/Dagger — see di/AppContainer.kt for why).
 * Every screen ViewModel gets one branch here. It's a long `when`, not
 * clever — on purpose: a reflective or auto-registering factory would be
 * fewer lines but impossible to verify by reading in an environment where
 * this project can't actually be compiled to catch a wiring mistake.
 */
@Suppress("UNCHECKED_CAST")
class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val vm = createViewModel(modelClass, extras)
            ?: throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        return vm as T
    }

    private fun createViewModel(modelClass: Class<*>, extras: CreationExtras): ViewModel? {
        return when (modelClass) {
            com.wordnest.dailyvocabulary.ui.screens.onboarding.OnboardingViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.onboarding.OnboardingViewModel(container.preferencesRepository)

            com.wordnest.dailyvocabulary.ui.screens.home.HomeViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.home.HomeViewModel(
                    container.dailyContentRepository, container.progressRepository,
                    container.gamificationRepository, container.preferencesRepository,
                    container.quizRepository, container.bookmarkDao, container.pronunciationPlayer
                )

            com.wordnest.dailyvocabulary.ui.screens.explore.ExploreViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.explore.ExploreViewModel(container.vocabularyRepository)

            com.wordnest.dailyvocabulary.ui.screens.explore.CategoryWordsViewModel::class.java -> {
                val category = extras.createSavedStateHandle().get<String>("category")
                    ?: throw IllegalArgumentException("Missing required nav argument \"category\"")
                com.wordnest.dailyvocabulary.ui.screens.explore.CategoryWordsViewModel(
                    category, container.vocabularyRepository
                )
            }

            com.wordnest.dailyvocabulary.ui.screens.settings.SettingsViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.settings.SettingsViewModel(
                    appContext = container.appContext,
                    preferencesRepository = container.preferencesRepository,
                    progressRepository = container.progressRepository,
                    gamificationRepository = container.gamificationRepository,
                    customWordDao = container.customWordDao,
                    bookmarkDao = container.bookmarkDao
                )

            com.wordnest.dailyvocabulary.ui.screens.progress.ProgressViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.progress.ProgressViewModel(
                    container.vocabularyRepository, container.progressRepository,
                    container.gamificationRepository, container.quizRepository,
                    container.dailyContentRepository, container.preferencesRepository
                )

            com.wordnest.dailyvocabulary.ui.screens.mywords.MyWordsViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.mywords.MyWordsViewModel(
                    container.bookmarkDao, container.customWordDao, container.mistakeDao
                )

            com.wordnest.dailyvocabulary.ui.screens.roots.RootsViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.roots.RootsViewModel(
                    container.contentRepository, container.vocabularyRepository, container.preferencesRepository
                )

            com.wordnest.dailyvocabulary.ui.screens.story.StoryViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.story.StoryViewModel(
                    container.contentRepository, container.vocabularyRepository
                )

            com.wordnest.dailyvocabulary.ui.screens.visual.VisualVocabViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.visual.VisualVocabViewModel(
                    container.contentRepository, container.preferencesRepository, container.pronunciationPlayer
                )

            com.wordnest.dailyvocabulary.ui.screens.games.GamesViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.games.GamesViewModel(container.gameHighScoreDao, container.preferencesRepository)

            com.wordnest.dailyvocabulary.ui.screens.games.wordscramble.WordScrambleViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.games.wordscramble.WordScrambleViewModel(
                    container.vocabularyRepository, container.gameHighScoreDao, container.gamificationRepository
                )

            com.wordnest.dailyvocabulary.ui.screens.games.wordmatch.WordMatchViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.games.wordmatch.WordMatchViewModel(
                    container.vocabularyRepository, container.gameHighScoreDao, container.gamificationRepository
                )

            com.wordnest.dailyvocabulary.ui.screens.games.wordpuzzle.WordPuzzleViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.games.wordpuzzle.WordPuzzleViewModel(
                    container.vocabularyRepository, container.gameHighScoreDao, container.gamificationRepository
                )

            com.wordnest.dailyvocabulary.ui.screens.games.RoundGameViewModel::class.java -> {
                val gameId = extras.createSavedStateHandle().get<String>("gameId")
                    ?: throw IllegalArgumentException("Missing required nav argument \"gameId\"")
                com.wordnest.dailyvocabulary.ui.screens.games.RoundGameViewModel(
                    gameId, container.vocabularyRepository, container.gameHighScoreDao,
                    container.gamificationRepository, container.pronunciationPlayer, container.preferencesRepository
                )
            }

            com.wordnest.dailyvocabulary.ui.screens.practice.PracticeViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.practice.PracticeViewModel(container.progressRepository)

            com.wordnest.dailyvocabulary.ui.screens.quiz.QuizViewModel::class.java ->
                com.wordnest.dailyvocabulary.ui.screens.quiz.QuizViewModel(
                    category = extras.createSavedStateHandle().get<String>("category"),
                    quizRepository = container.quizRepository,
                    progressRepository = container.progressRepository,
                    gamificationRepository = container.gamificationRepository,
                    preferencesRepository = container.preferencesRepository
                )

            com.wordnest.dailyvocabulary.ui.screens.flashcards.FlashcardsViewModel::class.java -> {
                val collectionId = extras.createSavedStateHandle().get<Long>("collectionId")?.takeIf { it >= 0 }
                com.wordnest.dailyvocabulary.ui.screens.flashcards.FlashcardsViewModel(
                    collectionId = collectionId,
                    savedState = extras.createSavedStateHandle(),
                    vocabularyRepository = container.vocabularyRepository,
                    dailyContentRepository = container.dailyContentRepository,
                    progressRepository = container.progressRepository,
                    gamificationRepository = container.gamificationRepository,
                    preferencesRepository = container.preferencesRepository,
                    flashcardCollectionDao = container.flashcardCollectionDao,
                    bookmarkDao = container.bookmarkDao,
                    pronunciationPlayer = container.pronunciationPlayer
                )
            }

            com.wordnest.dailyvocabulary.ui.screens.worddetail.WordDetailViewModel::class.java -> {
                val wordId = requireIntArg(extras, "wordId")
                com.wordnest.dailyvocabulary.ui.screens.worddetail.WordDetailViewModel(
                    wordId = wordId,
                    vocabularyRepository = container.vocabularyRepository,
                    progressRepository = container.progressRepository,
                    gamificationRepository = container.gamificationRepository,
                    preferencesRepository = container.preferencesRepository,
                    bookmarkDao = container.bookmarkDao,
                    pronunciationPlayer = container.pronunciationPlayer
                )
            }

            else -> null
        }
    }

    /** Reads a nav-graph argument out of the SavedStateHandle Navigation
     *  Compose populates automatically when a ViewModel is created scoped to
     *  a NavBackStackEntry. Accepts either an Int (if the route declared
     *  `NavType.IntType`) or a String fallback, so a route wiring mistake
     *  (forgetting the navArgument type) fails loudly instead of silently
     *  defaulting to word id 0. */
    private fun requireIntArg(extras: CreationExtras, key: String): Int {
        val handle = extras.createSavedStateHandle()
        return handle.get<Int>(key)
            ?: handle.get<String>(key)?.toIntOrNull()
            ?: throw IllegalArgumentException("Missing required nav argument \"$key\"")
    }
}
