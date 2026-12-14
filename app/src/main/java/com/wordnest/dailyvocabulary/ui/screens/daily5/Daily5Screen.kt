package com.wordnest.dailyvocabulary.ui.screens.daily5

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.data.prefs.UserPreferencesRepository
import com.wordnest.dailyvocabulary.data.repository.GamificationRepository
import com.wordnest.dailyvocabulary.data.repository.ProgressRepository
import com.wordnest.dailyvocabulary.data.repository.VocabularyRepository
import com.wordnest.dailyvocabulary.domain.daily.DailyPick
import com.wordnest.dailyvocabulary.ui.theme.success
import com.wordnest.dailyvocabulary.ui.util.TitledScreen
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class Daily5UiState(
    val words: List<WordEntity> = emptyList(),
    val learnedIds: Set<Int> = emptySet(),
    val languageCode: String = "en",
    val isLoading: Boolean = true
)

/** Five words per day, advancing through the whole dictionary before any word repeats. */
class Daily5ViewModel(
    private val vocabularyRepository: VocabularyRepository,
    private val progressRepository: ProgressRepository,
    private val gamificationRepository: GamificationRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(Daily5UiState())
    val uiState: StateFlow<Daily5UiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = preferencesRepository.settings.first()
            val all = vocabularyRepository.allWords().sortedBy { it.id }
            val today = DailyPick.pickN(all, LocalDate.now().toEpochDay(), 5)
            val learned = today.filter { progressRepository.progressFor(it.id)?.isLearned == true }.map { it.id }.toSet()
            _uiState.value = Daily5UiState(today, learned, settings.languageCode, isLoading = false)
        }
    }

    fun markLearned(wordId: Int) {
        viewModelScope.launch {
            val goal = preferencesRepository.settings.first().dailyGoal.wordsPerDay
            if (progressRepository.markLearned(wordId)) {
                gamificationRepository.awardNewWordXp()
                gamificationRepository.evaluateDailyGoalBonus(goal)
                gamificationRepository.evaluateWeeklyChallengeBonus(goal)
                gamificationRepository.evaluateBadges()
            }
            _uiState.value = _uiState.value.copy(learnedIds = _uiState.value.learnedIds + wordId)
        }
    }

    fun markAllLearned() {
        _uiState.value.words.filter { it.id !in _uiState.value.learnedIds }.forEach { markLearned(it.id) }
    }
}

@Composable
fun Daily5Screen(viewModel: Daily5ViewModel, onBack: () -> Unit, onOpenWord: (Int) -> Unit) {
    val state by viewModel.uiState.collectAsState()
    TitledScreen(stringResource(R.string.daily5_title), onBack) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    stringResource(R.string.daily5_progress, state.learnedIds.size, state.words.size),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(state.words, key = { it.id }) { word ->
                val learned = word.id in state.learnedIds
                Card(onClick = { onOpenWord(word.id) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(word.word, style = MaterialTheme.typography.titleLarge)
                            Text(word.ipa, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(word.meaningFor(state.languageCode), style = MaterialTheme.typography.bodyMedium)
                        Text(word.exampleSimple, style = MaterialTheme.typography.bodySmall)
                        if (learned) {
                            Text(stringResource(R.string.word_already_learned), color = MaterialTheme.success, modifier = Modifier.padding(top = 8.dp))
                        } else {
                            OutlinedButton(onClick = { viewModel.markLearned(word.id) }, modifier = Modifier.padding(top = 8.dp)) {
                                Text(stringResource(R.string.word_mark_learned))
                            }
                        }
                    }
                }
            }
            item {
                if (state.words.isNotEmpty()) {
                    Button(
                        onClick = viewModel::markAllLearned,
                        enabled = state.learnedIds.size < state.words.size,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.daily5_mark_all)) }
                }
            }
        }
    }
}
