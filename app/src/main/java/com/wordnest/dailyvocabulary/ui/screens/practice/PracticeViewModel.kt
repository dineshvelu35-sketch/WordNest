package com.wordnest.dailyvocabulary.ui.screens.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.repository.ProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PracticeViewModel(private val progressRepository: ProgressRepository) : ViewModel() {
    private val _wordsDue = MutableStateFlow(0)
    val wordsDue: StateFlow<Int> = _wordsDue.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { _wordsDue.value = progressRepository.countDue() }
    }
}
