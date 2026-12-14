package com.wordnest.dailyvocabulary.ui.screens.visual

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.content.ContentRepository
import com.wordnest.dailyvocabulary.data.repository.VocabularyRepository
import com.wordnest.dailyvocabulary.domain.games.VisualItem
import com.wordnest.dailyvocabulary.domain.games.VisualQuiz
import com.wordnest.dailyvocabulary.domain.games.VisualRound
import com.wordnest.dailyvocabulary.ui.theme.success
import com.wordnest.dailyvocabulary.ui.util.TitledScreen
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class VisualUiState(
    val items: List<VisualItem> = emptyList(),
    val idByWord: Map<String, Int> = emptyMap(),
    val rounds: List<VisualRound> = emptyList(),
    val roundIndex: Int = 0,
    val selected: Int = -1,
    val correct: Int = 0,
    val isLoading: Boolean = true
)

/** Visual Vocabulary: picture (emoji) cards to browse, plus a picture quiz. Items are bundled and checked against the dictionary. */
class VisualVocabViewModel(
    private val contentRepository: ContentRepository,
    private val vocabularyRepository: VocabularyRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(VisualUiState())
    val uiState: StateFlow<VisualUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val all = vocabularyRepository.allWords()
            val items = contentRepository.visuals().filter { v -> all.any { it.word.equals(v.word, true) } }
            val ids = items.associate { v -> v.word to all.first { it.word.equals(v.word, true) }.id }
            _uiState.value = VisualUiState(items = items, idByWord = ids, isLoading = false)
            newQuiz()
        }
    }

    fun newQuiz() {
        _uiState.value = _uiState.value.copy(
            rounds = VisualQuiz.build(_uiState.value.items, 8, Random.Default),
            roundIndex = 0, selected = -1, correct = 0
        )
    }

    fun choose(index: Int) {
        val s = _uiState.value
        val round = s.rounds.getOrNull(s.roundIndex) ?: return
        if (s.selected != -1) return
        _uiState.value = s.copy(selected = index, correct = s.correct + if (index == round.correctIndex) 1 else 0)
    }

    fun next() {
        val s = _uiState.value
        _uiState.value = s.copy(roundIndex = s.roundIndex + 1, selected = -1)
    }
}

@Composable
fun VisualVocabScreen(viewModel: VisualVocabViewModel, onBack: () -> Unit, onOpenWord: (Int) -> Unit) {
    val state by viewModel.uiState.collectAsState()
    var quizMode by remember { mutableStateOf(false) }

    TitledScreen(stringResource(R.string.visual_title), onBack) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                FilterChip(selected = !quizMode, onClick = { quizMode = false }, label = { Text(stringResource(R.string.visual_browse)) })
                FilterChip(selected = quizMode, onClick = { quizMode = true }, label = { Text(stringResource(R.string.visual_quiz)) })
            }
            if (!quizMode) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(110.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.items, key = { it.word }) { item ->
                        Card(Modifier.fillMaxWidth().clickable { state.idByWord[item.word]?.let(onOpenWord) }) {
                            Column(Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(item.emoji, fontSize = 40.sp)
                                Text(item.word, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            } else {
                val round = state.rounds.getOrNull(state.roundIndex)
                if (round == null) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.quiz_score, state.correct, state.rounds.size), style = MaterialTheme.typography.titleLarge)
                        Button(onClick = viewModel::newQuiz, modifier = Modifier.padding(top = 16.dp)) {
                            Text(stringResource(R.string.visual_play_again))
                        }
                    }
                } else {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.quiz_question_counter, state.roundIndex + 1, state.rounds.size), style = MaterialTheme.typography.bodySmall)
                        Text(round.emoji, fontSize = 96.sp, modifier = Modifier.padding(16.dp))
                        round.options.forEachIndexed { i, option ->
                            val answered = state.selected != -1
                            val color = when {
                                answered && i == round.correctIndex -> MaterialTheme.success
                                answered && i == state.selected -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Button(
                                onClick = { viewModel.choose(i) },
                                enabled = !answered,
                                colors = ButtonDefaults.buttonColors(containerColor = color, disabledContainerColor = color, disabledContentColor = MaterialTheme.colorScheme.onPrimary),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) { Text(option) }
                        }
                        if (state.selected != -1) {
                            Button(onClick = viewModel::next, modifier = Modifier.padding(top = 12.dp)) { Text(stringResource(R.string.quiz_next)) }
                        }
                    }
                }
            }
        }
    }
}
