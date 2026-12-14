package com.wordnest.dailyvocabulary.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.local.entity.GameId
import com.wordnest.dailyvocabulary.ui.AppViewModelFactory
import com.wordnest.dailyvocabulary.ui.screens.explore.CategoryWordsScreen
import com.wordnest.dailyvocabulary.ui.screens.explore.CategoryWordsViewModel
import com.wordnest.dailyvocabulary.ui.screens.explore.ExploreScreen
import com.wordnest.dailyvocabulary.ui.screens.explore.ExploreViewModel
import com.wordnest.dailyvocabulary.ui.screens.flashcards.FlashcardsScreen
import com.wordnest.dailyvocabulary.ui.screens.flashcards.FlashcardsViewModel
import com.wordnest.dailyvocabulary.ui.screens.games.GamesScreen
import com.wordnest.dailyvocabulary.ui.screens.games.GamesViewModel
import com.wordnest.dailyvocabulary.ui.screens.games.RoundGameScreen
import com.wordnest.dailyvocabulary.ui.screens.games.RoundGameViewModel
import com.wordnest.dailyvocabulary.ui.screens.games.wordpuzzle.WordPuzzleScreen
import com.wordnest.dailyvocabulary.ui.screens.games.wordpuzzle.WordPuzzleViewModel
import com.wordnest.dailyvocabulary.ui.screens.games.wordmatch.WordMatchScreen
import com.wordnest.dailyvocabulary.ui.screens.games.wordmatch.WordMatchViewModel
import com.wordnest.dailyvocabulary.ui.screens.games.wordscramble.WordScrambleScreen
import com.wordnest.dailyvocabulary.ui.screens.games.wordscramble.WordScrambleViewModel
import com.wordnest.dailyvocabulary.ui.screens.home.HomeScreen
import com.wordnest.dailyvocabulary.ui.screens.home.HomeViewModel
import com.wordnest.dailyvocabulary.ui.screens.mywords.MyWordsScreen
import com.wordnest.dailyvocabulary.ui.screens.mywords.MyWordsViewModel
import com.wordnest.dailyvocabulary.ui.screens.onboarding.OnboardingScreen
import com.wordnest.dailyvocabulary.ui.screens.onboarding.OnboardingViewModel
import com.wordnest.dailyvocabulary.ui.screens.practice.PracticeScreen
import com.wordnest.dailyvocabulary.ui.screens.practice.PracticeViewModel
import com.wordnest.dailyvocabulary.ui.screens.progress.ProgressScreen
import com.wordnest.dailyvocabulary.ui.screens.progress.ProgressViewModel
import com.wordnest.dailyvocabulary.ui.screens.quiz.QuizScreen
import com.wordnest.dailyvocabulary.ui.screens.quiz.QuizViewModel
import com.wordnest.dailyvocabulary.ui.screens.settings.SettingsScreen
import com.wordnest.dailyvocabulary.ui.screens.settings.SettingsViewModel
import com.wordnest.dailyvocabulary.ui.screens.worddetail.WordDetailScreen
import com.wordnest.dailyvocabulary.ui.screens.worddetail.WordDetailViewModel

private data class BottomTab(val route: String, val labelRes: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val BOTTOM_TABS = listOf(
    BottomTab(Destinations.HOME, R.string.nav_home, Icons.Filled.Home),
    BottomTab(Destinations.EXPLORE, R.string.nav_explore, Icons.Filled.Search),
    BottomTab(Destinations.PRACTICE, R.string.nav_practice, Icons.Filled.PlayArrow),
    BottomTab(Destinations.MY_WORDS, R.string.nav_my_words, Icons.AutoMirrored.Filled.MenuBook),
    BottomTab(Destinations.PROGRESS, R.string.nav_progress, Icons.Filled.TrendingUp)
)

/** The app's root composable once onboarding is resolved one way or the
 *  other: a 5-tab bottom-nav Scaffold (section 20) wrapping a NavHost that
 *  covers every other screen. Settings is reached from Home's header rather
 *  than being a sixth tab, per section 20. */
@Composable
fun WordNestAppRoot(
    viewModelFactory: AppViewModelFactory,
    startDestination: String,
    pendingWordId: Int? = null,
    onPendingWordConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()

    // A tapped Word-of-the-Day notification opens that word (once onboarding is done).
    LaunchedEffect(pendingWordId) {
        if (pendingWordId != null) {
            if (startDestination != Destinations.ONBOARDING) {
                navController.navigate(Destinations.wordDetail(pendingWordId))
            }
            onPendingWordConsumed()
        }
    }
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route
    val showBottomBar = BOTTOM_TABS.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    BOTTOM_TABS.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            // Each screen has its own Scaffold/TopAppBar, so the root Scaffold's
            // inner padding is applied only for the bottom bar's height here.
            modifier = Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())
        ) {
            composable(Destinations.ONBOARDING) {
                val vm: OnboardingViewModel = viewModel(factory = viewModelFactory)
                OnboardingScreen(viewModel = vm, onFinished = {
                    navController.navigate(Destinations.HOME) {
                        popUpTo(Destinations.ONBOARDING) { inclusive = true }
                    }
                })
            }

            composable(Destinations.HOME) {
                val vm: HomeViewModel = viewModel(factory = viewModelFactory)
                HomeScreen(
                    viewModel = vm,
                    onOpenWordDetail = { navController.navigate(Destinations.wordDetail(it)) },
                    onOpenQuiz = { navController.navigate(Destinations.QUIZ) },
                    onOpenFlashcards = { navController.navigate(Destinations.flashcards()) },
                    onOpenGames = { navController.navigate(Destinations.GAMES_HUB) },
                    onOpenExplore = { navController.navigate(Destinations.EXPLORE) },
                    onOpenSettings = { navController.navigate(Destinations.SETTINGS) },
                    onOpenLanguagePicker = { navController.navigate(Destinations.SETTINGS) },
                    onOpenDaily5 = { navController.navigate(Destinations.DAILY5) },
                    onOpenRoots = { navController.navigate(Destinations.ROOTS) },
                    onOpenStory = { navController.navigate(Destinations.STORY) },
                    onOpenVisual = { navController.navigate(Destinations.VISUAL) }
                )
            }

            composable(Destinations.EXPLORE) {
                val vm: ExploreViewModel = viewModel(factory = viewModelFactory)
                ExploreScreen(
                    viewModel = vm,
                    onOpenWord = { navController.navigate(Destinations.wordDetail(it)) },
                    onOpenCategory = { navController.navigate(Destinations.categoryWords(it)) }
                )
            }

            composable(
                route = Destinations.CATEGORY_WORDS,
                arguments = listOf(navArgument("category") { type = NavType.StringType })
            ) {
                val vm: CategoryWordsViewModel = viewModel(factory = viewModelFactory)
                CategoryWordsScreen(
                    viewModel = vm,
                    onOpenWord = { navController.navigate(Destinations.wordDetail(it)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Destinations.WORD_DETAIL,
                arguments = listOf(navArgument("wordId") { type = NavType.IntType })
            ) {
                val vm: WordDetailViewModel = viewModel(factory = viewModelFactory)
                WordDetailScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Destinations.PRACTICE) {
                val vm: PracticeViewModel = viewModel(factory = viewModelFactory)
                PracticeScreen(
                    viewModel = vm,
                    onOpenQuiz = { navController.navigate(Destinations.QUIZ) },
                    onOpenFlashcards = { navController.navigate(Destinations.flashcards()) },
                    onOpenGames = { navController.navigate(Destinations.GAMES_HUB) }
                )
            }

            composable(Destinations.DAILY5) {
                val vm: com.wordnest.dailyvocabulary.ui.screens.daily5.Daily5ViewModel = viewModel(factory = viewModelFactory)
                com.wordnest.dailyvocabulary.ui.screens.daily5.Daily5Screen(
                    vm, onBack = { navController.popBackStack() },
                    onOpenWord = { navController.navigate(Destinations.wordDetail(it)) }
                )
            }

            composable(Destinations.ROOTS) {
                val vm: com.wordnest.dailyvocabulary.ui.screens.roots.RootsViewModel = viewModel(factory = viewModelFactory)
                com.wordnest.dailyvocabulary.ui.screens.roots.RootsScreen(
                    vm, onBack = { navController.popBackStack() },
                    onOpenWord = { navController.navigate(Destinations.wordDetail(it)) }
                )
            }

            composable(Destinations.STORY) {
                val vm: com.wordnest.dailyvocabulary.ui.screens.story.StoryViewModel = viewModel(factory = viewModelFactory)
                com.wordnest.dailyvocabulary.ui.screens.story.StoryScreen(
                    vm, onBack = { navController.popBackStack() },
                    onOpenWord = { navController.navigate(Destinations.wordDetail(it)) }
                )
            }

            composable(Destinations.VISUAL) {
                val vm: com.wordnest.dailyvocabulary.ui.screens.visual.VisualVocabViewModel = viewModel(factory = viewModelFactory)
                com.wordnest.dailyvocabulary.ui.screens.visual.VisualVocabScreen(
                    vm, onBack = { navController.popBackStack() },
                    onOpenWord = { navController.navigate(Destinations.wordDetail(it)) }
                )
            }

            composable(Destinations.GAMES_HUB) {
                val vm: GamesViewModel = viewModel(factory = viewModelFactory)
                GamesScreen(viewModel = vm, onOpenGame = { navController.navigate(Destinations.game(it)) })
            }

            composable(
                route = Destinations.GAME,
                arguments = listOf(navArgument("gameId") { type = NavType.StringType })
            ) { backStackEntry ->
                when (backStackEntry.arguments?.getString("gameId")) {
                    GameId.WORD_SCRAMBLE -> {
                        val vm: WordScrambleViewModel = viewModel(factory = viewModelFactory)
                        WordScrambleScreen(viewModel = vm, onBack = { navController.popBackStack() })
                    }
                    GameId.WORD_MATCH -> {
                        val vm: WordMatchViewModel = viewModel(factory = viewModelFactory)
                        WordMatchScreen(viewModel = vm, onBack = { navController.popBackStack() })
                    }
                    GameId.WORD_PUZZLE -> {
                        val vm: WordPuzzleViewModel = viewModel(factory = viewModelFactory)
                        WordPuzzleScreen(viewModel = vm, onBack = { navController.popBackStack() })
                    }
                    GameId.GUESS_THE_WORD, GameId.MISSING_LETTERS, GameId.SYNONYM_CHALLENGE,
                    GameId.ANTONYM_BATTLE, GameId.SPELLING_BEE, GameId.RAPID_FIRE -> {
                        val vm: RoundGameViewModel = viewModel(factory = viewModelFactory)
                        RoundGameScreen(viewModel = vm, onBack = { navController.popBackStack() })
                    }
                    else -> LaunchedEffect(Unit) { navController.popBackStack() }
                }
            }

            composable(
                route = Destinations.FLASHCARDS,
                arguments = listOf(
                    navArgument("collectionId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) {
                val vm: FlashcardsViewModel = viewModel(factory = viewModelFactory)
                FlashcardsScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Destinations.QUIZ) {
                val vm: QuizViewModel = viewModel(factory = viewModelFactory)
                QuizScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Destinations.MY_WORDS) {
                val vm: MyWordsViewModel = viewModel(factory = viewModelFactory)
                MyWordsScreen(viewModel = vm, onOpenWord = { navController.navigate(Destinations.wordDetail(it)) })
            }

            composable(Destinations.PROGRESS) {
                val vm: ProgressViewModel = viewModel(factory = viewModelFactory)
                ProgressScreen(viewModel = vm)
            }

            composable(Destinations.SETTINGS) {
                val vm: SettingsViewModel = viewModel(factory = viewModelFactory)
                SettingsScreen(viewModel = vm)
            }
        }
    }
}
