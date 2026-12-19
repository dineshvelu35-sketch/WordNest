package com.wordnest.dailyvocabulary.ui.screens.progress

import com.wordnest.dailyvocabulary.ui.theme.success
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(viewModel: ProgressViewModel) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_progress)) }) }
    ) { padding ->
        if (state.isLoading) return@Scaffold

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(padding)
        ) {
            item {
                StatGrid(state)
            }

            item {
                SectionCard(stringResource(R.string.progress_mastery_distribution)) {
                    MasteryBar(state)
                }
            }

            item {
                SectionCard(stringResource(R.string.progress_consistency_calendar)) {
                    ConsistencyStrip(state.activeDaysLast14)
                }
            }

            item {
                Text(
                    stringResource(R.string.progress_category_performance),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(state.categoryBreakdown) { entry ->
                CategoryRow(entry)
            }
        }
    }
}

@Composable
private fun StatGrid(state: ProgressUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            StatTile(stringResource(R.string.progress_total_learned), "${state.totalLearned}", Modifier.weight(1f))
            StatTile(stringResource(R.string.progress_mastered), "${state.masteredCount}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            StatTile(stringResource(R.string.progress_needs_revision), "${state.needsRevisionCount}", Modifier.weight(1f))
            StatTile(stringResource(R.string.progress_total_xp), "${state.totalXp}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            StatTile(stringResource(R.string.progress_current_streak), "${state.currentStreak}", Modifier.weight(1f))
            StatTile(stringResource(R.string.progress_longest_streak), "${state.longestStreak}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            StatTile(stringResource(R.string.progress_quizzes_completed), "${state.quizzesCompleted}", Modifier.weight(1f))
            StatTile(stringResource(R.string.progress_accuracy), "${state.quizAccuracyPercent}%", Modifier.weight(1f))
        }
        state.wordsLeft?.let { left ->
            Text(
                stringResource(R.string.progress_words_left, left) + "\n" +
                    stringResource(R.string.progress_phrases_left, state.idiomsLeft, state.phrasalLeft),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun MasteryBar(state: ProgressUiState) {
    val total = state.totalWordsTracked.coerceAtLeast(1)
    val segments = listOf(
        state.masteredCount to MaterialTheme.success,
        state.familiarCount to MaterialTheme.colorScheme.primary,
        state.learningCount to MaterialTheme.colorScheme.secondary,
        state.needsRevisionCount to MaterialTheme.colorScheme.error,
        state.newCount to MaterialTheme.colorScheme.surfaceVariant
    )
    Row(
        Modifier
            .fillMaxWidth()
            .height(16.dp)
            .clip(RoundedCornerShape(8.dp))
    ) {
        segments.forEach { (count, color) ->
            if (count > 0) {
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .weight(count / total.toFloat())
                        .fillMaxWidth()
                        .background(color)
                )
            }
        }
    }
}

@Composable
private fun ConsistencyStrip(activeDays: Set<String>) {
    val today = LocalDate.now()
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (offset in 13 downTo 0) {
            val day = today.minusDays(offset.toLong())
            val isActive = day.toString() in activeDays
            androidx.compose.foundation.layout.Box(
                Modifier
                    .size(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (isActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
            )
        }
    }
}

@Composable
private fun CategoryRow(entry: CategoryProgress) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(entry.labelRes), style = MaterialTheme.typography.bodyMedium)
            Text("${entry.learned}/${entry.total}", style = MaterialTheme.typography.bodySmall)
        }
        LinearProgressIndicator(
            progress = { if (entry.total == 0) 0f else entry.learned / entry.total.toFloat() },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
