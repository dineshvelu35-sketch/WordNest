package com.wordnest.dailyvocabulary.ui.screens.worddetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.local.entity.MasteryStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordDetailScreen(
    viewModel: WordDetailViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val word = state.word

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(word?.word.orEmpty()) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::toggleBookmark) {
                        Icon(
                            if (state.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = stringResource(R.string.word_bookmark)
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (word == null) {
            Column(Modifier.padding(padding).padding(16.dp)) {
                if (!state.isLoading) {
                    Text(stringResource(R.string.word_not_found))
                }
            }
            return@Scaffold
        }

        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(
                    word.word,
                    style = MaterialTheme.typography.displaySmall,
                    fontFamily = com.wordnest.dailyvocabulary.ui.theme.WordFont,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false)
                )
                IconButton(onClick = viewModel::speakWord) {
                    Icon(Icons.Filled.VolumeUp, contentDescription = stringResource(R.string.word_play_pronunciation))
                }
            }
            Text(word.ipa, style = MaterialTheme.typography.bodyMedium)
            Text(
                word.partOfSpeech,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )
            if (word.isVerbPreposition) {
                Text(
                    stringResource(R.string.pos_verb_preposition_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (word.difficulty in setOf("beginner", "intermediate", "advanced")) {
                Spacer(Modifier.height(8.dp))
                com.wordnest.dailyvocabulary.ui.components.LevelTag(word.difficulty)
            }

            Spacer(Modifier.height(16.dp))
            Text(word.meaningEnglish, style = MaterialTheme.typography.bodyLarge)
            if (state.languageCode != "en") {
                Spacer(Modifier.height(8.dp))
                com.wordnest.dailyvocabulary.ui.components.RegionalMeaning(word, state.languageCode)
            }
            word.meaningAlt?.takeIf { it.isNotBlank() }?.let { alt ->
                Spacer(Modifier.height(12.dp))
                SectionLabel(stringResource(R.string.word_another_meaning))
                Text(alt, style = MaterialTheme.typography.bodyLarge)
                if (state.languageCode != "en") {
                    com.wordnest.dailyvocabulary.ui.components.RegionalLine(
                        english = alt,
                        handWritten = null,
                        lang = state.languageCode,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (word.exampleSimple.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                SectionLabel(stringResource(R.string.word_example_simple))
                Text(
                    "\u201C${word.exampleSimple}\u201D",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = com.wordnest.dailyvocabulary.ui.theme.WordFont,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )
                )
                if (state.languageCode != "en") {
                    com.wordnest.dailyvocabulary.ui.components.RegionalLine(
                        english = word.exampleSimple,
                        handWritten = word.exampleTranslationFor(state.languageCode),
                        lang = state.languageCode,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            word.exampleProfessional?.takeIf { it.isNotBlank() }?.let { professional ->
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.word_example_professional), style = MaterialTheme.typography.labelMedium)
                Text(professional, style = MaterialTheme.typography.bodyMedium)
            }

            if (word.synonymList.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                SectionLabel(stringResource(R.string.word_synonyms))
                ChipRow(word.synonymList)
            }
            if (word.antonymList.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                SectionLabel(stringResource(R.string.word_antonyms))
                ChipRow(word.antonymList)
            }
            if (word.relatedWordList.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                SectionLabel(stringResource(R.string.word_related_words))
                ChipRow(word.relatedWordList)
            }
            if (word.commonCombinationList.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                SectionLabel(stringResource(R.string.word_common_combinations))
                ChipRow(word.commonCombinationList)
            }
            word.mnemonic?.takeIf { it.isNotBlank() }?.let { mnemonic ->
                Spacer(Modifier.height(16.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        SectionLabel(stringResource(R.string.word_memory_tip))
                        Text(mnemonic, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (word.commonMistakeList.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        SectionLabel(stringResource(R.string.word_common_mistakes))
                        word.commonMistakeList.forEach { mistake ->
                            Text("• $mistake", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))
            com.wordnest.dailyvocabulary.ui.components.WordShareButtons(
                word = word,
                lang = state.languageCode,
                label = stringResource(R.string.share_label_word)
            )
            Spacer(Modifier.height(12.dp))

            Button(
                onClick = viewModel::markAsLearned,
                modifier = Modifier.fillMaxWidth(),
                enabled = state.masteryStatus != MasteryStatus.MASTERED
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Text(
                    stringResource(
                        if (state.masteryStatus == MasteryStatus.NEW) R.string.word_mark_learned
                        else R.string.word_already_learned
                    ),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun ChipRow(items: List<String>) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items) { label ->
            AssistChip(onClick = {}, label = { Text(label) })
        }
    }
}
