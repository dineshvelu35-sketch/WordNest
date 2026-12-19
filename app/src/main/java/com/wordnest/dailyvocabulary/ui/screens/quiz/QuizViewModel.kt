package com.wordnest.dailyvocabulary.ui.screens.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.prefs.UserPreferencesRepository
import com.wordnest.dailyvocabulary.data.repository.GamificationRepository
import com.wordnest.dailyvocabulary.data.repository.ProgressRepository
import com.wordnest.dailyvocabulary.data.repository.QuizRepository
import com.wordnest.dailyvocabulary.domain.gamification.XpRules
import com.wordnest.dailyvocabulary.domain.quiz.QuizQuestion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class QuizUiState(
    val category: String? = null,
    val languageCode: String = "en",
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOptionId: String? = null,
    val isAnswerRevealed: Boolean = false,
    val correctCount: Int = 0,
    val xpEarned: Int = 0,
    val isLoading: Boolean = true,
    val isComplete: Boolean = false
) {
    val currentQuestion: QuizQuestion? get() = questions.getOrNull(currentIndex)
}

/**
 * Today's quiz (ten never-asked questions, the same ones all day) or, with [category], a quiz on
 * one Explore topic. Questions never repeat in either (see DailyContentRepository).
 */
class QuizViewModel(
    private val category: String?,
    private val quizRepository: QuizRepository,
    private val progressRepository: ProgressRepository,
    private val gamificationRepository: GamificationRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState(category = category))
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val languageCode = preferencesRepository.settings.first().languageCode
            val questions = runCatching { quizRepository.buildQuiz(languageCode, category) }.getOrDefault(emptyList())
            _uiState.value = _uiState.value.copy(
                languageCode = languageCode,
                questions = questions,
                isLoading = false,
                isComplete = questions.isEmpty()
            )
        }
    }

    fun selectOption(optionId: String) {
        val state = _uiState.value
        if (state.isAnswerRevealed) return // one answer per question
        val question = state.currentQuestion ?: return
        val isCorrect = optionId == question.correctOptionId

        _uiState.value = state.copy(
            selectedOptionId = optionId,
            isAnswerRevealed = true,
            correctCount = state.correctCount + if (isCorrect) 1 else 0,
            xpEarned = state.xpEarned + if (isCorrect) XpRules.QUIZ_CORRECT_ANSWER_XP else 0
        )

        viewModelScope.launch {
            if (isCorrect) {
                progressRepository.answerCorrect(question.wordId)
                gamificationRepository.awardQuizCorrectAnswerXp()
            } else {
                progressRepository.answerIncorrect(question.wordId)
            }
        }
    }

    fun nextQuestion() {
        val state = _uiState.value
        if (!state.isAnswerRevealed) return
        val nextIndex = state.currentIndex + 1
        if (nextIndex >= state.questions.size) {
            finishQuiz()
            return
        }
        _uiState.value = state.copy(
            currentIndex = nextIndex,
            selectedOptionId = null,
            isAnswerRevealed = false
        )
    }

    private fun finishQuiz() {
        val state = _uiState.value
        viewModelScope.launch {
            quizRepository.recordAttempt(
                totalQuestions = state.questions.size,
                correctCount = state.correctCount,
                xpEarned = state.xpEarned,
                isTimedMode = false
            )
            gamificationRepository.recordQuizCompleted()
            gamificationRepository.evaluateBadges()
            _uiState.value = state.copy(isComplete = true)
        }
    }
}
