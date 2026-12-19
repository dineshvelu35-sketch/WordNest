package com.wordnest.dailyvocabulary.ui.screens.games.wordscramble

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.local.dao.GameHighScoreDao
import com.wordnest.dailyvocabulary.data.local.entity.GameId
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.repository.GamificationRepository
import com.wordnest.dailyvocabulary.data.repository.VocabularyRepository
import com.wordnest.dailyvocabulary.domain.gamification.XpRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val ROUND_COUNT = 8

data class WordScrambleUiState(
    val rounds: List<WordEntity> = emptyList(),
    val roundIndex: Int = 0,
    val scrambledLetters: List<Char> = emptyList(),
    val usedLetterIndices: Set<Int> = emptySet(),
    val guess: String = "",
    val feedback: RoundFeedback = RoundFeedback.NONE,
    val correctCount: Int = 0,
    val bestScore: Int? = null,
    val isLoading: Boolean = true,
    val isComplete: Boolean = false
) {
    val currentWord: WordEntity? get() = rounds.getOrNull(roundIndex)
}

enum class RoundFeedback { NONE, CORRECT, INCORRECT }

class WordScrambleViewModel(
    private val vocabularyRepository: VocabularyRepository,
    private val gameHighScoreDao: GameHighScoreDao,
    private val gamificationRepository: GamificationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WordScrambleUiState())
    val uiState: StateFlow<WordScrambleUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val bestScore = gameHighScoreDao.get(GameId.WORD_SCRAMBLE)?.bestScore
            val pool = vocabularyRepository.mixedSample()
                .filter { it.word.none(Char::isWhitespace) && it.word.length in 4..12 }
                .shuffled()
                .take(ROUND_COUNT)
            _uiState.value = _uiState.value.copy(
                rounds = pool,
                bestScore = bestScore,
                isLoading = false,
                isComplete = pool.isEmpty()
            )
            startRound(0)
        }
    }

    private fun startRound(index: Int) {
        val word = _uiState.value.rounds.getOrNull(index) ?: return
        var scrambled: List<Char>
        do {
            scrambled = word.word.lowercase().toList().shuffled()
        } while (scrambled.joinToString("") == word.word.lowercase())

        _uiState.value = _uiState.value.copy(
            roundIndex = index,
            scrambledLetters = scrambled,
            usedLetterIndices = emptySet(),
            guess = "",
            feedback = RoundFeedback.NONE
        )
    }

    fun tapLetter(letterIndex: Int) {
        val state = _uiState.value
        if (letterIndex in state.usedLetterIndices) return
        _uiState.value = state.copy(
            guess = state.guess + state.scrambledLetters[letterIndex],
            usedLetterIndices = state.usedLetterIndices + letterIndex
        )
    }

    fun removeLastLetter() {
        val state = _uiState.value
        if (state.guess.isEmpty()) return
        val lastUsed = state.usedLetterIndices.maxOrNull() ?: return
        _uiState.value = state.copy(
            guess = state.guess.dropLast(1),
            usedLetterIndices = state.usedLetterIndices - lastUsed
        )
    }

    fun clearGuess() {
        _uiState.value = _uiState.value.copy(guess = "", usedLetterIndices = emptySet())
    }

    fun checkAnswer() {
        val state = _uiState.value
        val word = state.currentWord ?: return
        val isCorrect = state.guess.equals(word.word, ignoreCase = true)

        if (!isCorrect) {
            _uiState.value = state.copy(feedback = RoundFeedback.INCORRECT)
            return
        }

        _uiState.value = state.copy(feedback = RoundFeedback.CORRECT, correctCount = state.correctCount + 1)
        viewModelScope.launch { gamificationRepository.awardFlashcardReviewXp() } // small per-round XP, same rate as a flashcard review

        viewModelScope.launch {
            kotlinx.coroutines.delay(600) // let the correct-answer flash show before advancing
            val nextIndex = state.roundIndex + 1
            if (nextIndex >= state.rounds.size) {
                finishGame()
            } else {
                startRound(nextIndex)
            }
        }
    }

    private suspend fun finishGame() {
        val finalScore = _uiState.value.correctCount * XpRules.FLASHCARD_REVIEW_XP
        gameHighScoreDao.submitScore(GameId.WORD_SCRAMBLE, finalScore, System.currentTimeMillis())
        _uiState.value = _uiState.value.copy(isComplete = true)
    }
}
