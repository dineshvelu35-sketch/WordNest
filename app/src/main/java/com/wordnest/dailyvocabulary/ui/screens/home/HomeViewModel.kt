package com.wordnest.dailyvocabulary.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.prefs.UserPreferencesRepository
import com.wordnest.dailyvocabulary.data.repository.GamificationRepository
import com.wordnest.dailyvocabulary.data.repository.ProgressRepository
import com.wordnest.dailyvocabulary.data.repository.VocabularyRepository
import com.wordnest.dailyvocabulary.domain.daily.DailyPick
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeUiState(
    val wordOfDay: WordEntity? = null,
    val idiomOfDay: WordEntity? = null,
    val phrasalVerbOfDay: WordEntity? = null,
    val languageCode: String = "en",
    val currentStreak: Int = 0,
    val totalXp: Int = 0,
    val dailyGoalWords: Int = 5,
    val wordsLearnedToday: Int = 0,
    val wordsDueForRevision: Int = 0,
    val isLoading: Boolean = true
)

class HomeViewModel(
    private val vocabularyRepository: VocabularyRepository,
    private val progressRepository: ProgressRepository,
    private val gamificationRepository: GamificationRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        refreshWordOfDayAndStreak()

        combine(
            preferencesRepository.settings,
            gamificationRepository.observeAllActivity(),
            gamificationRepository.observeTotalXp()
        ) { settings, activity, totalXp ->
            val todayIso = LocalDate.now().toString()
            val today = activity.firstOrNull { it.dateIso == todayIso }
            Triple(settings.languageCode to settings.dailyGoal.wordsPerDay, today?.wordsLearned ?: 0, totalXp)
        }.onEach { (langAndGoal, wordsLearnedToday, totalXp) ->
            _uiState.value = _uiState.value.copy(
                languageCode = langAndGoal.first,
                dailyGoalWords = langAndGoal.second,
                wordsLearnedToday = wordsLearnedToday,
                totalXp = totalXp,
                isLoading = false
            )
        }.launchIn(viewModelScope)
    }

    private fun refreshWordOfDayAndStreak() {
        viewModelScope.launch {
            val word = vocabularyRepository.wordOfDay()
            val streak = gamificationRepository.currentAndLongestStreak().current
            val due = progressRepository.countDue()
            val epochDay = LocalDate.now().toEpochDay()
            _uiState.value = _uiState.value.copy(
                wordOfDay = word,
                idiomOfDay = DailyPick.pick(vocabularyRepository.idioms(), epochDay),
                phrasalVerbOfDay = DailyPick.pick(vocabularyRepository.phrasalVerbs(), epochDay),
                currentStreak = streak,
                wordsDueForRevision = due
            )
        }
    }

    /** Called when the screen returns to the foreground, in case the date
     *  rolled over or the user just finished a learning action elsewhere. */
    fun onResume() = refreshWordOfDayAndStreak()

    fun markWordOfDayLearned() {
        val wordId = _uiState.value.wordOfDay?.id ?: return
        viewModelScope.launch {
            val wasFirstTime = progressRepository.markLearned(wordId)
            if (wasFirstTime) {
                gamificationRepository.awardNewWordXp()
                gamificationRepository.evaluateDailyGoalBonus(_uiState.value.dailyGoalWords)
                gamificationRepository.evaluateWeeklyChallengeBonus(_uiState.value.dailyGoalWords)
                gamificationRepository.evaluateBadges()
            }
        }
    }
}
