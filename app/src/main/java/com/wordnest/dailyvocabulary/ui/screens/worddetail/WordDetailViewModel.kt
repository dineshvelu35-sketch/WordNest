package com.wordnest.dailyvocabulary.ui.screens.worddetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.local.dao.BookmarkDao
import com.wordnest.dailyvocabulary.data.local.entity.BookmarkEntity
import com.wordnest.dailyvocabulary.data.local.entity.MasteryStatus
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.prefs.UserPreferencesRepository
import com.wordnest.dailyvocabulary.data.repository.GamificationRepository
import com.wordnest.dailyvocabulary.data.repository.ProgressRepository
import com.wordnest.dailyvocabulary.data.repository.VocabularyRepository
import com.wordnest.dailyvocabulary.tts.PronunciationPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class WordDetailUiState(
    val word: WordEntity? = null,
    val languageCode: String = "en",
    val isBookmarked: Boolean = false,
    val masteryStatus: String = MasteryStatus.NEW,
    val isLoading: Boolean = true
)

class WordDetailViewModel(
    private val wordId: Int,
    private val vocabularyRepository: VocabularyRepository,
    private val progressRepository: ProgressRepository,
    private val gamificationRepository: GamificationRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val bookmarkDao: BookmarkDao,
    val pronunciationPlayer: PronunciationPlayer
) : ViewModel() {

    private val _uiState = MutableStateFlow(WordDetailUiState())
    val uiState: StateFlow<WordDetailUiState> = _uiState.asStateFlow()

    init {
        combine(
            vocabularyRepository.observeById(wordId),
            bookmarkDao.observeIsBookmarked(wordId),
            preferencesRepository.settings
        ) { word, bookmarked, settings ->
            Triple(word, bookmarked, settings.languageCode)
        }.onEach { (word, bookmarked, languageCode) ->
            _uiState.value = _uiState.value.copy(
                word = word,
                isBookmarked = bookmarked,
                languageCode = languageCode,
                isLoading = false
            )
        }.launchIn(viewModelScope)

        refreshMasteryStatus()
    }

    private fun refreshMasteryStatus() {
        viewModelScope.launch {
            val progress = progressRepository.progressFor(wordId)
            _uiState.value = _uiState.value.copy(masteryStatus = progress?.status ?: MasteryStatus.NEW)
        }
    }

    fun speakWord() {
        _uiState.value.word?.let { pronunciationPlayer.speak(it.word) }
    }

    fun toggleBookmark() {
        viewModelScope.launch {
            if (_uiState.value.isBookmarked) {
                bookmarkDao.deleteByWordId(wordId)
            } else {
                bookmarkDao.upsert(BookmarkEntity(wordId = wordId, addedAt = System.currentTimeMillis()))
            }
        }
    }

    fun markAsLearned() {
        viewModelScope.launch {
            val goal = preferencesRepository.settings.first().dailyGoal.wordsPerDay
            val wasFirstTime = progressRepository.markLearned(wordId)
            if (wasFirstTime) {
                gamificationRepository.awardNewWordXp()
                gamificationRepository.evaluateDailyGoalBonus(goal)
                gamificationRepository.evaluateWeeklyChallengeBonus(goal)
                gamificationRepository.evaluateBadges()
            }
            refreshMasteryStatus()
        }
    }

    override fun onCleared() {
        pronunciationPlayer.stop()
    }
}
