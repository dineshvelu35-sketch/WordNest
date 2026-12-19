package com.wordnest.dailyvocabulary.ui.screens.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.repository.VocabularyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class CategoryWordsViewModel(
    val category: String,
    vocabularyRepository: VocabularyRepository
) : ViewModel() {

    private val _words = MutableStateFlow<List<WordEntity>>(emptyList())
    val words: StateFlow<List<WordEntity>> = _words.asStateFlow()

    private val _total = MutableStateFlow(0)
    val total: StateFlow<Int> = _total.asStateFlow()

    init {
        vocabularyRepository.observeByCategory(category)
            .onEach { _words.value = it }
            .launchIn(viewModelScope)
        viewModelScope.launch { _total.value = vocabularyRepository.countInCategory(category) }
    }
}
