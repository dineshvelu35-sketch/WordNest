package com.wordnest.dailyvocabulary.ui.screens.flashcards

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.ui.components.RegionalMeaning
import com.wordnest.dailyvocabulary.ui.theme.LocalReducedAnimations
import com.wordnest.dailyvocabulary.ui.theme.WordFont
import com.wordnest.dailyvocabulary.ui.util.TitledScreen

@Composable
fun FlashcardsScreen(viewModel: FlashcardsViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    val title = stringResource(if (state.mode == FlashcardMode.REVISION) R.string.flashcard_revision_title else R.string.flashcards_title)

    TitledScreen(title, onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                state.isLoading -> Unit
                state.isSessionComplete -> DeckDone(state, onBack, onNewDeck = viewModel::loadDeck)
                else -> CardArea(state, viewModel)
            }
        }
    }
}

@Composable
private fun CardArea(state: FlashcardsUiState, vm: FlashcardsViewModel) {
    val card = state.currentCard ?: return
    val haptics = LocalHapticFeedback.current
    val reduced = LocalReducedAnimations.current
    val rotation by animateFloatAsState(
        targetValue = if (state.isFlipped) 180f else 0f,
        animationSpec = tween(if (reduced) 0 else 420),
        label = "flip"
    )

    Spacer(Modifier.height(8.dp))
    if (state.mode == FlashcardMode.NEW_WORDS && state.currentIndex == 0 && !state.isFlipped) {
        Text(
            stringResource(R.string.flashcard_how_it_works),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.flashcards_progress, state.currentIndex + 1, state.deck.size),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = vm::speak) {
            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = stringResource(R.string.word_listen))
        }
    }
    LinearProgressIndicator(
        progress = { state.currentIndex.toFloat() / state.deck.size.coerceAtLeast(1) },
        color = MaterialTheme.colorScheme.secondary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(18.dp))

    // The card turns over on a tap, front shows the word, back the meaning.
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (rotation <= 90f) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 300.dp)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 16f * density
            }
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                vm.flip()
            }
    ) {
        Box(
            Modifier
                .padding(24.dp)
                .heightIn(min = 252.dp)
                .graphicsLayer { if (rotation > 90f) rotationY = 180f },
            contentAlignment = Alignment.Center
        ) {
            if (rotation <= 90f) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(card.word, style = MaterialTheme.typography.displayMedium, fontFamily = WordFont, textAlign = TextAlign.Center)
                    if (card.ipa.isNotBlank()) {
                        Text(card.ipa, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(stringResource(R.string.flashcard_tap_to_flip), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Column {
                    Text(card.word, style = MaterialTheme.typography.titleLarge, fontFamily = WordFont, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    if (card.partOfSpeech.isNotBlank()) {
                        Text(card.partOfSpeech, style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic), color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(card.meaningEnglish, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    if (state.languageCode != "en") {
                        Spacer(Modifier.height(8.dp))
                        RegionalMeaning(card, state.languageCode)
                    }
                    if (card.exampleSimple.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "\u201C${card.exampleSimple}\u201D",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = WordFont, fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(22.dp))
    val revision = state.mode != FlashcardMode.NEW_WORDS
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = vm::newToMe, modifier = Modifier.weight(1f).height(56.dp)) {
            Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(if (revision) R.string.flashcard_forgot else R.string.flashcard_learn_this))
        }
        Button(
            onClick = vm::knewIt,
            modifier = Modifier.weight(1f).height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(if (revision) R.string.flashcard_remembered else R.string.flashcard_knew_it))
        }
    }
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun DeckDone(state: FlashcardsUiState, onBack: () -> Unit, onNewDeck: () -> Unit) {
    Spacer(Modifier.height(48.dp))
    if (state.deck.isEmpty()) {
        Text(
            stringResource(if (state.mode == FlashcardMode.REVISION) R.string.flashcard_no_revision else R.string.flashcard_session_complete),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
    } else {
        Text(stringResource(R.string.flashcard_session_complete), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.flashcard_deck_done, state.deck.size),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
    }
    Spacer(Modifier.height(28.dp))
    if (state.mode == FlashcardMode.NEW_WORDS) {
        Button(onClick = onNewDeck, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text(stringResource(R.string.flashcard_new_deck))
        }
        Spacer(Modifier.height(10.dp))
    }
    OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Text(stringResource(R.string.action_done))
    }
}
