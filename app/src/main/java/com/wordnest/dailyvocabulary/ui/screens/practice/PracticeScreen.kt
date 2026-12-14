package com.wordnest.dailyvocabulary.ui.screens.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeScreen(
    viewModel: PracticeViewModel,
    onOpenQuiz: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenGames: () -> Unit
) {
    val wordsDue by viewModel.wordsDue.collectAsState()

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.practice_title)) }) }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(padding)
        ) {
            item {
                PracticeRow(
                    icon = Icons.Filled.History,
                    title = stringResource(R.string.home_smart_revision),
                    subtitle = if (wordsDue > 0) {
                        stringResource(R.string.practice_revision_subtitle) + " ($wordsDue)"
                    } else {
                        stringResource(R.string.practice_revision_subtitle)
                    },
                    onClick = onOpenFlashcards
                )
            }
            item {
                PracticeRow(
                    icon = Icons.Filled.Quiz,
                    title = stringResource(R.string.home_daily_quiz),
                    subtitle = stringResource(R.string.practice_quiz_subtitle),
                    onClick = onOpenQuiz
                )
            }
            item {
                PracticeRow(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    title = stringResource(R.string.home_flashcards),
                    subtitle = stringResource(R.string.practice_flashcards_subtitle),
                    onClick = onOpenFlashcards
                )
            }
            item {
                PracticeRow(
                    icon = Icons.Filled.SportsEsports,
                    title = stringResource(R.string.home_word_games),
                    subtitle = stringResource(R.string.practice_games_subtitle),
                    onClick = onOpenGames
                )
            }
        }
    }
}

@Composable
private fun PracticeRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.padding(start = 16.dp).weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null)
        }
    }
}
