package com.wordnest.dailyvocabulary.ui.screens.quiz

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.ui.components.OptionRow
import com.wordnest.dailyvocabulary.ui.components.OptionState
import com.wordnest.dailyvocabulary.ui.components.RegionalLine
import com.wordnest.dailyvocabulary.ui.components.ShareButtons
import com.wordnest.dailyvocabulary.ui.components.languageName
import com.wordnest.dailyvocabulary.ui.theme.WordFont
import com.wordnest.dailyvocabulary.ui.theme.success
import com.wordnest.dailyvocabulary.ui.util.AppLinks
import com.wordnest.dailyvocabulary.ui.util.ShareActions
import com.wordnest.dailyvocabulary.ui.util.ShareCardRenderer
import com.wordnest.dailyvocabulary.ui.util.TitledScreen
import com.wordnest.dailyvocabulary.ui.util.categoryLabelRes

@Composable
fun QuizScreen(viewModel: QuizViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    val title = state.category?.let { stringResource(R.string.quiz_category_title, stringResource(categoryLabelRes(it))) }
        ?: stringResource(R.string.quiz_daily_title)

    TitledScreen(title, onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp).verticalScroll(rememberScrollState())
        ) {
            if (state.isLoading) return@Column
            if (state.isComplete) {
                QuizResults(state, onBack)
                return@Column
            }
            val question = state.currentQuestion ?: return@Column

            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (state.currentIndex + 1) / state.questions.size.toFloat() },
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.quiz_question_counter, state.currentIndex + 1, state.questions.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(18.dp))
            Text(question.prompt, style = MaterialTheme.typography.headlineSmall, fontFamily = WordFont)
            Spacer(Modifier.height(16.dp))

            question.options.forEach { option ->
                OptionRow(
                    text = option.text,
                    state = when {
                        state.isAnswerRevealed && option.id == question.correctOptionId -> OptionState.RIGHT
                        state.isAnswerRevealed && option.id == state.selectedOptionId -> OptionState.WRONG
                        else -> OptionState.IDLE
                    },
                    enabled = !state.isAnswerRevealed,
                    onClick = { viewModel.selectOption(option.id) }
                )
            }

            if (state.isAnswerRevealed) {
                val right = state.selectedOptionId == question.correctOptionId
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            stringResource(if (right) R.string.quiz_correct else R.string.quiz_incorrect),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (right) MaterialTheme.success else MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(question.explanation, style = MaterialTheme.typography.bodyLarge)
                        val source = question.source
                        if (state.languageCode != "en" && source != null) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                stringResource(R.string.quiz_meaning_in, languageName(state.languageCode)),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(source.word, style = MaterialTheme.typography.titleMedium, fontFamily = WordFont)
                            RegionalLine(
                                english = source.meaningEnglish,
                                handWritten = source.regionalMeaning(state.languageCode),
                                lang = state.languageCode,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            if (source.exampleSimple.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                RegionalLine(
                                    english = source.exampleSimple,
                                    handWritten = source.exampleTranslationFor(state.languageCode),
                                    lang = state.languageCode,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(onClick = viewModel::nextQuestion, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                    Text(stringResource(R.string.quiz_next))
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun QuizResults(state: QuizUiState, onBack: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Spacer(Modifier.height(40.dp))
        if (state.questions.isEmpty()) {
            Text(stringResource(R.string.quiz_none_left), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            Button(onClick = onBack) { Text(stringResource(R.string.action_done)) }
            return@Column
        }
        Text(stringResource(R.string.quiz_results_title), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "${state.correctCount}/${state.questions.size}",
            style = MaterialTheme.typography.displayLarge,
            fontFamily = WordFont,
            color = MaterialTheme.colorScheme.primary
        )
        val accuracy = state.correctCount * 100 / state.questions.size
        Text(stringResource(R.string.quiz_accuracy, accuracy), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(R.string.quiz_xp_earned, state.xpEarned), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(24.dp))

        val shareText = stringResource(R.string.share_quiz_text, state.correctCount, state.questions.size) +
            "\n\n" + stringResource(R.string.share_get_app_line, AppLinks.getAppUrl)
        val whatsApp = remember { ShareActions.whatsAppPackage(context) }
        fun card(pkg: String?) {
            val uri = ShareCardRenderer.renderScore(
                context,
                ShareCardRenderer.ScoreCard(
                    label = context.getString(R.string.share_quiz_label),
                    score = "${state.correctCount}/${state.questions.size}",
                    scoreCaption = context.getString(R.string.share_quiz_caption),
                    message = context.getString(R.string.share_quiz_text, state.correctCount, state.questions.size),
                    footer = context.getString(R.string.share_card_footer, AppLinks.getAppUrl)
                )
            )
            if (uri == null) Toast.makeText(context, context.getString(R.string.share_card_failed), Toast.LENGTH_SHORT).show()
            else ShareActions.shareImage(context, uri, shareText, pkg)
        }
        ShareButtons(
            onWhatsApp = whatsApp?.let { pkg -> { card(pkg) } },
            onCard = { card(null) },
            onText = { ShareActions.shareText(context, shareText) }
        )
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.action_done))
        }
    }
}
