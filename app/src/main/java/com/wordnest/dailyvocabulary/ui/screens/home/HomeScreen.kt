package com.wordnest.dailyvocabulary.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenWordDetail: (Int) -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenDaily5: () -> Unit,
    onOpenRoots: () -> Unit,
    onOpenStory: () -> Unit,
    onOpenVisual: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onOpenLanguagePicker) {
                        Icon(Icons.Filled.Translate, contentDescription = stringResource(R.string.settings_language))
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Notifications, contentDescription = stringResource(R.string.settings_notifications))
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(padding)
        ) {
            item { GreetingText() }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    StatCard(
                        icon = Icons.Filled.LocalFireDepartment,
                        label = stringResource(R.string.home_streak_days, state.currentStreak),
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        icon = Icons.Filled.EmojiEvents,
                        label = stringResource(R.string.home_xp_total, state.totalXp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            state.wordOfDay?.let { word ->
                item {
                    WordOfDayCard(
                        englishWord = word.word,
                        ipa = word.ipa,
                        meaning = word.meaningFor(state.languageCode),
                        onClick = { onOpenWordDetail(word.id) },
                        onMarkLearned = viewModel::markWordOfDayLearned
                    )
                }
            }

            item {
                Column {
                    Text(
                        stringResource(
                            R.string.home_daily_goal_progress,
                            state.wordsLearnedToday.coerceAtMost(state.dailyGoalWords),
                            state.dailyGoalWords
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = {
                            if (state.dailyGoalWords == 0) 0f else
                                (state.wordsLearnedToday.toFloat() / state.dailyGoalWords).coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    ActionCard(
                        icon = Icons.Filled.Quiz,
                        label = stringResource(R.string.home_daily_quiz),
                        onClick = onOpenQuiz,
                        modifier = Modifier.weight(1f)
                    )
                    ActionCard(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        label = stringResource(R.string.home_flashcards),
                        onClick = onOpenFlashcards,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    ActionCard(
                        icon = Icons.Filled.EmojiEvents,
                        label = stringResource(R.string.home_word_games),
                        onClick = onOpenGames,
                        modifier = Modifier.weight(1f)
                    )
                    ActionCard(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        label = stringResource(R.string.home_explore_categories),
                        onClick = onOpenExplore,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    ActionCard(
                        icon = Icons.Filled.Today,
                        label = stringResource(R.string.home_daily5),
                        onClick = onOpenDaily5,
                        modifier = Modifier.weight(1f)
                    )
                    ActionCard(
                        icon = Icons.Filled.AccountTree,
                        label = stringResource(R.string.home_roots),
                        onClick = onOpenRoots,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    ActionCard(
                        icon = Icons.Filled.AutoStories,
                        label = stringResource(R.string.home_story),
                        onClick = onOpenStory,
                        modifier = Modifier.weight(1f)
                    )
                    ActionCard(
                        icon = Icons.Filled.Image,
                        label = stringResource(R.string.home_visual),
                        onClick = onOpenVisual,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            state.idiomOfDay?.let { idiom ->
                item {
                    DailyWordCard(
                        title = stringResource(R.string.home_idiom_of_day),
                        word = idiom.word,
                        meaning = idiom.meaningFor(state.languageCode),
                        onClick = { onOpenWordDetail(idiom.id) }
                    )
                }
            }

            state.phrasalVerbOfDay?.let { phrasal ->
                item {
                    DailyWordCard(
                        title = stringResource(R.string.home_phrasal_verb_of_day),
                        word = phrasal.word,
                        meaning = phrasal.meaningFor(state.languageCode),
                        onClick = { onOpenWordDetail(phrasal.id) }
                    )
                }
            }

            if (state.wordsDueForRevision > 0) {
                item {
                    Card(onClick = onOpenFlashcards, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.padding(16.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.home_smart_revision), style = MaterialTheme.typography.titleMedium)
                            Text("${state.wordsDueForRevision}", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyWordCard(title: String, word: String, meaning: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text(word, style = MaterialTheme.typography.titleMedium)
            Text(meaning, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun GreetingText() {
    val greetingRes = when (LocalTime.now().hour) {
        in 0..11 -> R.string.home_greeting_morning
        in 12..16 -> R.string.home_greeting_afternoon
        else -> R.string.home_greeting_evening
    }
    Text(stringResource(greetingRes), style = MaterialTheme.typography.headlineMedium)
}

@Composable
private fun StatCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(label, modifier = Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun WordOfDayCard(
    englishWord: String,
    ipa: String,
    meaning: String,
    onClick: () -> Unit,
    onMarkLearned: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(stringResource(R.string.home_word_of_day), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            Text(englishWord, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(ipa, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text(meaning, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                androidx.compose.material3.TextButton(onClick = onMarkLearned) {
                    Text(stringResource(R.string.word_mark_learned))
                }
            }
        }
    }
}

@Composable
private fun ActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(onClick = onClick, modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}
