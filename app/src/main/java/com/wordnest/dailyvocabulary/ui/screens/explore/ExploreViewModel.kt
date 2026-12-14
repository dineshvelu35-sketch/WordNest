package com.wordnest.dailyvocabulary.ui.screens.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.local.entity.Category
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.repository.VocabularyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ExploreUiState(
    val query: String = "",
    val results: List<WordEntity> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val categories: List<String> = Category.ALL,
    val isSearching: Boolean = false
)

class ExploreViewModel(
    private val vocabularyRepository: VocabularyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExploreUiState())
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    private var searchJob: kotlinx.coroutines.Job? = null

    fun onQueryChanged(query: String) {
        _uiState.value = _uiState.value.copy(query = query, isSearching = query.isNotBlank())
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(results = emptyList(), isSearching = false)
            return
        }
        searchJob = viewModelScope.launch {
            kotlinx.coroutines.delay(250) // debounce so every keystroke doesn't hit the DB
            val results = vocabularyRepository.search(query)
            _uiState.value = _uiState.value.copy(results = results, isSearching = false)
        }
    }

    fun commitSearch(query: String) {
        if (query.isBlank()) return
        val updatedRecents = (listOf(query) + _uiState.value.recentSearches)
            .distinct()
            .take(5)
        _uiState.value = _uiState.value.copy(recentSearches = updatedRecents)
    }

    suspend fun randomWord(): WordEntity? = vocabularyRepository.randomWord()
}
