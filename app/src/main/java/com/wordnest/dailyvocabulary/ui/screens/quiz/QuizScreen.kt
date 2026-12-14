package com.wordnest.dailyvocabulary.ui.screens.quiz

import com.wordnest.dailyvocabulary.ui.theme.success
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.wordnest.dailyvocabulary.domain.quiz.QuizOption

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    viewModel: QuizViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.home_daily_quiz)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            if (state.isLoading) return@Column

            if (state.isComplete) {
                QuizResultsContent(state, onBack)
                return@Column
            }

            val question = state.currentQuestion ?: return@Column

            LinearProgressIndicator(
                progress = { (state.currentIndex + 1) / state.questions.size.toFloat() },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.quiz_question_counter, state.currentIndex + 1, state.questions.size),
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(Modifier.height(16.dp))
            Text(question.prompt, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(20.dp))

            question.options.forEach { option ->
                QuizOptionRow(
                    option = option,
                    state = state,
                    onClick = { viewModel.selectOption(option.id) }
                )
                Spacer(Modifier.height(8.dp))
            }

            if (state.isAnswerRevealed) {
                Spacer(Modifier.height(8.dp))
                Text(
                    if (state.selectedOptionId == question.correctOptionId) {
                        stringResource(R.string.quiz_correct)
                    } else {
                        stringResource(R.string.quiz_incorrect)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (state.selectedOptionId == question.correctOptionId) {
                        MaterialTheme.colorScheme.success
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
                Text(question.explanation, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                Button(onClick = viewModel::nextQuestion, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.quiz_next))
                }
            }
        }
    }
}

@Composable
private fun QuizOptionRow(
    option: QuizOption,
    state: QuizUiState,
    onClick: () -> Unit
) {
    val question = state.currentQuestion
    val isRevealed = state.isAnswerRevealed
    val isCorrectOption = isRevealed && option.id == question?.correctOptionId
    val isWrongSelected = isRevealed && option.id == state.selectedOptionId && !isCorrectOption

    val containerColor = when {
        isCorrectOption -> MaterialTheme.colorScheme.success.copy(alpha = 0.25f)
        isWrongSelected -> MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Text(option.text, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun QuizResultsContent(state: QuizUiState, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(stringResource(R.string.quiz_results_title), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.quiz_score, state.correctCount, state.questions.size),
            style = MaterialTheme.typography.titleLarge
        )
        val accuracy = if (state.questions.isEmpty()) 0 else (state.correctCount * 100 / state.questions.size)
        Text(stringResource(R.string.quiz_accuracy, accuracy))
        Text(stringResource(R.string.quiz_xp_earned, state.xpEarned))
        Spacer(Modifier.height(20.dp))
        Button(onClick = onBack) { Text(stringResource(R.string.action_done)) }
    }
}
