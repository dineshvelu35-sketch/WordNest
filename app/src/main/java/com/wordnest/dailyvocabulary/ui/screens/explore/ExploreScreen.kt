package com.wordnest.dailyvocabulary.ui.screens.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.ui.util.categoryLabel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    viewModel: ExploreViewModel,
    onOpenWord: (Int) -> Unit,
    onOpenCategory: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_explore)) }) }
    ) { padding ->
        Column(Modifier.padding(padding).padding(16.dp)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChanged,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.explore_search_hint)) }
            )

            Spacer(Modifier.height(12.dp))

            if (state.query.isNotBlank()) {
                SearchResultsList(
                    results = state.results,
                    noResultsLabel = stringResource(R.string.explore_no_results, state.query),
                    onOpenWord = { id ->
                        viewModel.commitSearch(state.query)
                        onOpenWord(id)
                    }
                )
            } else {
                Card(
                    onClick = {
                        coroutineScope.launch {
                            viewModel.randomWord()?.let { onOpenWord(it.id) }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Casino, contentDescription = null)
                        Text(
                            stringResource(R.string.explore_random_word),
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                Text(stringResource(R.string.explore_by_category), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.categories) { category ->
                        Card(onClick = { onOpenCategory(category) }, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                categoryLabel(category),
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultsList(
    results: List<WordEntity>,
    noResultsLabel: String,
    onOpenWord: (Int) -> Unit
) {
    if (results.isEmpty()) {
        Text(noResultsLabel, style = MaterialTheme.typography.bodyMedium)
        return
    }
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        items(results) { word ->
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
