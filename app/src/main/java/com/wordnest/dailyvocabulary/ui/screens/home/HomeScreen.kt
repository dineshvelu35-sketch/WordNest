package com.wordnest.dailyvocabulary.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.prefs.EnglishLevel
import com.wordnest.dailyvocabulary.ui.components.LogoMark
import com.wordnest.dailyvocabulary.ui.components.SectionTitle
import com.wordnest.dailyvocabulary.ui.components.WordSlip
import com.wordnest.dailyvocabulary.ui.theme.LocalReducedAnimations
import com.wordnest.dailyvocabulary.ui.theme.WordFont
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.absoluteValue

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenWordDetail: (Int) -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenRevision: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRoots: () -> Unit,
    onOpenStory: () -> Unit,
    onOpenVisual: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.statusBarsPadding()
    ) {
        item { HeaderRow(state, onOpenSettings) }

        if (state.reviewCount > 0 && !state.reviewNoteClosed) {
            item { ReviewNote(state.level, onClose = viewModel::dismissReviewNote) }
        }

        item {
            SectionTitle(
                stringResource(R.string.home_today_words_title),
                trailing = {
                    if (state.todayWords.size > 1) {
                        Text(
                            stringResource(R.string.home_today_words_sub, state.todayWords.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }

        item {
            if (state.todayWords.isEmpty()) {
                Text(
                    stringResource(R.string.home_loading_words),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 40.dp)
                )
            } else {
                TodayWordsPager(state, viewModel, onOpenWordDetail)
            }
        }

        item {
            QuizRow(state, onOpenQuiz)
        }

        if (state.wordsDueForRevision > 0) {
            item {
                LinkRow(
                    icon = Icons.Filled.Replay,
                    title = stringResource(R.string.home_smart_revision),
                    subtitle = stringResource(R.string.home_revise_count, state.wordsDueForRevision),
                    onClick = onOpenRevision
                )
            }
        }

        state.idiomOfDay?.let { idiom ->
            item {
                WordSlip(
                    word = idiom,
                    label = stringResource(R.string.home_idiom_of_day),
                    languageCode = state.languageCode,
                    isSaved = idiom.id in state.savedIds,
                    isLearned = idiom.id in state.learnedIds,
                    onOpen = { onOpenWordDetail(idiom.id) },
                    onListen = { viewModel.speak(idiom) },
                    onToggleSave = { viewModel.toggleSave(idiom) },
                    onMarkLearned = { viewModel.markLearned(idiom) },
                    compact = true
                )
            }
        }

        state.phrasalVerbOfDay?.let { phrasal ->
            item {
                WordSlip(
                    word = phrasal,
                    label = stringResource(
                        if (phrasal.isVerbPreposition) R.string.home_verb_preposition_of_day else R.string.home_phrasal_verb_of_day
                    ),
                    languageCode = state.languageCode,
                    isSaved = phrasal.id in state.savedIds,
                    isLearned = phrasal.id in state.learnedIds,
                    onOpen = { onOpenWordDetail(phrasal.id) },
                    onListen = { viewModel.speak(phrasal) },
                    onToggleSave = { viewModel.toggleSave(phrasal) },
                    onMarkLearned = { viewModel.markLearned(phrasal) },
                    compact = true
                )
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            SectionTitle(stringResource(R.string.home_more_title))
        }
        item {
            Column {
                LinkRow(Icons.AutoMirrored.Filled.MenuBook, stringResource(R.string.home_flashcards), stringResource(R.string.practice_flashcards_subtitle), onOpenFlashcards)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LinkRow(Icons.Filled.Extension, stringResource(R.string.home_word_games), stringResource(R.string.practice_games_subtitle), onOpenGames)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LinkRow(Icons.Filled.Image, stringResource(R.string.picture_title), stringResource(R.string.picture_hint), onOpenVisual)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LinkRow(Icons.Filled.AccountTree, stringResource(R.string.home_roots), stringResource(R.string.roots_intro), onOpenRoots)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LinkRow(Icons.Filled.AutoStories, stringResource(R.string.home_story), null, onOpenStory)
            }
        }
    }
}

@Composable
private fun HeaderRow(state: HomeUiState, onOpenSettings: () -> Unit) {
    val greeting = when (LocalTime.now().hour) {
        in 0..11 -> R.string.home_greeting_morning
        in 12..16 -> R.string.home_greeting_afternoon
        else -> R.string.home_greeting_evening
    }
    val date = state.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(Locale(state.languageCode)))
    Column(Modifier.padding(top = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LogoMark(size = 34.dp)
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, fontFamily = WordFont, modifier = Modifier.weight(1f))
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.home_settings))
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(date, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(greeting), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.home_streak_days, state.currentStreak), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.width(18.dp))
            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.home_xp_total, state.totalXp), style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(
                R.string.home_daily_goal_progress,
                state.wordsLearnedToday.coerceAtMost(state.dailyGoalWords),
                state.dailyGoalWords
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { if (state.dailyGoalWords == 0) 0f else (state.wordsLearnedToday.toFloat() / state.dailyGoalWords).coerceIn(0f, 1f) },
            color = MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth().height(6.dp)
        )
        Spacer(Modifier.height(6.dp))
    }
}

/**
 * The signature interaction: today's words are slips you turn like dictionary pages. Each swipe
 * tilts the slip as it leaves and gives a small tick under the thumb when the next one settles.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TodayWordsPager(state: HomeUiState, viewModel: HomeViewModel, onOpen: (Int) -> Unit) {
    val words = state.todayWords
    val pager = rememberPagerState(pageCount = { words.size })
    val haptics = LocalHapticFeedback.current
    val reduced = LocalReducedAnimations.current
    LaunchedEffect(pager.settledPage) {
        if (pager.settledPage > 0) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    val label = stringResource(R.string.home_word_of_day)
    val otherLabel = stringResource(R.string.home_today_words_title)
    Column {
        HorizontalPager(state = pager, pageSpacing = 12.dp, contentPadding = PaddingValues(end = if (words.size > 1) 28.dp else 0.dp)) { page ->
            val word = words[page]
            val offset = (pager.currentPage - page) + pager.currentPageOffsetFraction
            WordSlip(
                word = word,
                label = if (page == 0) label else "$otherLabel  ${page + 1}/${words.size}",
                languageCode = state.languageCode,
                isSaved = word.id in state.savedIds,
                isLearned = word.id in state.learnedIds,
                onOpen = { onOpen(word.id) },
                onListen = { viewModel.speak(word) },
                onToggleSave = { viewModel.toggleSave(word) },
                onMarkLearned = { viewModel.markLearned(word) },
                modifier = Modifier.graphicsLayer {
                    if (!reduced) {
                        val f = offset.coerceIn(-1f, 1f)
                        rotationZ = f * 2.5f
                        rotationY = f * -8f
                        cameraDistance = 14f * density
                        val s = 1f - 0.04f * f.absoluteValue
                        scaleX = s; scaleY = s
                        alpha = 1f - 0.25f * f.absoluteValue
                    }
                }
            )
        }
        if (words.size > 1) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                words.indices.forEach { i ->
                    Box(
                        Modifier
                            .padding(end = 6.dp)
                            .size(if (i == pager.currentPage) 10.dp else 7.dp)
                            .background(
                                if (i == pager.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                CircleShape
                            )
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.home_swipe_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun QuizRow(state: HomeUiState, onOpenQuiz: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.clickable(onClick = onOpenQuiz).padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.quiz_daily_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(
                    state.quizDoneToday?.let { (right, total) -> stringResource(R.string.quiz_result_line, right, total) }
                        ?: stringResource(R.string.home_quiz_ready),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Button(onClick = onOpenQuiz) { Text(stringResource(R.string.home_daily_quiz)) }
        }
    }
}

@Composable
private fun ReviewNote(level: EnglishLevel, onClose: () -> Unit) {
    val name: @Composable (EnglishLevel) -> String = {
        stringResource(
            when (it) {
                EnglishLevel.BEGINNER -> R.string.level_beginner_short
                EnglishLevel.INTERMEDIATE -> R.string.level_intermediate_short
                EnglishLevel.ADVANCED -> R.string.level_advanced_short
            }
        )
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.home_review_day, name(level)),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_done)) }
        }
    }
}

@Composable
private fun LinkRow(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
