package com.wordnest.dailyvocabulary.ui.screens.visual

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.content.ContentRepository
import com.wordnest.dailyvocabulary.data.prefs.UserPreferencesRepository
import com.wordnest.dailyvocabulary.domain.games.VisualItem
import com.wordnest.dailyvocabulary.domain.games.VisualQuiz
import com.wordnest.dailyvocabulary.domain.games.VisualRound
import com.wordnest.dailyvocabulary.tts.PronunciationPlayer
import com.wordnest.dailyvocabulary.ui.components.OptionRow
import com.wordnest.dailyvocabulary.ui.components.OptionState
import com.wordnest.dailyvocabulary.ui.theme.WordFont
import com.wordnest.dailyvocabulary.ui.util.TitledScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

data class VisualUiState(
    val items: List<VisualItem> = emptyList(),
    val languageCode: String = "en",
    val group: String? = null,
    val selectedWord: String? = null,
    val rounds: List<VisualRound> = emptyList(),
    val roundIndex: Int = 0,
    val selected: Int = -1,
    val correct: Int = 0,
    val isLoading: Boolean = true
) {
    val groups: List<String> get() = items.map { it.group }.distinct()
    val shown: List<VisualItem> get() = if (group == null) items else items.filter { it.group == group }
}

/**
 * Picture Words: about 220 everyday things, each with a drawn picture, its English name spoken
 * aloud and its Tamil, Telugu or Hindi name, plus a picture quiz. Pictures are bundled, so every
 * phone shows the same one (system emoji differ by brand) and it all works offline.
 */
class VisualVocabViewModel(
    private val contentRepository: ContentRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val pronunciationPlayer: PronunciationPlayer
) : ViewModel() {
    private val _uiState = MutableStateFlow(VisualUiState())
    val uiState: StateFlow<VisualUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val lang = preferencesRepository.settings.first().languageCode
            _uiState.value = VisualUiState(items = contentRepository.visuals(), languageCode = lang, isLoading = false)
            newQuiz()
        }
    }

    fun selectGroup(group: String?) {
        _uiState.value = _uiState.value.copy(group = group)
    }

    fun tap(item: VisualItem) {
        _uiState.value = _uiState.value.copy(selectedWord = item.word)
        pronunciationPlayer.speak(item.word)
    }

    fun newQuiz() {
        _uiState.value = _uiState.value.copy(
            rounds = VisualQuiz.build(_uiState.value.items, 10, Random.Default),
            roundIndex = 0, selected = -1, correct = 0
        )
    }

    fun choose(index: Int) {
        val s = _uiState.value
        val round = s.rounds.getOrNull(s.roundIndex) ?: return
        if (s.selected != -1) return
        _uiState.value = s.copy(selected = index, correct = s.correct + if (index == round.correctIndex) 1 else 0)
        pronunciationPlayer.speak(round.answer)
    }

    fun next() {
        val s = _uiState.value
        _uiState.value = s.copy(roundIndex = s.roundIndex + 1, selected = -1)
    }

    override fun onCleared() {
        pronunciationPlayer.stop()
    }
}

/** Loads assets/pictures/<name>.webp once per composition. */
@Composable
fun PictureImage(name: String, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, name) {
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("pictures/$name.webp").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            }.getOrNull()
        }
        this.value = loaded
    }
    bitmap?.let { Image(it, contentDescription = null, modifier = modifier.size(size)) }
        ?: Spacer(modifier.size(size))
}

private fun groupRes(group: String): Int = when (group) {
    "fruits" -> R.string.picture_group_fruits
    "vegetables" -> R.string.picture_group_vegetables
    "food" -> R.string.picture_group_food
    "animals" -> R.string.picture_group_animals
    "water" -> R.string.picture_group_water
    "birds" -> R.string.picture_group_birds
    "home" -> R.string.picture_group_home
    "things" -> R.string.picture_group_things
    "clothes" -> R.string.picture_group_clothes
    "transport" -> R.string.picture_group_transport
    "nature" -> R.string.picture_group_nature
    "places" -> R.string.picture_group_places
    "body" -> R.string.picture_group_body
    else -> R.string.picture_group_games
}

@Composable
fun VisualVocabScreen(viewModel: VisualVocabViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    var quizMode by rememberSaveable { mutableStateOf(false) }

    TitledScreen(stringResource(R.string.picture_title), onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                FilterChip(selected = !quizMode, onClick = { quizMode = false }, label = { Text(stringResource(R.string.visual_browse)) })
                FilterChip(selected = quizMode, onClick = { quizMode = true }, label = { Text(stringResource(R.string.visual_quiz)) })
            }
            if (!quizMode) Browse(state, viewModel) else Quiz(state, viewModel)
        }
    }
}

@Composable
private fun Browse(state: VisualUiState, vm: VisualVocabViewModel) {
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(selected = state.group == null, onClick = { vm.selectGroup(null) }, label = { Text(stringResource(R.string.picture_all)) })
        state.groups.forEach { g ->
            FilterChip(selected = state.group == g, onClick = { vm.selectGroup(g) }, label = { Text(stringResource(groupRes(g))) })
        }
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(104.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                // Picture words are everyday beginner nouns; say so plainly.
                com.wordnest.dailyvocabulary.ui.components.LevelTag("beginner")
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.picture_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(state.shown, key = { it.word }) { item ->
            val selected = state.selectedWord == item.word
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().clickable { vm.tap(item) }
            ) {
                Column(Modifier.padding(10.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    PictureImage(item.image, 64.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(item.word, style = MaterialTheme.typography.titleMedium, fontFamily = WordFont, textAlign = TextAlign.Center, maxLines = 2)
                    item.nameIn(state.languageCode)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center, maxLines = 2)
                    }
                }
            }
        }
    }
}

@Composable
private fun Quiz(state: VisualUiState, vm: VisualVocabViewModel) {
    val round = state.rounds.getOrNull(state.roundIndex)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (round == null) {
            Spacer(Modifier.height(40.dp))
            Text(stringResource(R.string.quiz_score, state.correct, state.rounds.size), style = MaterialTheme.typography.headlineSmall)
            Button(onClick = vm::newQuiz, modifier = Modifier.padding(top = 16.dp)) { Text(stringResource(R.string.visual_play_again)) }
            return@Column
        }
        Text(stringResource(R.string.quiz_question_counter, state.roundIndex + 1, state.rounds.size), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.size(170.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                PictureImage(round.image, 130.dp, Modifier.aspectRatio(1f))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.picture_quiz_prompt), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        val answered = state.selected != -1
        round.options.forEachIndexed { i, option ->
            val local = remember(option, state.languageCode) { state.items.firstOrNull { it.word == option }?.nameIn(state.languageCode) }
            OptionRow(
                text = if (answered && local != null) "$option  ($local)" else option,
                state = when {
                    answered && i == round.correctIndex -> OptionState.RIGHT
                    answered && i == state.selected -> OptionState.WRONG
                    else -> OptionState.IDLE
                },
                enabled = !answered,
                onClick = { vm.choose(i) }
            )
        }
        if (answered) {
            Button(onClick = vm::next, modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(52.dp)) {
                Text(stringResource(R.string.quiz_next))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
