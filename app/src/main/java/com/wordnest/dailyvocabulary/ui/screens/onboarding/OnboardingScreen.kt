package com.wordnest.dailyvocabulary.ui.screens.onboarding

import androidx.compose.foundation.background

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.prefs.DailyGoal
import com.wordnest.dailyvocabulary.data.prefs.EnglishLevel

private data class LanguageOption(val code: String, val label: String)

private val LANGUAGE_OPTIONS = listOf(
    LanguageOption("en", "English"),
    LanguageOption("ta", "தமிழ் (Tamil)"),
    LanguageOption("te", "తెలుగు (Telugu)"),
    LanguageOption("hi", "हिन्दी (Hindi)")
)

private val INTRO_PAGES = listOf(
    R.string.onboarding_title_1 to R.string.onboarding_body_1,
    R.string.onboarding_title_2 to R.string.onboarding_body_2,
    R.string.onboarding_title_3 to R.string.onboarding_body_3,
    R.string.onboarding_title_4 to R.string.onboarding_body_4,
    R.string.onboarding_title_5 to R.string.onboarding_body_5
)

@Composable
fun OnboardingScreen(viewModel: OnboardingViewModel, onFinished: () -> Unit) {
    if (viewModel.isComplete) {
        onFinished()
        return
    }

    Scaffold(
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = viewModel::skip) { Text(stringResource(R.string.onboarding_skip)) }
                Button(onClick = viewModel::nextStep) {
                    Text(
                        if (viewModel.step == OnboardingStep.REMINDER_TIME) {
                            stringResource(R.string.onboarding_get_started)
                        } else {
                            stringResource(R.string.onboarding_next)
                        }
                    )
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp)) {
            LinearProgressIndicator(
                progress = { (viewModel.step.ordinal + 1) / OnboardingStep.entries.size.toFloat() },
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            )
            Spacer(Modifier.height(24.dp))

            AnimatedContent(targetState = viewModel.step, label = "onboarding_step") { step ->
                when (step) {
                    OnboardingStep.INTRO -> IntroPages()
                    OnboardingStep.LANGUAGE -> LanguageStep(viewModel)
                    OnboardingStep.LEVEL -> LevelStep(viewModel)
                    OnboardingStep.GOAL -> GoalStep(viewModel)
                    OnboardingStep.REMINDER_TIME -> ReminderTimeStep(viewModel)
                }
            }
        }
    }
}

@Composable
private fun IntroPages() {
    // A single illustrative page is shown per step advance in this simplified
    // flow (the Next button already drives step-to-step progression); showing
    // all five as a scrollable list keeps the onboarding content available
    // without needing a separate HorizontalPager dependency.
    LazyColumn(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item {
            Column {
                com.wordnest.dailyvocabulary.ui.components.LogoMark(size = 88.dp)
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall,
                    fontFamily = com.wordnest.dailyvocabulary.ui.theme.WordFont
                )
                Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(INTRO_PAGES) { (titleRes, bodyRes) ->
            Column {
                Spacer(Modifier.height(4.dp))
                androidx.compose.foundation.layout.Box(
                    Modifier.size(width = 32.dp, height = 3.dp).background(MaterialTheme.colorScheme.secondary)
                )
                Spacer(Modifier.height(8.dp))
                Text(stringResource(titleRes), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(bodyRes), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun LanguageStep(viewModel: OnboardingViewModel) {
    Column {
        Text(stringResource(R.string.onboarding_choose_language), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        LANGUAGE_OPTIONS.forEach { option ->
            SelectableRow(
                label = option.label,
                selected = viewModel.selectedLanguage == option.code,
                onClick = { viewModel.selectLanguage(option.code) }
            )
        }
    }
}

@Composable
private fun LevelStep(viewModel: OnboardingViewModel) {
    Column {
        Text(stringResource(R.string.onboarding_choose_level), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        val levels = listOf(
            EnglishLevel.BEGINNER to R.string.onboarding_level_beginner,
            EnglishLevel.INTERMEDIATE to R.string.onboarding_level_intermediate,
            EnglishLevel.ADVANCED to R.string.onboarding_level_advanced
        )
        levels.forEach { (level, labelRes) ->
            SelectableRow(
                label = stringResource(labelRes),
                selected = viewModel.selectedLevel == level,
                onClick = { viewModel.selectLevel(level) }
            )
        }
    }
}

@Composable
private fun GoalStep(viewModel: OnboardingViewModel) {
    Column {
        Text(stringResource(R.string.onboarding_choose_goal), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        val goals = listOf(
            DailyGoal.CASUAL to R.string.onboarding_goal_casual,
            DailyGoal.REGULAR to R.string.onboarding_goal_regular,
            DailyGoal.RECOMMENDED to R.string.onboarding_goal_recommended,
            DailyGoal.INTENSIVE to R.string.onboarding_goal_intensive
        )
        goals.forEach { (goal, labelRes) ->
            SelectableRow(
                label = stringResource(labelRes),
                selected = viewModel.selectedGoal == goal,
                onClick = { viewModel.selectGoal(goal) }
            )
        }
    }
}

@Composable
private fun ReminderTimeStep(viewModel: OnboardingViewModel) {
    Column {
        Text(stringResource(R.string.onboarding_choose_reminder_time), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.onboarding_reminder_time_hint), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))
        val presets = listOf(6 to 0, 6 to 30, 7 to 0, 7 to 30, 8 to 0, 8 to 30, 9 to 0)
        presets.forEach { (hour, minute) ->
            val label = "%02d:%02d %s".format(
                if (hour % 12 == 0) 12 else hour % 12, minute, if (hour < 12) "AM" else "PM"
            )
            SelectableRow(
                label = label,
                selected = viewModel.reminderHour == hour && viewModel.reminderMinute == minute,
                onClick = { viewModel.selectReminderTime(hour, minute) }
            )
        }
    }
}

@Composable
private fun SelectableRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Box(Modifier.padding(start = 8.dp)) { Text(label) }
        }
    }
}
