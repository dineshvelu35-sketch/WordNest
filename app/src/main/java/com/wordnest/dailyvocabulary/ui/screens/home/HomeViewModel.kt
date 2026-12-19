package com.wordnest.dailyvocabulary.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.local.dao.BookmarkDao
import com.wordnest.dailyvocabulary.data.local.entity.BookmarkEntity
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.prefs.EnglishLevel
import com.wordnest.dailyvocabulary.data.prefs.UserPreferencesRepository
import com.wordnest.dailyvocabulary.data.repository.DailyContentRepository
import com.wordnest.dailyvocabulary.data.repository.GamificationRepository
import com.wordnest.dailyvocabulary.data.repository.ProgressRepository
import com.wordnest.dailyvocabulary.data.repository.QuizRepository
import com.wordnest.dailyvocabulary.tts.PronunciationPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeUiState(
    val date: LocalDate = LocalDate.now(),
    val todayWords: List<WordEntity> = emptyList(),
    val idiomOfDay: WordEntity? = null,
    val phrasalVerbOfDay: WordEntity? = null,
    /** How many of today's words are revision words (all new words of the level were shown). */
    val reviewCount: Int = 0,
    val level: EnglishLevel = EnglishLevel.BEGINNER,
    val reviewNoteClosed: Boolean = false,
    val languageCode: String = "en",
    val currentStreak: Int = 0,
    val totalXp: Int = 0,
    val dailyGoalWords: Int = 5,
    val wordsLearnedToday: Int = 0,
    val wordsDueForRevision: Int = 0,
    val quizDoneToday: Pair<Int, Int>? = null,
    val savedIds: Set<Int> = emptySet(),
    val learnedIds: Set<Int> = emptySet(),
    val isLoading: Boolean = true
)

class HomeViewModel(
    private val dailyContentRepository: DailyContentRepository,
    private val progressRepository: ProgressRepository,
    private val gamificationRepository: GamificationRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val quizRepository: QuizRepository,
    private val bookmarkDao: BookmarkDao,
    private val pronunciationPlayer: PronunciationPlayer
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        combine(
            preferencesRepository.settings,
            gamificationRepository.observeAllActivity(),
            gamificationRepository.observeTotalXp(),
            quizRepository.observeAttempts()
        ) { settings, activity, totalXp, attempts ->
            val todayIso = LocalDate.now().toString()
            val today = activity.firstOrNull { it.dateIso == todayIso }
            val quiz = attempts.filter { it.dateIso == todayIso }.maxByOrNull { it.completedAt }
            _uiState.value.copy(
                languageCode = settings.languageCode,
                dailyGoalWords = settings.dailyGoal.wordsPerDay,
                wordsLearnedToday = today?.wordsLearned ?: 0,
                totalXp = totalXp,
                quizDoneToday = quiz?.let { it.correctCount to it.totalQuestions }
            )
        }.onEach { _uiState.value = it }.launchIn(viewModelScope)

        // On the very first launch the idiom pool loads a moment after Home opens.
        dailyContentRepository.phrasesReady
            .onEach { ready -> if (ready) refresh() }
            .launchIn(viewModelScope)

        // Changing the daily goal (3, 5 or 10 words) updates today's words straight away.
        preferencesRepository.settings
            .onEach { refresh() }
            .launchIn(viewModelScope)
    }

    /** Also called when the screen comes back to the front, in case the date rolled over. */
    fun refresh() {
        viewModelScope.launch {
            val content = dailyContentRepository.today()
            val ids = content.words.map { it.id } + listOfNotNull(content.idiom?.id, content.phrasal?.id)
            val saved = ids.filter { bookmarkDao.get(it) != null }.toSet()
            val learned = ids.filter { progressRepository.progressFor(it)?.isLearned == true }.toSet()
            _uiState.value = _uiState.value.copy(
                date = content.date,
                todayWords = content.words,
                idiomOfDay = content.idiom,
                phrasalVerbOfDay = content.phrasal,
                reviewCount = content.reviewCount,
                level = content.level,
                currentStreak = gamificationRepository.currentAndLongestStreak().current,
                wordsDueForRevision = progressRepository.countDue(),
                savedIds = saved,
                learnedIds = learned,
                isLoading = false
            )
        }
    }

    fun dismissReviewNote() {
        _uiState.value = _uiState.value.copy(reviewNoteClosed = true)
    }

    fun speak(word: WordEntity) = pronunciationPlayer.speak(word.word)

    fun toggleSave(word: WordEntity) {
        viewModelScope.launch {
            val saved = word.id in _uiState.value.savedIds
            if (saved) bookmarkDao.deleteByWordId(word.id)
            else bookmarkDao.upsert(BookmarkEntity(wordId = word.id, addedAt = System.currentTimeMillis()))
            _uiState.value = _uiState.value.copy(
                savedIds = if (saved) _uiState.value.savedIds - word.id else _uiState.value.savedIds + word.id
            )
        }
    }

    fun markLearned(word: WordEntity) {
        viewModelScope.launch {
            val wasFirstTime = progressRepository.markLearned(word.id)
            if (wasFirstTime) {
                gamificationRepository.awardNewWordXp()
                gamificationRepository.evaluateDailyGoalBonus(_uiState.value.dailyGoalWords)
                gamificationRepository.evaluateWeeklyChallengeBonus(_uiState.value.dailyGoalWords)
                gamificationRepository.evaluateBadges()
            }
            _uiState.value = _uiState.value.copy(
                learnedIds = _uiState.value.learnedIds + word.id,
                currentStreak = gamificationRepository.currentAndLongestStreak().current
            )
        }
    }

    override fun onCleared() {
        pronunciationPlayer.stop()
    }
}
