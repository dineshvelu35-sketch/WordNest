package com.wordnest.dailyvocabulary.ui.screens.games.wordmatch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.local.dao.GameHighScoreDao
import com.wordnest.dailyvocabulary.data.local.entity.GameId
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.repository.GamificationRepository
import com.wordnest.dailyvocabulary.data.repository.VocabularyRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val PAIR_COUNT = 6
private const val POINTS_PER_MATCH = 20
private const val PENALTY_PER_WRONG_ATTEMPT = 5

data class WordMatchUiState(
    val words: List<WordEntity> = emptyList(), // left column order
    val meanings: List<WordEntity> = emptyList(), // right column order (shuffled separately)
    val selectedWordId: Int? = null,
    val selectedMeaningId: Int? = null,
    val mismatchPair: Pair<Int, Int>? = null,
    val matchedIds: Set<Int> = emptySet(),
    val wrongAttempts: Int = 0,
    val bestScore: Int? = null,
    val isLoading: Boolean = true,
    val isComplete: Boolean = false
)

class WordMatchViewModel(
    private val vocabularyRepository: VocabularyRepository,
    private val gameHighScoreDao: GameHighScoreDao,
    private val gamificationRepository: GamificationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WordMatchUiState())
    val uiState: StateFlow<WordMatchUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val bestScore = gameHighScoreDao.get(GameId.WORD_MATCH)?.bestScore
            val pairs = vocabularyRepository.mixedSample().shuffled().take(PAIR_COUNT)
            _uiState.value = _uiState.value.copy(
                words = pairs.shuffled(),
                meanings = pairs.shuffled(),
                bestScore = bestScore,
                isLoading = false,
                isComplete = pairs.isEmpty()
            )
        }
    }

    fun selectWord(wordId: Int) {
        if (wordId in _uiState.value.matchedIds || _uiState.value.mismatchPair != null) return
        _uiState.value = _uiState.value.copy(selectedWordId = wordId)
        evaluateIfReady()
    }

    fun selectMeaning(wordId: Int) {
        if (wordId in _uiState.value.matchedIds || _uiState.value.mismatchPair != null) return
        _uiState.value = _uiState.value.copy(selectedMeaningId = wordId)
        evaluateIfReady()
    }

    private fun evaluateIfReady() {
        val state = _uiState.value
        val left = state.selectedWordId ?: return
        val right = state.selectedMeaningId ?: return

        if (left == right) {
            val matched = state.matchedIds + left
            _uiState.value = state.copy(
                matchedIds = matched,
                selectedWordId = null,
                selectedMeaningId = null,
                isComplete = matched.size == state.words.size
            )
            viewModelScope.launch { gamificationRepository.awardFlashcardReviewXp() }
            if (matched.size == state.words.size) {
                viewModelScope.launch { finishGame() }
            }
        } else {
            _uiState.value = state.copy(
                mismatchPair = left to right,
                wrongAttempts = state.wrongAttempts + 1
            )
            viewModelScope.launch {
                delay(500)
                _uiState.value = _uiState.value.copy(
                    mismatchPair = null,
                    selectedWordId = null,
                    selectedMeaningId = null
                )
            }
        }
    }

    private suspend fun finishGame() {
        val state = _uiState.value
        val score = (state.matchedIds.size * POINTS_PER_MATCH -
            state.wrongAttempts * PENALTY_PER_WRONG_ATTEMPT).coerceAtLeast(0)
        gameHighScoreDao.submitScore(GameId.WORD_MATCH, score, System.currentTimeMillis())
    }
}
