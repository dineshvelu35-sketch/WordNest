package com.wordnest.dailyvocabulary.ui.screens.flashcards

import com.wordnest.dailyvocabulary.ui.theme.success
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardsScreen(
    viewModel: FlashcardsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.flashcards_title)) },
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

            if (state.isSessionComplete) {
                SessionCompleteContent(state.sessionReviewed, onBack)
                return@Column
            }

            val card = state.currentCard ?: return@Column

            LinearProgressIndicator(
                progress = { (state.currentIndex + 1) / state.deck.size.toFloat() },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.flashcards_progress, state.currentIndex + 1, state.deck.size),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(24.dp))

            Card(
                onClick = viewModel::flip,
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (!state.isFlipped) {
                        Text(
                            card.word,
                            style = MaterialTheme.typography.headlineLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(card.ipa, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            stringResource(R.string.flashcard_tap_to_flip),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    } else {
                        Text(
                            card.word,
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            card.meaningFor(state.languageCode),
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            card.exampleSimple,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (state.isFlipped) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    RatingButton(
                        label = stringResource(R.string.flashcard_again),
                        color = MaterialTheme.colorScheme.error,
                        onClick = { viewModel.rate(FlashcardRating.AGAIN) },
                        modifier = Modifier.weight(1f)
                    )
                    RatingButton(
                        label = stringResource(R.string.flashcard_hard),
                        color = MaterialTheme.colorScheme.tertiary,
                        onClick = { viewModel.rate(FlashcardRating.HARD) },
                        modifier = Modifier.weight(1f)
                    )
                    RatingButton(
                        label = stringResource(R.string.flashcard_good),
                        color = MaterialTheme.colorScheme.primary,
                        onClick = { viewModel.rate(FlashcardRating.GOOD) },
                        modifier = Modifier.weight(1f)
                    )
                    RatingButton(
                        label = stringResource(R.string.flashcard_easy),
                        color = MaterialTheme.colorScheme.success,
                        onClick = { viewModel.rate(FlashcardRating.EASY) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RatingButton(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        modifier = modifier
    ) {
        Text(label, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SessionCompleteContent(reviewed: Int, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(stringResource(R.string.flashcard_session_complete), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.flashcards_session_summary, reviewed))
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack) { Text(stringResource(R.string.action_done)) }
    }
}
