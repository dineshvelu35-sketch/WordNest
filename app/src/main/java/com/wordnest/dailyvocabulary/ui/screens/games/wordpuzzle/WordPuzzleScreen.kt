package com.wordnest.dailyvocabulary.ui.screens.games.wordpuzzle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.ui.theme.success

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordPuzzleScreen(viewModel: WordPuzzleViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.game_word_puzzle)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val puzzle = state.puzzle
            when {
                state.isLoading || puzzle == null -> Unit
                state.notEnoughWords -> {
                    Spacer(Modifier.height(48.dp))
                    Text(stringResource(R.string.game_not_enough_words), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onBack) { Text(stringResource(R.string.action_back)) }
                }
                else -> {
                    Text(stringResource(R.string.game_puzzle_instructions), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))

                    Column(Modifier.fillMaxWidth().aspectRatio(1f)) {
                        for (r in 0 until puzzle.size) {
                            Row(Modifier.weight(1f).fillMaxWidth()) {
                                for (c in 0 until puzzle.size) {
                                    val cell = r to c
                                    val isFound = cell in state.foundCells
                                    val isStart = cell == state.start
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                            .background(
                                                when {
                                                    isStart -> MaterialTheme.colorScheme.primaryContainer
                                                    isFound -> MaterialTheme.colorScheme.success.copy(alpha = 0.35f)
                                                    else -> MaterialTheme.colorScheme.surface
                                                }
                                            )
                                            .clickable(enabled = !state.isComplete) { viewModel.onCellTapped(r, c) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(puzzle.grid[r][c].toString(), style = MaterialTheme.typography.titleSmall)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    if (state.lastSelectionMissed) {
                        Text(stringResource(R.string.game_puzzle_miss), color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.game_puzzle_found, state.found.size, state.clues.size),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(Modifier.height(8.dp))
                    state.clues.forEach { clue ->
                        val isFound = clue.word in state.found
                        Text(
                            if (isFound || state.isComplete) "${clue.word}: ${clue.clue}"
                            else "${"•".repeat(clue.word.length)} (${clue.word.length}): ${clue.clue}",
                            color = if (isFound) MaterialTheme.colorScheme.success else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    if (state.isComplete) {
                        Text(stringResource(R.string.game_final_score, state.score), style = MaterialTheme.typography.titleMedium)
                        state.bestScore?.let { Text(stringResource(R.string.game_high_score, it)) }
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onBack) { Text(stringResource(R.string.action_done)) }
                    } else {
                        OutlinedButton(onClick = viewModel::giveUp) { Text(stringResource(R.string.game_give_up)) }
                    }
                }
            }
        }
    }
}
