package com.wordnest.dailyvocabulary.ui.screens.games

import com.wordnest.dailyvocabulary.data.local.entity.GameId
import com.wordnest.dailyvocabulary.ui.components.OptionRow
import com.wordnest.dailyvocabulary.ui.components.OptionState
import com.wordnest.dailyvocabulary.ui.theme.WordFont

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.local.entity.GameId
import com.wordnest.dailyvocabulary.ui.theme.success
import com.wordnest.dailyvocabulary.ui.util.gameLabel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoundGameScreen(viewModel: RoundGameViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(gameLabel(state.gameId)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                state.isLoading -> Unit
                state.notEnoughWords -> {
                    Spacer(Modifier.height(48.dp))
                    Text(stringResource(R.string.game_not_enough_words), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onBack) { Text(stringResource(R.string.action_back)) }
                }
                state.isComplete -> GameComplete(state, onBack, onPlayAgain = viewModel::load)
                else -> RoundContent(state, viewModel)
            }
        }
    }
}

@Composable
private fun RoundContent(state: RoundGameUiState, vm: RoundGameViewModel) {
    val round = state.current ?: return

    // Spelling Bee: read the word aloud automatically at the start of each round.
    LaunchedEffect(state.index) {
        if (round.speakWord) {
            delay(400)
            vm.speakCurrent()
        }
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        if (state.isTimed) {
            Text(stringResource(R.string.game_time_left, state.secondsLeft), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.game_final_score, state.score), style = MaterialTheme.typography.titleMedium)
        } else {
            Text(
                stringResource(R.string.quiz_question_counter, state.index + 1, state.rounds.size),
                style = MaterialTheme.typography.bodySmall
            )
            Text(stringResource(R.string.game_final_score, state.score), style = MaterialTheme.typography.bodySmall)
        }
    }
    Spacer(Modifier.height(20.dp))

    if (round.speakWord) {
        Text(stringResource(R.string.game_listen_and_spell), style = MaterialTheme.typography.titleMedium)
        IconButton(onClick = vm::speakCurrent) {
            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = stringResource(R.string.game_replay))
        }
    }
    gameInstructionRes(state.gameId)?.let {
        Text(
            stringResource(it),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
    }
    if (round.prompt.isNotBlank()) {
        val isSentence = state.gameId == GameId.FILL_BLANK || state.gameId == GameId.DEFINITION_DUEL || round.prompt.length > 40
        Text(
            round.prompt,
            style = if (isSentence) MaterialTheme.typography.titleLarge
            else if (round.isMultipleChoice) MaterialTheme.typography.displaySmall.copy(fontFamily = WordFont)
            else MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
    }
    if (round.detail.isNotBlank()) {
        Spacer(Modifier.height(8.dp))
        Text(round.detail, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    }
    round.pattern?.let {
        Spacer(Modifier.height(16.dp))
        Text(
            it.uppercase().toList().joinToString(" "),
            fontFamily = FontFamily.Monospace,
            fontSize = 28.sp,
            textAlign = TextAlign.Center
        )
    }
    Spacer(Modifier.height(20.dp))

    if (round.isMultipleChoice) {
        val trueLabel = stringResource(R.string.game_true)
        val falseLabel = stringResource(R.string.game_false)
        round.options.forEachIndexed { i, option ->
            val answered = state.feedback != AnswerFeedback.NONE
            val label = if (state.gameId == GameId.TRUE_FALSE) (if (i == 0) trueLabel else falseLabel) else option
            OptionRow(
                text = label,
                state = when {
                    answered && i == round.correctIndex -> OptionState.RIGHT
                    answered && i == state.selectedIndex -> OptionState.WRONG
                    else -> OptionState.IDLE
                },
                enabled = !answered,
                onClick = { vm.chooseOption(i) }
            )
        }
    } else {
        OutlinedTextField(
            value = state.input,
            onValueChange = vm::onInputChange,
            singleLine = true,
            label = { Text(stringResource(R.string.game_type_answer)) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { vm.submitTyped() }),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = vm::skipTyped, enabled = state.feedback != AnswerFeedback.CORRECT) {
                Text(stringResource(R.string.game_show_answer))
            }
            Button(onClick = vm::submitTyped, enabled = state.input.isNotBlank()) {
                Text(stringResource(R.string.quiz_submit))
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    when (state.feedback) {
        AnswerFeedback.CORRECT -> Text(stringResource(R.string.quiz_correct), color = MaterialTheme.success)
        AnswerFeedback.INCORRECT -> Text(stringResource(R.string.quiz_incorrect), color = MaterialTheme.colorScheme.error)
        AnswerFeedback.REVEALED -> Text(stringResource(R.string.game_answer_was, round.answer), color = MaterialTheme.colorScheme.error)
        AnswerFeedback.NONE -> Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun GameComplete(state: RoundGameUiState, onBack: () -> Unit, onPlayAgain: () -> Unit) {
    Spacer(Modifier.height(48.dp))
    Text(stringResource(R.string.quiz_results_title), style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(12.dp))
    if (state.isTimed) {
        Text(stringResource(R.string.game_correct_count, state.correctCount))
    } else {
        Text(stringResource(R.string.quiz_score, state.correctCount, state.rounds.size))
    }
    Text(stringResource(R.string.game_final_score, state.score))
    state.bestScore?.let { Text(stringResource(R.string.game_high_score, it)) }
    Spacer(Modifier.height(20.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = onBack) { Text(stringResource(R.string.action_done)) }
        Button(onClick = onPlayAgain) { Text(stringResource(R.string.visual_play_again)) }
    }
}

/** Instruction line for the newer games (their prompts are content only). */
private fun gameInstructionRes(gameId: String): Int? = when (gameId) {
    GameId.FILL_BLANK -> R.string.game_fill_detail
    GameId.TRUE_FALSE -> R.string.game_tf_detail
    GameId.IDIOM_MEANING -> R.string.game_idiom_detail
    GameId.PHRASAL_PARTICLE -> R.string.game_particle_detail
    GameId.ODD_ONE_OUT -> R.string.game_odd_detail
    GameId.DEFINITION_DUEL -> R.string.game_duel_detail
    else -> null
}
