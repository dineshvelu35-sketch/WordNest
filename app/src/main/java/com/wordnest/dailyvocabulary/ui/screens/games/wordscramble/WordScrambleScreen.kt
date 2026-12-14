package com.wordnest.dailyvocabulary.ui.screens.games.wordscramble

import com.wordnest.dailyvocabulary.ui.theme.success
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordScrambleScreen(
    viewModel: WordScrambleViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.game_word_scramble)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (state.isLoading) return@Column

            if (state.isComplete) {
                GameCompleteContent(
                    correctCount = state.correctCount,
                    totalRounds = state.rounds.size,
                    onBack = onBack
                )
                return@Column
            }

            val word = state.currentWord ?: return@Column

            Text(
                stringResource(R.string.quiz_question_counter, state.roundIndex + 1, state.rounds.size),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
            Text(word.meaningEnglish, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(24.dp))

            // The guess-in-progress, one box per letter slot.
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                word.word.indices.forEach { i ->
                    Card(modifier = Modifier.size(40.dp)) {
                        Column(
                            Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(state.guess.getOrNull(i)?.toString().orEmpty().uppercase())
                        }
                    }
                }
            }

            Spacer(Modifier.height(32.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.scrambledLetters.indices.toList()) { index ->
                    val used = index in state.usedLetterIndices
                    Card(
                        onClick = { viewModel.tapLetter(index) },
                        modifier = Modifier.size(48.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (used) MaterialTheme.colorScheme.surfaceVariant
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Column(
                            Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (!used) {
                                Text(
                                    state.scrambledLetters[index].toString().uppercase(),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            when (state.feedback) {
                RoundFeedback.CORRECT -> Text(
                    stringResource(R.string.quiz_correct),
                    color = MaterialTheme.colorScheme.success
                )
                RoundFeedback.INCORRECT -> Text(
                    stringResource(R.string.quiz_incorrect),
                    color = MaterialTheme.colorScheme.error
                )
                RoundFeedback.NONE -> Spacer(Modifier.height(20.dp))
            }

            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconButton(onClick = viewModel::removeLastLetter) {
                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = null)
                }
                OutlinedButton(onClick = viewModel::clearGuess) {
                    Text(stringResource(R.string.action_clear))
                }
                Button(
                    onClick = viewModel::checkAnswer,
                    enabled = state.guess.length == word.word.length
                ) {
                    Text(stringResource(R.string.quiz_submit))
                }
            }
        }
    }
}

@Composable
private fun GameCompleteContent(correctCount: Int, totalRounds: Int, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(stringResource(R.string.quiz_results_title), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.quiz_score, correctCount, totalRounds))
        Spacer(Modifier.height(20.dp))
        Button(onClick = onBack) { Text(stringResource(R.string.action_done)) }
    }
}
