package com.wordnest.dailyvocabulary.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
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
import com.wordnest.dailyvocabulary.ui.screens.games.wordmatch.WordMatchScreen
import com.wordnest.dailyvocabulary.ui.screens.games.wordmatch.WordMatchViewModel
import com.wordnest.dailyvocabulary.ui.screens.games.wordpuzzle.WordPuzzleScreen
import com.wordnest.dailyvocabulary.ui.screens.games.wordpuzzle.WordPuzzleViewModel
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
    BottomTab(Destinations.PRACTICE, R.string.nav_practice, Icons.Filled.Extension),
    BottomTab(Destinations.MY_WORDS, R.string.nav_my_words, Icons.AutoMirrored.Filled.MenuBook),
    BottomTab(Destinations.PROGRESS, R.string.nav_progress, Icons.AutoMirrored.Filled.TrendingUp)
)

/**
 * Switches bottom tabs. Home is always the root of the back stack, so:
 *  - Home pops everything above it (this was the bug: the old code popped to the graph's start
 *    destination, which is Onboarding on a first run and is no longer on the stack, so Home did
 *    nothing from Explore);
 *  - other tabs sit directly on top of Home, keeping their own scroll state.
 */
fun NavHostController.openTab(route: String) {
    if (route == Destinations.HOME) {
        if (!popBackStack(Destinations.HOME, inclusive = false)) {
            navigate(Destinations.HOME) { popUpTo(0) { inclusive = true }; launchSingleTop = true }
        }
        return
    }
    navigate(route) {
        popUpTo(Destinations.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun WordNestAppRoot(
    viewModelFactory: AppViewModelFactory,
    startDestination: String,
    pendingWordId: Int? = null,
    onPendingWordConsumed: () -> Unit = {},
    onOnboardingFinished: () -> Unit = {}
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
    val back: () -> Unit = { if (!navController.popBackStack()) navController.openTab(Destinations.HOME) }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    BOTTOM_TABS.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navController.openTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())
        ) {
            composable(Destinations.ONBOARDING) {
                val vm: OnboardingViewModel = viewModel(factory = viewModelFactory)
                OnboardingScreen(viewModel = vm, onFinished = {
                    navController.navigate(Destinations.HOME) {
                        popUpTo(Destinations.ONBOARDING) { inclusive = true }
                    }
                    onOnboardingFinished()
                })
            }

            composable(Destinations.HOME) {
                val vm: HomeViewModel = viewModel(factory = viewModelFactory)
                HomeScreen(
                    viewModel = vm,
                    onOpenWordDetail = { navController.navigate(Destinations.wordDetail(it)) },
                    onOpenQuiz = { navController.navigate(Destinations.quiz()) },
                    onOpenFlashcards = { navController.navigate(Destinations.flashcards()) },
                    onOpenRevision = { navController.navigate(Destinations.revision()) },
                    onOpenGames = { navController.navigate(Destinations.GAMES_HUB) },
                    onOpenSettings = { navController.navigate(Destinations.SETTINGS) },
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
                    onOpenQuiz = { navController.navigate(Destinations.quiz(it)) },
                    onBack = back
                )
            }

            composable(
                route = Destinations.WORD_DETAIL,
                arguments = listOf(navArgument("wordId") { type = NavType.IntType })
            ) {
                val vm: WordDetailViewModel = viewModel(factory = viewModelFactory)
                WordDetailScreen(viewModel = vm, onBack = back)
            }

            composable(Destinations.PRACTICE) {
                val vm: PracticeViewModel = viewModel(factory = viewModelFactory)
                PracticeScreen(
                    viewModel = vm,
                    onOpenQuiz = { navController.navigate(Destinations.quiz()) },
                    onOpenFlashcards = { navController.navigate(Destinations.flashcards()) },
                    onOpenRevision = { navController.navigate(Destinations.revision()) },
                    onOpenGames = { navController.navigate(Destinations.GAMES_HUB) },
                    onOpenGame = { navController.navigate(Destinations.game(it)) },
                    onOpenVisual = { navController.navigate(Destinations.VISUAL) }
                )
            }

            composable(Destinations.DAILY5) {
                // Old route kept for links from earlier versions: today's words now live on Home.
                LaunchedEffect(Unit) { navController.openTab(Destinations.HOME) }
            }

            composable(Destinations.ROOTS) {
                val vm: com.wordnest.dailyvocabulary.ui.screens.roots.RootsViewModel = viewModel(factory = viewModelFactory)
                com.wordnest.dailyvocabulary.ui.screens.roots.RootsScreen(
                    vm, onBack = back,
                    onOpenWord = { navController.navigate(Destinations.wordDetail(it)) }
                )
            }

            composable(Destinations.STORY) {
                val vm: com.wordnest.dailyvocabulary.ui.screens.story.StoryViewModel = viewModel(factory = viewModelFactory)
                com.wordnest.dailyvocabulary.ui.screens.story.StoryScreen(
                    vm, onBack = back,
                    onOpenWord = { navController.navigate(Destinations.wordDetail(it)) }
                )
            }

            composable(Destinations.VISUAL) {
                val vm: com.wordnest.dailyvocabulary.ui.screens.visual.VisualVocabViewModel = viewModel(factory = viewModelFactory)
                com.wordnest.dailyvocabulary.ui.screens.visual.VisualVocabScreen(vm, onBack = back)
            }

            composable(Destinations.GAMES_HUB) {
                val vm: GamesViewModel = viewModel(factory = viewModelFactory)
                GamesScreen(viewModel = vm, onBack = back, onOpenGame = { navController.navigate(Destinations.game(it)) })
            }

            composable(
                route = Destinations.GAME,
                arguments = listOf(navArgument("gameId") { type = NavType.StringType })
            ) { backStackEntry ->
                when (backStackEntry.arguments?.getString("gameId")) {
                    GameId.WORD_SCRAMBLE -> {
                        val vm: WordScrambleViewModel = viewModel(factory = viewModelFactory)
                        WordScrambleScreen(viewModel = vm, onBack = back)
                    }
                    GameId.WORD_MATCH -> {
                        val vm: WordMatchViewModel = viewModel(factory = viewModelFactory)
                        WordMatchScreen(viewModel = vm, onBack = back)
                    }
                    GameId.WORD_PUZZLE -> {
                        val vm: WordPuzzleViewModel = viewModel(factory = viewModelFactory)
                        WordPuzzleScreen(viewModel = vm, onBack = back)
                    }
                    GameId.PICTURE_WORDS -> LaunchedEffect(Unit) {
                        navController.popBackStack()
                        navController.navigate(Destinations.VISUAL)
                    }
                    in GameId.ROUND_GAMES -> {
                        val vm: RoundGameViewModel = viewModel(factory = viewModelFactory)
                        RoundGameScreen(viewModel = vm, onBack = back)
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
                    },
                    navArgument("mode") {
                        type = NavType.StringType
                        defaultValue = "new"
                    }
                )
            ) {
                val vm: FlashcardsViewModel = viewModel(factory = viewModelFactory)
                FlashcardsScreen(viewModel = vm, onBack = back)
            }

            composable(
                route = Destinations.QUIZ,
                arguments = listOf(navArgument("category") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                })
            ) {
                val vm: QuizViewModel = viewModel(factory = viewModelFactory)
                QuizScreen(viewModel = vm, onBack = back)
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
                SettingsScreen(viewModel = vm, onBack = back)
            }
        }
    }
}
