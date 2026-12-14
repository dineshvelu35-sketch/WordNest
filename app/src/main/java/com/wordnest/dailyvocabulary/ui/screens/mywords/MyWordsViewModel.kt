package com.wordnest.dailyvocabulary.ui.screens.mywords

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.data.local.dao.BookmarkDao
import com.wordnest.dailyvocabulary.data.local.dao.CustomWordDao
import com.wordnest.dailyvocabulary.data.local.dao.MistakeDao
import com.wordnest.dailyvocabulary.data.local.entity.CustomWordEntity
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

enum class MyWordsTab { BOOKMARKS, CUSTOM, MISTAKES }

data class MyWordsUiState(
    val tab: MyWordsTab = MyWordsTab.BOOKMARKS,
    val bookmarks: List<WordEntity> = emptyList(),
    val customWords: List<CustomWordEntity> = emptyList(),
    val mistakes: List<WordEntity> = emptyList()
)

class MyWordsViewModel(
    private val bookmarkDao: BookmarkDao,
    private val customWordDao: CustomWordDao,
    private val mistakeDao: MistakeDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(MyWordsUiState())
    val uiState: StateFlow<MyWordsUiState> = _uiState.asStateFlow()

    init {
        combine(
            bookmarkDao.observeBookmarkedWords(),
            customWordDao.observeAll(),
            mistakeDao.observeMistakeWords()
        ) { bookmarks, customWords, mistakes ->
            Triple(bookmarks, customWords, mistakes)
        }.onEach { (bookmarks, customWords, mistakes) ->
            _uiState.value = _uiState.value.copy(
                bookmarks = bookmarks,
                customWords = customWords,
                mistakes = mistakes
            )
        }.launchIn(viewModelScope)
    }

    fun selectTab(tab: MyWordsTab) {
        _uiState.value = _uiState.value.copy(tab = tab)
    }

    fun addCustomWord(word: String, meaning: String, note: String?) {
        if (word.isBlank() || meaning.isBlank()) return
        viewModelScope.launch {
            customWordDao.insert(
                CustomWordEntity(
                    word = word.trim(),
                    meaningEnglish = meaning.trim(),
                    note = note?.trim()?.takeIf { it.isNotEmpty() },
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteCustomWord(entry: CustomWordEntity) {
        viewModelScope.launch { customWordDao.delete(entry) }
    }

    /** Builds notebook content as CSV text (section 16: "Export as CSV"). The
     *  caller (screen) is responsible for writing this to a shareable file via
     *  the FileProvider already declared in the manifest — this class stays
     *  Android-framework-free so it's easy to reason about without a device. */
    fun buildCsvExport(): String {
        val state = _uiState.value
        val builder = StringBuilder("type,word,meaning,note\n")
        state.bookmarks.forEach { builder.append("bookmark,${csvEscape(it.word)},${csvEscape(it.meaningEnglish)},\n") }
        state.customWords.forEach {
            builder.append("custom,${csvEscape(it.word)},${csvEscape(it.meaningEnglish)},${csvEscape(it.note.orEmpty())}\n")
        }
        state.mistakes.forEach { builder.append("mistake,${csvEscape(it.word)},${csvEscape(it.meaningEnglish)},\n") }
        return builder.toString()
    }

    private fun csvEscape(value: String): String =
        if (value.contains(',') || value.contains('"')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else value
}
