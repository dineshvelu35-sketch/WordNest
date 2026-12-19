package com.wordnest.dailyvocabulary.ui.screens.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.local.entity.MasteryStatus
import com.wordnest.dailyvocabulary.data.prefs.UserPreferencesRepository
import com.wordnest.dailyvocabulary.data.repository.DailyContentRepository
import com.wordnest.dailyvocabulary.data.repository.GamificationRepository
import com.wordnest.dailyvocabulary.data.repository.ProgressRepository
import com.wordnest.dailyvocabulary.data.repository.QuizRepository
import com.wordnest.dailyvocabulary.data.repository.VocabularyRepository
import com.wordnest.dailyvocabulary.ui.util.categoryLabelRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class CategoryProgress(val category: String, val labelRes: Int, val learned: Int, val total: Int)

data class ProgressUiState(
    val newCount: Int = 0,
    val learningCount: Int = 0,
    val needsRevisionCount: Int = 0,
    val familiarCount: Int = 0,
    val masteredCount: Int = 0,
    val totalLearned: Int = 0,
    val totalXp: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val quizzesCompleted: Int = 0,
    val quizAccuracyPercent: Int = 0,
    val activeDaysLast14: Set<String> = emptySet(),
    val categoryBreakdown: List<CategoryProgress> = emptyList(),
    /** Never-shown words, idioms and phrasal verbs left at the learner's level. */
    val wordsLeft: Int? = null,
    val idiomsLeft: Int = 0,
    val phrasalLeft: Int = 0,
    val isLoading: Boolean = true
) {
    val totalWordsTracked: Int get() =
        newCount + learningCount + needsRevisionCount + familiarCount + masteredCount
}

class ProgressViewModel(
    private val vocabularyRepository: VocabularyRepository,
    private val progressRepository: ProgressRepository,
    private val gamificationRepository: GamificationRepository,
    private val quizRepository: QuizRepository,
    private val dailyContentRepository: DailyContentRepository,
    private val preferences: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProgressUiState())
    val uiState: StateFlow<ProgressUiState> = _uiState.asStateFlow()

    init {
        combine(
            listOf(
                progressRepository.observeCountByStatus(MasteryStatus.NEW),
                progressRepository.observeCountByStatus(MasteryStatus.LEARNING),
                progressRepository.observeCountByStatus(MasteryStatus.NEEDS_REVISION),
                progressRepository.observeCountByStatus(MasteryStatus.FAMILIAR),
                progressRepository.observeCountByStatus(MasteryStatus.MASTERED),
                progressRepository.observeLearnedCount(),
                gamificationRepository.observeTotalXp()
            )
        ) { counts: Array<Int> ->
            counts
        }.onEach { counts ->
            _uiState.value = _uiState.value.copy(
                newCount = counts[0],
                learningCount = counts[1],
                needsRevisionCount = counts[2],
                familiarCount = counts[3],
                masteredCount = counts[4],
                totalLearned = counts[5],
                totalXp = counts[6],
                isLoading = false
            )
        }.launchIn(viewModelScope)

        quizRepository.observeAttempts()
            .onEach { attempts ->
                val totalQuestions = attempts.sumOf { it.totalQuestions }
                val totalCorrect = attempts.sumOf { it.correctCount }
                val accuracy = if (totalQuestions == 0) 0 else (totalCorrect * 100 / totalQuestions)
                _uiState.value = _uiState.value.copy(
                    quizzesCompleted = attempts.size,
                    quizAccuracyPercent = accuracy
                )
            }
            .launchIn(viewModelScope)

        refreshOneShotStats()
    }

    /** Streak and category breakdown aren't reactive — they're recomputed on
     *  open and whenever the screen is revisited, same pattern as HomeViewModel. */
    fun refreshOneShotStats() {
        viewModelScope.launch {
            val level = preferences.settings.first().englishLevel
            val wordsLeft = dailyContentRepository.wordsLeft(level)
            val (idiomsLeft, phrasalLeft) = dailyContentRepository.phrasesLeft(level)
            _uiState.value = _uiState.value.copy(wordsLeft = wordsLeft, idiomsLeft = idiomsLeft, phrasalLeft = phrasalLeft)
            val streak = gamificationRepository.currentAndLongestStreak()
            val activity = gamificationRepository.observeAllActivity().first()
            val activeDays = activity.filter { it.wordsLearned > 0 || it.wordsReviewed > 0 }
                .map { it.dateIso }
                .toSet()

            val totals = vocabularyRepository.countsByCategory()
            val allProgress = progressRepository.observeAllProgress().first()
            val learnedIds = allProgress.filter { it.isLearned }.map { it.wordId }
            val learnedByCategory = vocabularyRepository.getByIds(learnedIds).groupingBy { it.category }.eachCount()
            val breakdown = totals
                .map { c ->
                    CategoryProgress(
                        category = c.category,
                        labelRes = categoryLabelRes(c.category),
                        learned = learnedByCategory[c.category] ?: 0,
                        total = c.total
                    )
                }
                .sortedByDescending { it.learned * 100000 + it.total }

            _uiState.value = _uiState.value.copy(
                currentStreak = streak.current,
                longestStreak = streak.longest,
                activeDaysLast14 = activeDays,
                categoryBreakdown = breakdown
            )
        }
    }
}
