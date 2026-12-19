package com.wordnest.dailyvocabulary.ui.screens.explore

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.ui.theme.WordFont
import com.wordnest.dailyvocabulary.ui.util.TitledScreen
import com.wordnest.dailyvocabulary.ui.util.categoryLabel

/** One topic, set out like a dictionary column: headword, part of speech, short meaning, rule. */
@Composable
fun CategoryWordsScreen(
    viewModel: CategoryWordsViewModel,
    onOpenWord: (Int) -> Unit,
    onOpenQuiz: (String) -> Unit,
    onBack: () -> Unit
) {
    val words by viewModel.words.collectAsState()
    val total by viewModel.total.collectAsState()

    TitledScreen(categoryLabel(viewModel.category), onBack) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)
        ) {
            item {
                Text(
                    stringResource(R.string.explore_words_count, total),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Button(onClick = { onOpenQuiz(viewModel.category) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text(stringResource(R.string.quiz_take_category))
                }
                Spacer(Modifier.height(10.dp))
            }
            itemsIndexed(words, key = { _, w -> w.id }) { index, word ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpenWord(word.id) }
                        .padding(vertical = 12.dp)
                ) {
                    Text(word.word, style = MaterialTheme.typography.titleLarge, fontFamily = WordFont)
                    if (word.partOfSpeech.isNotBlank()) {
                        Text(
                            word.partOfSpeech,
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(word.meaningEnglish, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                }
                if (index < words.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}
