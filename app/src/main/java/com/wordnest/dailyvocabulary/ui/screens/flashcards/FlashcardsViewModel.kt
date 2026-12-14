package com.wordnest.dailyvocabulary.ui.screens.flashcards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.local.dao.FlashcardCollectionDao
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.prefs.UserPreferencesRepository
import com.wordnest.dailyvocabulary.data.repository.GamificationRepository
import com.wordnest.dailyvocabulary.data.repository.ProgressRepository
import com.wordnest.dailyvocabulary.data.repository.VocabularyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** The four Anki-style responses from section 10 of the master spec. */
enum class FlashcardRating { AGAIN, HARD, GOOD, EASY }

data class FlashcardsUiState(
    val deck: List<WordEntity> = emptyList(),
    val currentIndex: Int = 0,
    val isFlipped: Boolean = false,
    val languageCode: String = "en",
    val sessionReviewed: Int = 0,
    val isLoading: Boolean = true,
    val isSessionComplete: Boolean = false
) {
    val currentCard: WordEntity? get() = deck.getOrNull(currentIndex)
}

class FlashcardsViewModel(
    private val collectionId: Long?,
    private val vocabularyRepository: VocabularyRepository,
    private val progressRepository: ProgressRepository,
    private val gamificationRepository: GamificationRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val flashcardCollectionDao: FlashcardCollectionDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(FlashcardsUiState())
    val uiState: StateFlow<FlashcardsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val languageCode = preferencesRepository.settings.first().languageCode
            val deck = buildDeck()
            _uiState.value = _uiState.value.copy(
                deck = deck,
                languageCode = languageCode,
                isLoading = false,
                isSessionComplete = deck.isEmpty()
            )
        }
    }

    private suspend fun buildDeck(): List<WordEntity> {
        if (collectionId != null) {
            // One-shot read of a Flow-backed query: flashcard collections are
            // small and static for the life of a single review session, so a
            // live subscription isn't needed here.
            return flashcardCollectionDao.observeWordsInCollection(collectionId).first()
        }

        // No collection chosen: build a "smart deck" — everything due for
        // revision first, topped up with not-yet-learned words so a brand
        // new install still has cards to review on day one.
        val due = progressRepository.dueForRevision(limit = 20).mapNotNull {
            vocabularyRepository.getById(it.wordId)
        }
        if (due.size >= 10) return due

        val extra = vocabularyRepository.allWords()
            .filterNot { word -> due.any { it.id == word.id } }
            .shuffled()
            .take(10 - due.size)
        return due + extra
    }

    fun flip() {
        _uiState.value = _uiState.value.copy(isFlipped = !_uiState.value.isFlipped)
    }

    fun rate(rating: FlashcardRating) {
        val card = _uiState.value.currentCard ?: return
        viewModelScope.launch {
            when (rating) {
                FlashcardRating.AGAIN -> progressRepository.answerIncorrect(card.id)
                FlashcardRating.HARD -> progressRepository.answerHard(card.id)
                FlashcardRating.GOOD -> progressRepository.answerCorrect(card.id)
                FlashcardRating.EASY -> progressRepository.answerEasy(card.id)
            }
            gamificationRepository.awardFlashcardReviewXp()
            advance()
        }
    }

    private fun advance() {
        val state = _uiState.value
        val nextIndex = state.currentIndex + 1
        _uiState.value = state.copy(
            currentIndex = nextIndex,
            isFlipped = false,
            sessionReviewed = state.sessionReviewed + 1,
            isSessionComplete = nextIndex >= state.deck.size
        )
    }
}
