package com.wordnest.dailyvocabulary.ui.screens.story

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.content.ContentRepository
import com.wordnest.dailyvocabulary.data.content.StoryEntry
import com.wordnest.dailyvocabulary.data.repository.VocabularyRepository
import com.wordnest.dailyvocabulary.domain.daily.DailyPick
import com.wordnest.dailyvocabulary.ui.util.TitledScreen
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class StoryUiState(
    val story: StoryEntry? = null,
    /** Highlight word -> dictionary id (only words that exist in the database). */
    val wordIds: Map<String, Int> = emptyMap(),
    val isLoading: Boolean = true
)

/** Daily Mini Story: one hand-written story per day, cycling through all stories before repeating. */
class StoryViewModel(
    private val contentRepository: ContentRepository,
    private val vocabularyRepository: VocabularyRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(StoryUiState())
    val uiState: StateFlow<StoryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val story = DailyPick.pick(contentRepository.stories(), LocalDate.now().toEpochDay())
            val found = vocabularyRepository.findByWords(story?.words.orEmpty()).sortedBy { it.id }
            val ids = story?.words.orEmpty().mapNotNull { hw ->
                found.firstOrNull { it.word.equals(hw, ignoreCase = true) }?.let { hw to it.id }
            }.toMap()
            _uiState.value = StoryUiState(story, ids, isLoading = false)
        }
    }
}

/** Bold every occurrence of a highlight word (single words are matched by stem so "groceries" matches "grocery"). */
internal fun highlightRanges(text: String, words: Collection<String>): List<IntRange> {
    val ranges = ArrayList<IntRange>()
    for (w in words) {
        val first = w.trim().split(" ").first()
        val stem = if (first.length > 5) first.dropLast(1) else first
        Regex("\\b" + Regex.escape(stem) + "\\w*", RegexOption.IGNORE_CASE)
            .findAll(text).forEach { ranges.add(it.range) }
    }
    return ranges.sortedBy { it.first }.fold(ArrayList<IntRange>()) { acc, r ->
        if (acc.isEmpty() || r.first > acc.last().last) acc.add(r)
        acc
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryScreen(viewModel: StoryViewModel, onBack: () -> Unit, onOpenWord: (Int) -> Unit) {
    val state by viewModel.uiState.collectAsState()
    TitledScreen(stringResource(R.string.story_title), onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState())) {
            val story = state.story ?: return@Column
            Text(story.title, style = MaterialTheme.typography.headlineMedium)
            val ranges = highlightRanges(story.text, state.wordIds.keys)
            Text(
                buildAnnotatedString {
                    var cursor = 0
                    ranges.forEach { r ->
                        append(story.text.substring(cursor, r.first))
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)) {
                            append(story.text.substring(r.first, r.last + 1))
                        }
                        cursor = r.last + 1
                    }
                    append(story.text.substring(cursor))
                },
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                stringResource(R.string.story_words),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 20.dp)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.wordIds.forEach { (word, id) ->
                    AssistChip(onClick = { onOpenWord(id) }, label = { Text(word) })
                }
            }
        }
    }
}
