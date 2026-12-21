package com.wordnest.dailyvocabulary.ui.screens.flashcards

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.local.dao.BookmarkDao
import com.wordnest.dailyvocabulary.data.local.dao.FlashcardCollectionDao
import com.wordnest.dailyvocabulary.data.local.entity.BookmarkEntity
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.prefs.UserPreferencesRepository
import com.wordnest.dailyvocabulary.data.repository.DailyContentRepository
import com.wordnest.dailyvocabulary.data.repository.GamificationRepository
import com.wordnest.dailyvocabulary.data.repository.ProgressRepository
import com.wordnest.dailyvocabulary.data.repository.VocabularyRepository
import com.wordnest.dailyvocabulary.tts.PronunciationPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class FlashcardMode { NEW_WORDS, REVISION, COLLECTION }

data class FlashcardsUiState(
    val mode: FlashcardMode = FlashcardMode.NEW_WORDS,
    val deck: List<WordEntity> = emptyList(),
    val currentIndex: Int = 0,
    val isFlipped: Boolean = false,
    val languageCode: String = "en",
    val knewCount: Int = 0,
    val newCount: Int = 0,
    val isLoading: Boolean = true,
    val isSessionComplete: Boolean = false
) {
    val currentCard: WordEntity? get() = deck.getOrNull(currentIndex)
}

/**
 * Flashcards, simplified to two clear answers.
 *
 * New words (default): ten intermediate or advanced words the learner has never seen in the app.
 * Every card shown is recorded, so it never comes back as a "new" card or a daily word, and the
 * next deck is always fresh. "I knew it" marks the word learned; "New to me" saves it to My Words
 * and schedules it for revision.
 *
 * Revision: words due by the spaced-repetition schedule, answered Remembered or Forgot.
 *
 * (The old Again / Hard / Good / Easy buttons were replaced: four grades confused people and did
 * not visibly change anything on screen.)
 */
class FlashcardsViewModel(
    private val collectionId: Long?,
    savedState: SavedStateHandle,
    private val vocabularyRepository: VocabularyRepository,
    private val dailyContentRepository: DailyContentRepository,
    private val progressRepository: ProgressRepository,
    private val gamificationRepository: GamificationRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val flashcardCollectionDao: FlashcardCollectionDao,
    private val bookmarkDao: BookmarkDao,
    private val pronunciationPlayer: PronunciationPlayer
) : ViewModel() {

    private val mode = when {
        collectionId != null -> FlashcardMode.COLLECTION
        savedState.get<String>("mode") == "revision" -> FlashcardMode.REVISION
        else -> FlashcardMode.NEW_WORDS
    }

    private val _uiState = MutableStateFlow(FlashcardsUiState(mode = mode))
    val uiState: StateFlow<FlashcardsUiState> = _uiState.asStateFlow()

    init {
        loadDeck()
    }

    fun loadDeck() {
        viewModelScope.launch {
            _uiState.value = FlashcardsUiState(mode = mode)
            val settings = preferencesRepository.settings.first()
            val languageCode = settings.languageCode
            val slug = VocabularyRepository.slugFor(settings.englishLevel)
            val deck = when (mode) {
                FlashcardMode.COLLECTION -> flashcardCollectionDao.observeWordsInCollection(collectionId!!).first()
                // Revision cards stay within the chosen level, like every other deck.
                FlashcardMode.REVISION -> vocabularyRepository.getByIds(progressRepository.dueForRevision(limit = 80).map { it.wordId })
                    .filter { it.difficulty == slug }.take(20)
                FlashcardMode.NEW_WORDS -> dailyContentRepository.newFlashcardWords(DECK_SIZE)
            }
            _uiState.value = _uiState.value.copy(
                deck = deck,
                languageCode = languageCode,
                isLoading = false,
                isSessionComplete = deck.isEmpty()
            )
        }
    }

    fun flip() {
        val state = _uiState.value
        val card = state.currentCard ?: return
        _uiState.value = state.copy(isFlipped = !state.isFlipped)
        // Seeing the meaning counts as having been shown this word.
        if (mode == FlashcardMode.NEW_WORDS && !state.isFlipped) {
            viewModelScope.launch { dailyContentRepository.markWordsSeen(listOf(card.id)) }
        }
    }

    fun speak() {
        _uiState.value.currentCard?.let { pronunciationPlayer.speak(it.word) }
    }

    /** "I knew it" / "Remembered". */
    fun knewIt() = answer(knew = true)

    /** "New to me" / "Forgot". */
    fun newToMe() = answer(knew = false)

    private fun answer(knew: Boolean) {
        val card = _uiState.value.currentCard ?: return
        viewModelScope.launch {
            if (mode == FlashcardMode.NEW_WORDS) dailyContentRepository.markWordsSeen(listOf(card.id))
            if (knew) {
                if (mode == FlashcardMode.NEW_WORDS) {
                    if (progressRepository.markLearned(card.id)) gamificationRepository.awardNewWordXp()
                } else {
                    progressRepository.answerCorrect(card.id)
                }
            } else {
                progressRepository.answerIncorrect(card.id)
                if (mode == FlashcardMode.NEW_WORDS && bookmarkDao.get(card.id) == null) {
                    bookmarkDao.upsert(BookmarkEntity(wordId = card.id, addedAt = System.currentTimeMillis()))
                }
            }
            gamificationRepository.awardFlashcardReviewXp()
            val state = _uiState.value
            val next = state.currentIndex + 1
            _uiState.value = state.copy(
                currentIndex = next,
                isFlipped = false,
                knewCount = state.knewCount + if (knew) 1 else 0,
                newCount = state.newCount + if (knew) 0 else 1,
                isSessionComplete = next >= state.deck.size
            )
            if (next >= state.deck.size) gamificationRepository.evaluateBadges()
        }
    }

    override fun onCleared() {
        pronunciationPlayer.stop()
    }

    private companion object {
        const val DECK_SIZE = 10
    }
}
