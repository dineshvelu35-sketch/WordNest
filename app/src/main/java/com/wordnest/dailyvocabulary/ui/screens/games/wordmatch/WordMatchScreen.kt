package com.wordnest.dailyvocabulary.ui.screens.games.wordmatch

import com.wordnest.dailyvocabulary.ui.theme.success
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordMatchScreen(
    viewModel: WordMatchViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.game_word_match)) },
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
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(stringResource(R.string.quiz_results_title), style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(
                            R.string.game_final_score,
                            (state.matchedIds.size * 20 - state.wrongAttempts * 5).coerceAtLeast(0)
                        )
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = onBack) { Text(stringResource(R.string.action_done)) }
                }
                return@Column
            }

            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    state.words.forEach { word ->
                        MatchTile(
                            text = word.word,
                            isMatched = word.id in state.matchedIds,
                            isSelected = word.id == state.selectedWordId,
                            isMismatch = state.mismatchPair?.first == word.id,
                            onClick = { viewModel.selectWord(word.id) }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    state.meanings.forEach { word ->
                        MatchTile(
                            text = word.meaningEnglish,
                            isMatched = word.id in state.matchedIds,
                            isSelected = word.id == state.selectedMeaningId,
                            isMismatch = state.mismatchPair?.second == word.id,
                            onClick = { viewModel.selectMeaning(word.id) }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchTile(
    text: String,
    isMatched: Boolean,
    isSelected: Boolean,
    isMismatch: Boolean,
    onClick: () -> Unit
) {
    val containerColor = when {
        isMatched -> MaterialTheme.colorScheme.success.copy(alpha = 0.3f)
        isMismatch -> MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Text(
            text,
            modifier = Modifier.padding(10.dp),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 3,
            color = if (isMatched) Color.Gray else MaterialTheme.colorScheme.onSurface
        )
    }
}
