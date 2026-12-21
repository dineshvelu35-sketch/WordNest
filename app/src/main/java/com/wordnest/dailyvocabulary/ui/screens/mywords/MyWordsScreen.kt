package com.wordnest.dailyvocabulary.ui.screens.mywords

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.local.entity.CustomWordEntity
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.ui.util.shareTextFile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyWordsScreen(
    viewModel: MyWordsViewModel,
    onOpenWord: (Int) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_my_words)) },
                actions = {
                    IconButton(onClick = {
                        shareTextFile(context, viewModel.buildCsvExport(), "wordnest_my_words.csv")
                    }) {
                        Icon(Icons.Filled.FileDownload, contentDescription = stringResource(R.string.my_words_export_csv))
                    }
                }
            )
        },
        floatingActionButton = {
            if (state.tab == MyWordsTab.CUSTOM) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.my_words_add_custom))
                }
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            val tabs = listOf(
                MyWordsTab.BOOKMARKS to stringResource(R.string.my_words_bookmarks),
                MyWordsTab.CUSTOM to stringResource(R.string.my_words_custom),
                MyWordsTab.MISTAKES to stringResource(R.string.my_words_mistakes)
            )
            TabRow(selectedTabIndex = tabs.indexOfFirst { it.first == state.tab }) {
                tabs.forEach { (tab, label) ->
                    Tab(
                        selected = state.tab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        text = { Text(label) }
                    )
                }
            }

            when (state.tab) {
                MyWordsTab.BOOKMARKS -> WordList(state.bookmarks, onOpenWord)
                MyWordsTab.MISTAKES -> WordList(state.mistakes, onOpenWord)
                MyWordsTab.CUSTOM -> CustomWordList(
                    words = state.customWords,
                    onDelete = viewModel::deleteCustomWord
                )
            }
        }
    }

    if (showAddDialog) {
        AddCustomWordDialog(
            onDismiss = { showAddDialog = false },
            onSave = { word, meaning, note ->
                viewModel.addCustomWord(word, meaning, note)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun WordList(words: List<WordEntity>, onOpenWord: (Int) -> Unit) {
    if (words.isEmpty()) {
        EmptyState()
        return
    }
    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        items(words) { word ->
            Card(
                onClick = { onOpenWord(word.id) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(word.word, style = MaterialTheme.typography.titleMedium)
                    Text(word.meaningEnglish, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                }
            }
        }
    }
}

@Composable
private fun CustomWordList(words: List<CustomWordEntity>, onDelete: (CustomWordEntity) -> Unit) {
    if (words.isEmpty()) {
        EmptyState()
        return
    }
    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        items(words) { entry ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                androidx.compose.foundation.layout.Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.word, style = MaterialTheme.typography.titleMedium)
                        Text(entry.meaningEnglish, style = MaterialTheme.typography.bodyMedium)
                        entry.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                    IconButton(onClick = { onDelete(entry) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.action_delete))
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState() {
    Column(
        Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.my_words_empty), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AddCustomWordDialog(
    onDismiss: () -> Unit,
    onSave: (word: String, meaning: String, note: String?) -> Unit
) {
    var word by remember { mutableStateOf("") }
    var meaning by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { com.wordnest.dailyvocabulary.ui.theme.KeepOwnColours(); Text(stringResource(R.string.my_words_add_custom)) },
        text = {
            Column {
                OutlinedTextField(
                    value = word,
                    onValueChange = { word = it },
                    label = { Text(stringResource(R.string.my_words_custom_word_hint)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = meaning,
                    onValueChange = { meaning = it },
                    label = { Text(stringResource(R.string.my_words_custom_meaning_hint)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.my_words_custom_note_hint)) },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(word, meaning, note) }, enabled = word.isNotBlank() && meaning.isNotBlank()) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
