package com.wordnest.dailyvocabulary.ui.screens.games

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.ui.components.SectionTitle
import com.wordnest.dailyvocabulary.ui.util.TitledScreen
import com.wordnest.dailyvocabulary.ui.util.gameLabel

/** Games hub: a plain list in four groups, like a book's contents page, not a wall of tiles. */
@Composable
fun GamesScreen(
    viewModel: GamesViewModel,
    onBack: () -> Unit,
    onOpenGame: (String) -> Unit
) {
    val games by viewModel.games.collectAsState()
    val best = games.associate { it.gameId to it.bestScore }

    TitledScreen(stringResource(R.string.games_title), onBack) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            modifier = Modifier.padding(padding)
        ) {
            GAME_GROUPS.map { (t, ids) -> t to ids.filter { it in best } }.filter { it.second.isNotEmpty() }.forEach { (titleRes, ids) ->
                item(key = "title_$titleRes") {
                    Spacer(Modifier.height(20.dp))
                    SectionTitle(stringResource(titleRes))
                    Spacer(Modifier.height(4.dp))
                }
                ids.forEachIndexed { index, id ->
                    item(key = id) {
                        GameRow(
                            title = gameLabel(id),
                            subtitle = best[id]?.let { stringResource(R.string.game_high_score, it) }
                                ?: stringResource(R.string.game_not_played_yet),
                            onClick = { onOpenGame(id) }
                        )
                        if (index < ids.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun GameRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
