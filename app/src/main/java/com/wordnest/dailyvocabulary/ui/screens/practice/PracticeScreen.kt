package com.wordnest.dailyvocabulary.ui.screens.practice

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.local.entity.GameId
import com.wordnest.dailyvocabulary.ui.components.SectionTitle
import com.wordnest.dailyvocabulary.ui.util.gameLabel

@Composable
fun PracticeScreen(
    viewModel: PracticeViewModel,
    onOpenQuiz: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenRevision: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenGame: (String) -> Unit,
    onOpenVisual: () -> Unit
) {
    val wordsDue by viewModel.wordsDue.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
        modifier = Modifier.statusBarsPadding()
    ) {
        item {
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.practice_title), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))
        }
        item {
            PracticeRow(Icons.Filled.Quiz, stringResource(R.string.quiz_daily_title), stringResource(R.string.home_quiz_ready), onOpenQuiz)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            PracticeRow(Icons.AutoMirrored.Filled.MenuBook, stringResource(R.string.home_flashcards), stringResource(R.string.practice_flashcards_subtitle), onOpenFlashcards)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            PracticeRow(
                Icons.Filled.History,
                stringResource(R.string.home_smart_revision),
                if (wordsDue > 0) stringResource(R.string.home_revise_count, wordsDue) else stringResource(R.string.flashcard_no_revision),
                onOpenRevision
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            PracticeRow(Icons.Filled.Image, stringResource(R.string.picture_title), stringResource(R.string.picture_hint), onOpenVisual)
        }
        item {
            Spacer(Modifier.height(24.dp))
            SectionTitle(stringResource(R.string.games_title))
            Spacer(Modifier.height(4.dp))
        }
        item {
            QUICK_GAMES.forEach { id ->
                PracticeRow(Icons.Filled.Extension, gameLabel(id), null) { onOpenGame(id) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            PracticeRow(Icons.Filled.Extension, stringResource(R.string.home_word_games), stringResource(R.string.practice_games_subtitle), onOpenGames)
        }
    }
}

private val QUICK_GAMES = listOf(GameId.DEFINITION_DUEL, GameId.SPELLING_BEE, GameId.IDIOM_MEANING, GameId.RAPID_FIRE)

@Composable
private fun PracticeRow(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
