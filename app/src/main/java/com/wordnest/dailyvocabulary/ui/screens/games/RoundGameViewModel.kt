package com.wordnest.dailyvocabulary.ui.screens.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.local.dao.GameHighScoreDao
import com.wordnest.dailyvocabulary.data.local.entity.GameId
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.repository.GamificationRepository
import com.wordnest.dailyvocabulary.data.repository.VocabularyRepository
import com.wordnest.dailyvocabulary.domain.games.GameRound
import com.wordnest.dailyvocabulary.domain.games.GameRoundFactory
import com.wordnest.dailyvocabulary.domain.games.GameWord
import com.wordnest.dailyvocabulary.domain.gamification.XpRules
import com.wordnest.dailyvocabulary.tts.PronunciationPlayer
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class AnswerFeedback { NONE, CORRECT, INCORRECT, REVEALED }

data class RoundGameUiState(
    val gameId: String,
    val rounds: List<GameRound> = emptyList(),
    val index: Int = 0,
    val input: String = "",
    val selectedIndex: Int = -1,
    val feedback: AnswerFeedback = AnswerFeedback.NONE,
    val correctCount: Int = 0,
    val secondsLeft: Int = 0,
    val bestScore: Int? = null,
    val isLoading: Boolean = true,
    val isComplete: Boolean = false,
    val notEnoughWords: Boolean = false
) {
    val current: GameRound? get() = rounds.getOrNull(index)
    val score: Int get() = correctCount * XpRules.FLASHCARD_REVIEW_XP
    val isTimed: Boolean get() = gameId == GameId.RAPID_FIRE
}

/**
 * Drives the six round-based games: Guess the Word, Missing Letters, Synonym Challenge,
 * Antonym Battle, Spelling Bee and Rapid Fire. Round construction is pure and unit-tested
 * in [GameRoundFactory]; this class only handles state, timing and persistence.
 */
class RoundGameViewModel(
    private val gameId: String,
    private val vocabularyRepository: VocabularyRepository,
    private val gameHighScoreDao: GameHighScoreDao,
    private val gamificationRepository: GamificationRepository,
    private val pronunciationPlayer: PronunciationPlayer,
    private val preferencesRepository: com.wordnest.dailyvocabulary.data.prefs.UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoundGameUiState(gameId))
    val uiState: StateFlow<RoundGameUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var advanceJob: Job? = null

    init {
        load()
    }

    /** Builds a fresh set of rounds (also used by "Play again"). */
    fun load() {
        timerJob?.cancel()
        advanceJob?.cancel()
        _uiState.value = RoundGameUiState(gameId)
        viewModelScope.launch {
            val best = gameHighScoreDao.get(gameId)?.bestScore
            val level = preferencesRepository.settings.first().englishLevel
            val random = Random.Default
            val rounds = when (gameId) {
                GameId.GUESS_THE_WORD -> simple(level).let { w -> GameRoundFactory.build(w, ROUNDS, random) { x, _ -> GameRoundFactory.guessTheWord(x) } }
                GameId.MISSING_LETTERS -> simple(level).let { w -> GameRoundFactory.build(w, ROUNDS, random) { x, _ -> GameRoundFactory.missingLetters(x, random) } }
                GameId.SPELLING_BEE -> simple(level).let { w -> GameRoundFactory.build(w, ROUNDS, random) { x, _ -> GameRoundFactory.spellingBee(x) } }
                GameId.SYNONYM_CHALLENGE -> vocabularyRepository.gameWordsWithSynonyms(level).map { it.toGameWord() }
                    .let { w -> GameRoundFactory.build(w, ROUNDS, random) { x, pool -> GameRoundFactory.synonymRound(x, pool, random) } }
                GameId.ANTONYM_BATTLE -> vocabularyRepository.gameWordsWithAntonyms(level).map { it.toGameWord() }
                    .let { w -> GameRoundFactory.build(w, ROUNDS, random) { x, pool -> GameRoundFactory.antonymRound(x, pool, random) } }
                GameId.RAPID_FIRE -> vocabularyRepository.gameWords(level).map { it.toGameWord() }
                    .let { w -> GameRoundFactory.build(w, RAPID_FIRE_MAX_ROUNDS, random) { x, pool -> GameRoundFactory.rapidFire(x, pool, random) } }
                GameId.FILL_BLANK -> vocabularyRepository.gameWordsWithExample(level).map { it.toGameWord() }
                    .let { w -> GameRoundFactory.build(w, ROUNDS, random) { x, pool -> GameRoundFactory.fillBlank(x, pool, random) } }
                GameId.TRUE_FALSE -> vocabularyRepository.gameWords(level, 120).map { it.toGameWord() }
                    .let { w -> GameRoundFactory.build(w, ROUNDS, random) { x, pool -> GameRoundFactory.trueFalse(x, pool, random) } }
                GameId.IDIOM_MEANING -> vocabularyRepository.sampleIdioms(level, 120).map { it.toGameWord() }
                    .let { w -> GameRoundFactory.build(w, ROUNDS, random) { x, pool -> GameRoundFactory.idiomMeaning(x, pool, random) } }
                GameId.PHRASAL_PARTICLE -> vocabularyRepository.samplePhrasal(level, 160).map { it.toGameWord() }
                    .let { w -> GameRoundFactory.build(w, ROUNDS, random) { x, _ -> GameRoundFactory.phrasalParticle(x, random) } }
                GameId.ODD_ONE_OUT -> vocabularyRepository.gameWordsWithSynonyms(level, 260).map { it.toGameWord() }
                    .let { w -> GameRoundFactory.build(w, ROUNDS, random) { x, pool -> GameRoundFactory.oddOneOut(x, pool, random) } }
                GameId.DEFINITION_DUEL -> vocabularyRepository.gameWords(level, 160).map { it.toGameWord() }
                    .filter { !it.word.contains(' ') }
                    .let { w -> GameRoundFactory.build(w, ROUNDS, random) { x, pool -> GameRoundFactory.definitionDuel(x, pool, random) } }
                else -> emptyList()
            }
            val minimum = if (gameId == GameId.RAPID_FIRE) 4 else 3
            _uiState.value = _uiState.value.copy(
                rounds = rounds,
                bestScore = best,
                isLoading = false,
                notEnoughWords = rounds.size < minimum,
                secondsLeft = if (gameId == GameId.RAPID_FIRE) RAPID_FIRE_SECONDS else 0
            )
            if (rounds.size >= minimum && gameId == GameId.RAPID_FIRE) startTimer()
        }
    }

    private suspend fun simple(level: com.wordnest.dailyvocabulary.data.prefs.EnglishLevel) =
        vocabularyRepository.gameWords(level, 200).map { it.toGameWord() }.filter { it.isSimpleWord }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_uiState.value.secondsLeft > 0 && !_uiState.value.isComplete) {
                delay(1000)
                _uiState.value = _uiState.value.copy(secondsLeft = _uiState.value.secondsLeft - 1)
            }
            if (!_uiState.value.isComplete) finishGame()
        }
    }

    fun onInputChange(text: String) {
        if (_uiState.value.feedback == AnswerFeedback.CORRECT || _uiState.value.feedback == AnswerFeedback.REVEALED) return
        _uiState.value = _uiState.value.copy(input = text.filter { it.isLetter() || it == ' ' }.take(24), feedback = AnswerFeedback.NONE)
    }

    fun speakCurrent() {
        _uiState.value.current?.let { pronunciationPlayer.speak(it.answer) }
    }

    /** Typed games: check what the player typed. */
    fun submitTyped() {
        val state = _uiState.value
        val round = state.current ?: return
        if (round.isMultipleChoice || state.feedback == AnswerFeedback.CORRECT || state.feedback == AnswerFeedback.REVEALED || state.input.isBlank()) return
        if (round.isCorrect(state.input)) {
            registerCorrect(delayMs = 700)
        } else {
            _uiState.value = state.copy(feedback = AnswerFeedback.INCORRECT)
        }
    }

    /** Typed games: give up on this round, show the answer, move on. */
    fun skipTyped() {
        val state = _uiState.value
        if (state.current == null || state.feedback == AnswerFeedback.CORRECT || state.feedback == AnswerFeedback.REVEALED) return
        _uiState.value = state.copy(feedback = AnswerFeedback.REVEALED)
        scheduleAdvance(1800)
    }

    /** Multiple-choice games: the player tapped option [optionIndex]. */
    fun chooseOption(optionIndex: Int) {
        val state = _uiState.value
        val round = state.current ?: return
        if (!round.isMultipleChoice || state.feedback != AnswerFeedback.NONE || state.isComplete) return
        _uiState.value = state.copy(selectedIndex = optionIndex)
        if (optionIndex == round.correctIndex) {
            registerCorrect(delayMs = 700)
        } else {
            _uiState.value = _uiState.value.copy(feedback = AnswerFeedback.INCORRECT)
            scheduleAdvance(1200)
        }
    }

    private fun registerCorrect(delayMs: Long) {
        _uiState.value = _uiState.value.copy(feedback = AnswerFeedback.CORRECT, correctCount = _uiState.value.correctCount + 1)
        viewModelScope.launch { gamificationRepository.awardFlashcardReviewXp() }
        scheduleAdvance(delayMs)
    }

    private fun scheduleAdvance(delayMs: Long) {
        advanceJob?.cancel()
        advanceJob = viewModelScope.launch {
            delay(delayMs)
            val state = _uiState.value
            if (state.isComplete) return@launch
            val next = state.index + 1
            if (next >= state.rounds.size) {
                finishGame()
            } else {
                _uiState.value = state.copy(index = next, input = "", selectedIndex = -1, feedback = AnswerFeedback.NONE)
            }
        }
    }

    private suspend fun finishGame() {
        timerJob?.cancel()
        advanceJob?.cancel()
        val state = _uiState.value
        gameHighScoreDao.submitScore(gameId, state.score, System.currentTimeMillis())
        val best = gameHighScoreDao.get(gameId)?.bestScore
        _uiState.value = _uiState.value.copy(isComplete = true, bestScore = best)
    }

    override fun onCleared() {
        pronunciationPlayer.stop()
        super.onCleared()
    }

    private companion object {
        const val ROUNDS = 8
        const val RAPID_FIRE_SECONDS = 60
        const val RAPID_FIRE_MAX_ROUNDS = 100
    }
}

internal fun WordEntity.toGameWord(): GameWord = GameWord(
    id = id,
    word = word,
    meaning = meaningEnglish,
    synonyms = synonymList,
    antonyms = antonymList,
    example = exampleSimple
)
