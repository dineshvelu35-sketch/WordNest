package com.wordnest.dailyvocabulary.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.local.entity.WordEntity
import com.wordnest.dailyvocabulary.ui.theme.WordFont

/**
 * One dictionary entry on a slip of paper: the headword in Alegreya, pronunciation and part of
 * speech in the quiet line under it, a mint rule, then the meaning in English and in the learner's
 * language, and the example in italics. Used for today's words, the idiom and the phrasal verb.
 */
@Composable
fun WordSlip(
    word: WordEntity,
    label: String,
    languageCode: String,
    isSaved: Boolean,
    isLearned: Boolean,
    onOpen: () -> Unit,
    onListen: () -> Unit,
    onToggleSave: () -> Unit,
    onMarkLearned: (() -> Unit)?,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.clickable(onClick = onOpen).padding(horizontal = 22.dp, vertical = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                // Idioms and phrasal verbs can come from a level other than the learner's, so
                // their real level is always shown.
                if (word.isIdiom || word.isPhrasalVerb) LevelTag(word.difficulty)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                word.word,
                style = if (compact || word.word.length > 16) MaterialTheme.typography.displaySmall else MaterialTheme.typography.displayMedium,
                fontFamily = WordFont,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val sub = listOf(word.ipa, word.partOfSpeech).filter { it.isNotBlank() }
            if (sub.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        sub.joinToString("   "),
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.width(44.dp).height(3.dp).background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(2.dp)))
            Spacer(Modifier.height(12.dp))
            Text(word.meaningEnglish, style = MaterialTheme.typography.bodyLarge)
            if (languageCode != "en") {
                Spacer(Modifier.height(8.dp))
                RegionalMeaning(word, languageCode, MaterialTheme.typography.bodyLarge)
            }
            // Idioms and phrasal verbs always show their example: the phrase only makes sense in use.
            if (word.exampleSimple.isNotBlank() && (!compact || word.isIdiom || word.isPhrasalVerb)) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "\u201C${word.exampleSimple}\u201D",
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = WordFont, fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (languageCode != "en") {
                    RegionalLine(
                        english = word.exampleSimple,
                        handWritten = word.exampleTranslationFor(languageCode),
                        lang = languageCode,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(onClick = onListen) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.word_listen))
                }
                TextButton(onClick = onToggleSave) {
                    Icon(if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(if (isSaved) R.string.word_saved else R.string.word_save))
                }
                if (onMarkLearned != null) {
                    TextButton(onClick = onMarkLearned, enabled = !isLearned) {
                        Icon(if (isLearned) Icons.Filled.Done else Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(if (isLearned) R.string.word_learned_done else R.string.word_mark_learned), maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            WordShareButtons(word, languageCode, label)
        }
    }
}

/** A small outlined tag with a level name: Beginner, Intermediate or Advanced. */
@Composable
fun LevelTag(difficulty: String, modifier: Modifier = Modifier) {
    val name = when (difficulty) {
        "beginner" -> stringResource(R.string.onboarding_level_beginner)
        "intermediate" -> stringResource(R.string.onboarding_level_intermediate)
        "advanced" -> stringResource(R.string.onboarding_level_advanced)
        else -> return
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Text(
            stringResource(R.string.level_tag, name),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}
