package com.wordnest.dailyvocabulary.ui.screens.roots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.FlowRow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.content.ContentRepository
import com.wordnest.dailyvocabulary.data.content.RootEntry
import com.wordnest.dailyvocabulary.data.prefs.UserPreferencesRepository
import com.wordnest.dailyvocabulary.data.repository.VocabularyRepository
import com.wordnest.dailyvocabulary.domain.roots.RootMatcher
import com.wordnest.dailyvocabulary.ui.util.TitledScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class RootGroup(val root: RootEntry, val words: List<Pair<Int, String>>)

data class RootsUiState(
    val groups: List<RootGroup> = emptyList(),
    val languageCode: String = "en",
    val isLoading: Boolean = true
)

private const val MAX_WORDS_PER_ROOT = 40

/** Word Root Explorer: each root lists the dictionary words that are built from it (matched live, never hard-coded). */
class RootsViewModel(
    private val contentRepository: ContentRepository,
    private val vocabularyRepository: VocabularyRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(RootsUiState())
    val uiState: StateFlow<RootsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val lang = preferencesRepository.settings.first().languageCode
            // Every headword (about 50,000, curated ones first), matched against each root.
            val words = vocabularyRepository.allHeads().sortedBy { it.id }
            val byWord = words.groupBy { it.word }.mapValues { it.value.first().id }
            val heads = words.map { it.word }
            val groups = contentRepository.roots().mapNotNull { root ->
                val hits = RootMatcher.wordsFor(root.pattern, heads, root.excludes).distinct().take(MAX_WORDS_PER_ROOT)
                if (hits.isEmpty()) null
                else RootGroup(root, hits.mapNotNull { h -> byWord[h]?.let { it to h } })
            }
            _uiState.value = RootsUiState(groups, lang, isLoading = false)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun RootsScreen(viewModel: RootsViewModel, onBack: () -> Unit, onOpenWord: (Int) -> Unit) {
    val state by viewModel.uiState.collectAsState()
    TitledScreen(stringResource(R.string.roots_title), onBack) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text(stringResource(R.string.roots_intro), style = MaterialTheme.typography.bodyMedium) }
            items(state.groups, key = { it.root.pattern }) { group ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(group.root.display, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${group.root.origin}: ${group.root.meaningFor(state.languageCode)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            group.words.forEach { (id, word) ->
                                AssistChip(onClick = { onOpenWord(id) }, label = { Text(word) })
                            }
                        }
                    }
                }
            }
        }
    }
}
