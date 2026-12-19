package com.wordnest.dailyvocabulary.ui.screens.games.wordpuzzle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.local.dao.GameHighScoreDao
import com.wordnest.dailyvocabulary.data.local.entity.GameId
import com.wordnest.dailyvocabulary.data.repository.GamificationRepository
import com.wordnest.dailyvocabulary.data.repository.VocabularyRepository
import com.wordnest.dailyvocabulary.domain.games.GameRoundFactory
import com.wordnest.dailyvocabulary.domain.games.WordSearchGenerator
import com.wordnest.dailyvocabulary.domain.games.WordSearchPuzzle
import com.wordnest.dailyvocabulary.domain.gamification.XpRules
import com.wordnest.dailyvocabulary.ui.screens.games.toGameWord
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PuzzleClue(val word: String, val clue: String)

data class WordPuzzleUiState(
    val puzzle: WordSearchPuzzle? = null,
    val clues: List<PuzzleClue> = emptyList(),
    val found: Set<String> = emptySet(),
    val foundCells: Set<Pair<Int, Int>> = emptySet(),
    val start: Pair<Int, Int>? = null,
    val lastSelectionMissed: Boolean = false,
    val bestScore: Int? = null,
    val isLoading: Boolean = true,
    val isComplete: Boolean = false,
    val notEnoughWords: Boolean = false
) {
    val score: Int get() = found.size * XpRules.FLASHCARD_REVIEW_XP
}

/** Word Puzzle: a word search where each clue is a *meaning* and the player finds the matching word. */
class WordPuzzleViewModel(
    private val vocabularyRepository: VocabularyRepository,
    private val gameHighScoreDao: GameHighScoreDao,
    private val gamificationRepository: GamificationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WordPuzzleUiState())
    val uiState: StateFlow<WordPuzzleUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val best = gameHighScoreDao.get(GameId.WORD_PUZZLE)?.bestScore
            val candidates = vocabularyRepository.mixedSample()
                .map { it.toGameWord() }
                .filter { it.isSimpleWord && it.word.length <= GRID_SIZE }
                .shuffled()
                .take(WORDS_PER_PUZZLE)
            val puzzle = WordSearchGenerator.generate(candidates.map { it.word }, GRID_SIZE, Random.Default)
            val clues = puzzle.placements.mapNotNull { placement ->
                candidates.firstOrNull { it.word.uppercase() == placement.word }?.let {
                    PuzzleClue(placement.word, GameRoundFactory.maskWord(it.meaning, it.word))
                }
            }
            _uiState.value = WordPuzzleUiState(
                puzzle = puzzle,
                clues = clues,
                bestScore = best,
                isLoading = false,
                notEnoughWords = clues.size < MIN_WORDS
            )
        }
    }

    /** Tap-to-select: first tap sets the start cell, second tap is the end of the line. */
    fun onCellTapped(row: Int, col: Int) {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        if (state.isComplete) return
        val start = state.start
        if (start == null) {
            _uiState.value = state.copy(start = row to col, lastSelectionMissed = false)
            return
        }
        if (start == row to col) {
            _uiState.value = state.copy(start = null)
            return
        }
        val match = WordSearchGenerator.matchSelection(puzzle, start.first, start.second, row, col)
        if (match == null || match.word in state.found) {
            _uiState.value = state.copy(start = null, lastSelectionMissed = true)
            return
        }
        val found = state.found + match.word
        val done = found.size == state.clues.size
        _uiState.value = state.copy(
            found = found,
            foundCells = state.foundCells + match.cells(),
            start = null,
            lastSelectionMissed = false
        )
        viewModelScope.launch {
            gamificationRepository.awardFlashcardReviewXp()
            if (done) finish()
        }
    }

    /** Ends the puzzle early; progress so far still counts. */
    fun giveUp() {
        viewModelScope.launch { finish() }
    }

    private suspend fun finish() {
        val state = _uiState.value
        gameHighScoreDao.submitScore(GameId.WORD_PUZZLE, state.score, System.currentTimeMillis())
        _uiState.value = state.copy(
            isComplete = true,
            start = null,
            bestScore = gameHighScoreDao.get(GameId.WORD_PUZZLE)?.bestScore
        )
    }

    private companion object {
        const val GRID_SIZE = 9
        const val WORDS_PER_PUZZLE = 5
        const val MIN_WORDS = 3
    }
}
