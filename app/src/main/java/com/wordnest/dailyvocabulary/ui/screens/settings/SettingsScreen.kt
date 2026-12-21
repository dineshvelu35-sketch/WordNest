package com.wordnest.dailyvocabulary.ui.screens.settings

import androidx.compose.material.icons.automirrored.filled.ArrowBack

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.data.prefs.DailyGoal
import com.wordnest.dailyvocabulary.data.prefs.EnglishLevel
import com.wordnest.dailyvocabulary.data.prefs.ThemeMode
import com.wordnest.dailyvocabulary.notifications.ReminderType
import com.wordnest.dailyvocabulary.ui.util.AppLinks
import com.wordnest.dailyvocabulary.ui.util.ShareActions
import androidx.compose.foundation.clickable
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SettingsDialog { NONE, LANGUAGE, THEME, GOAL, LEVEL, PRIVACY, ABOUT, RESET_CONFIRM, RESTORE_RESULT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var timeFor by remember { mutableStateOf<ReminderType?>(null) }
    var dialog by remember { mutableStateOf(SettingsDialog.NONE) }
    var restoreMessage by remember { mutableStateOf("") }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val json = viewModel.buildBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                val success = text != null && viewModel.restoreFromBackupJson(text)
                restoreMessage = context.getString(
                    if (success) R.string.settings_restore_success else R.string.settings_restore_failure
                )
                dialog = SettingsDialog.RESTORE_RESULT
            }
        }
    }

    val translator = com.wordnest.dailyvocabulary.ui.LocalAppContainer.current.translationRepository
    val packStates by translator.states.collectAsState()
    androidx.compose.runtime.LaunchedEffect(settings.languageCode) {
        if (settings.languageCode != "en") translator.refreshState(settings.languageCode)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onBack) {
                        androidx.compose.material3.Icon(
                            androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding)) {
            item {
                SettingsRow(
                    title = stringResource(R.string.settings_language),
                    value = languageDisplayName(settings.languageCode),
                    onClick = { dialog = SettingsDialog.LANGUAGE }
                )
                if (settings.languageCode != "en") {
                    val packState = packStates[settings.languageCode]
                    SettingsRow(
                        title = stringResource(R.string.settings_language_pack),
                        value = stringResource(
                            when (packState) {
                                com.wordnest.dailyvocabulary.data.repository.LanguagePackState.READY -> R.string.settings_pack_ready
                                com.wordnest.dailyvocabulary.data.repository.LanguagePackState.DOWNLOADING -> R.string.settings_pack_downloading
                                com.wordnest.dailyvocabulary.data.repository.LanguagePackState.FAILED -> R.string.settings_pack_failed
                                else -> R.string.settings_pack_missing
                            }
                        ),
                        onClick = { coroutineScope.launch { translator.ensurePack(settings.languageCode) } }
                    )
                }
                SettingsRow(
                    title = stringResource(R.string.settings_english_level),
                    value = levelDisplayName(settings.englishLevel),
                    onClick = { dialog = SettingsDialog.LEVEL }
                )
                SettingsRow(
                    title = stringResource(R.string.settings_daily_goal),
                    value = goalDisplayName(settings.dailyGoal),
                    onClick = { dialog = SettingsDialog.GOAL }
                )
                SettingsRow(
                    title = stringResource(R.string.settings_theme),
                    value = themeDisplayName(settings.themeMode),
                    onClick = { dialog = SettingsDialog.THEME }
                )
                HorizontalDivider()
            }

            item {
                SectionTitle(stringResource(R.string.settings_section_reminders))
                val n = settings.notifications
                ReminderRow(
                    title = stringResource(R.string.settings_notif_morning),
                    hour = n.morningHour, minute = n.morningMinute, checked = n.morningEnabled,
                    onCheckedChange = { viewModel.setMorningReminder(it, n.morningHour, n.morningMinute) },
                    onPickTime = { timeFor = ReminderType.MORNING }
                )
                ReminderRow(
                    title = stringResource(R.string.settings_notif_evening),
                    hour = n.eveningHour, minute = n.eveningMinute, checked = n.eveningEnabled,
                    onCheckedChange = { viewModel.setEveningReminder(it, n.eveningHour, n.eveningMinute) },
                    onPickTime = { timeFor = ReminderType.EVENING }
                )
                ReminderRow(
                    title = stringResource(R.string.settings_notif_quiz),
                    hour = n.quizHour, minute = n.quizMinute, checked = n.quizReminderEnabled,
                    onCheckedChange = viewModel::setQuizReminderEnabled,
                    onPickTime = { timeFor = ReminderType.QUIZ }
                )
                ReminderRow(
                    title = stringResource(R.string.settings_notif_streak),
                    hour = n.streakHour, minute = n.streakMinute, checked = n.streakReminderEnabled,
                    onCheckedChange = viewModel::setStreakReminderEnabled,
                    onPickTime = { timeFor = ReminderType.STREAK }
                )
                HorizontalDivider()
            }

            item {
                SwitchRow(
                    title = stringResource(R.string.settings_reduced_animations),
                    checked = settings.reducedAnimations,
                    onCheckedChange = viewModel::setReducedAnimations
                )
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.settings_font_size), style = MaterialTheme.typography.bodyLarge)
                    Slider(
                        value = settings.fontScale,
                        onValueChange = viewModel::setFontScale,
                        valueRange = 0.85f..1.3f,
                        steps = 2
                    )
                }
                HorizontalDivider()
            }

            item {
                SettingsRow(
                    title = stringResource(R.string.settings_backup),
                    value = null,
                    onClick = { backupLauncher.launch("wordnest_backup.json") }
                )
                SettingsRow(
                    title = stringResource(R.string.settings_restore),
                    value = null,
                    onClick = { restoreLauncher.launch(arrayOf("application/json")) }
                )
                SettingsRow(
                    title = stringResource(R.string.settings_reset_progress),
                    value = null,
                    onClick = { dialog = SettingsDialog.RESET_CONFIRM }
                )
                HorizontalDivider()
            }

            item {
                SectionTitle(stringResource(R.string.settings_section_more))
                SettingsRow(
                    title = stringResource(R.string.settings_refer_friend),
                    value = null,
                    subtitle = stringResource(R.string.settings_refer_friend_sub),
                    onClick = {
                        ShareActions.shareText(context, context.getString(R.string.refer_text, AppLinks.getAppUrl))
                    }
                )
                SettingsRow(
                    title = stringResource(R.string.settings_explore_more),
                    value = null,
                    subtitle = stringResource(R.string.settings_explore_more_sub),
                    onClick = { AppLinks.openMoreApps(context) }
                )
                HorizontalDivider()
            }

            item {
                SettingsRow(
                    title = stringResource(R.string.settings_privacy_policy),
                    value = null,
                    onClick = { dialog = SettingsDialog.PRIVACY }
                )
                SettingsRow(
                    title = stringResource(R.string.settings_about),
                    value = null,
                    onClick = { dialog = SettingsDialog.ABOUT }
                )
            }
        }
    }

    when (dialog) {
        SettingsDialog.LANGUAGE -> SingleChoiceDialog(
            title = stringResource(R.string.settings_language),
            options = listOf("en" to "English", "ta" to "தமிழ்", "te" to "తెలుగు", "hi" to "हिन्दी"),
            selected = settings.languageCode,
            onSelect = { viewModel.setLanguage(it); dialog = SettingsDialog.NONE },
            onDismiss = { dialog = SettingsDialog.NONE }
        )
        SettingsDialog.LEVEL -> SingleChoiceDialog(
            title = stringResource(R.string.settings_english_level),
            options = EnglishLevel.entries.map { it to levelDisplayName(it) },
            selected = settings.englishLevel,
            onSelect = { viewModel.setEnglishLevel(it); dialog = SettingsDialog.NONE },
            onDismiss = { dialog = SettingsDialog.NONE }
        )
        SettingsDialog.GOAL -> SingleChoiceDialog(
            title = stringResource(R.string.settings_daily_goal),
            options = DailyGoal.entries.map { it to goalDisplayName(it) },
            selected = settings.dailyGoal,
            onSelect = { viewModel.setDailyGoal(it); dialog = SettingsDialog.NONE },
            onDismiss = { dialog = SettingsDialog.NONE }
        )
        SettingsDialog.THEME -> SingleChoiceDialog(
            title = stringResource(R.string.settings_theme),
            options = ThemeMode.entries.map { it to themeDisplayName(it) },
            selected = settings.themeMode,
            onSelect = { viewModel.setThemeMode(it); dialog = SettingsDialog.NONE },
            onDismiss = { dialog = SettingsDialog.NONE }
        )
        SettingsDialog.PRIVACY -> InfoDialog(
            title = stringResource(R.string.settings_privacy_policy),
            body = stringResource(R.string.settings_privacy_policy_body),
            onDismiss = { dialog = SettingsDialog.NONE }
        )
        SettingsDialog.ABOUT -> InfoDialog(
            title = stringResource(R.string.settings_about),
            body = stringResource(R.string.settings_version, "2.0.0") + "\n\n" +
                stringResource(R.string.settings_about_body) + "\n\n" +
                stringResource(R.string.settings_credits),
            onDismiss = { dialog = SettingsDialog.NONE }
        )
        SettingsDialog.RESET_CONFIRM -> AlertDialog(
            onDismissRequest = { dialog = SettingsDialog.NONE },
            title = { com.wordnest.dailyvocabulary.ui.theme.KeepOwnColours(); Text(stringResource(R.string.settings_reset_progress_confirm_title)) },
            text = { Text(stringResource(R.string.settings_reset_progress_confirm_body)) },
            confirmButton = {
                TextButton(onClick = { viewModel.resetProgress(); dialog = SettingsDialog.NONE }) {
                    Text(stringResource(R.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { dialog = SettingsDialog.NONE }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
        SettingsDialog.RESTORE_RESULT -> InfoDialog(
            title = stringResource(R.string.settings_restore),
            body = restoreMessage,
            onDismiss = { dialog = SettingsDialog.NONE }
        )
        SettingsDialog.NONE -> Unit
    }

    timeFor?.let { type ->
        val n = settings.notifications
        val (hour, minute) = ReminderType.hourAndMinute(type, n)
        ReminderTimeDialog(
            hour = hour,
            minute = minute,
            onConfirm = { h, m -> viewModel.setReminderTime(type, h, m); timeFor = null },
            onDismiss = { timeFor = null }
        )
    }
}

@Composable
private fun SettingsRow(title: String, value: String?, onClick: () -> Unit, subtitle: String? = null) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                subtitle?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            value?.let { Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 12.dp)) }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp)
    )
}

/** 12-hour clock text, e.g. "7:00 AM". */
private fun clockText(hour: Int, minute: Int): String =
    "%d:%02d %s".format(if (hour % 12 == 0) 12 else hour % 12, minute, if (hour < 12) "AM" else "PM")

/** One reminder: tap the row to change its time, use the switch to turn it on or off. */
@Composable
private fun ReminderRow(
    title: String,
    hour: Int,
    minute: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onPickTime: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth()
            .clickable(onClick = onPickTime)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                clockText(hour, minute),
                style = MaterialTheme.typography.titleMedium,
                color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(hour: Int, minute: Int, onConfirm: (Int, Int) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { com.wordnest.dailyvocabulary.ui.theme.KeepOwnColours(); Text(stringResource(R.string.settings_reminder_time)) },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) { Text(stringResource(R.string.action_done)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun <T> SingleChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { com.wordnest.dailyvocabulary.ui.theme.KeepOwnColours(); Text(title) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        Modifier.fillMaxWidth()
                            .selectable(selected = value == selected, role = Role.RadioButton, onClick = { onSelect(value) })
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = value == selected, onClick = null)
                        Text(label, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_done)) }
        }
    )
}

@Composable
private fun InfoDialog(title: String, body: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { com.wordnest.dailyvocabulary.ui.theme.KeepOwnColours(); Text(title) },
        text = { Text(body) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_done)) } }
    )
}

@Composable
private fun languageDisplayName(code: String): String = when (code) {
    "ta" -> "தமிழ்"
    "te" -> "తెలుగు"
    "hi" -> "हिन्दी"
    else -> "English"
}

@Composable
private fun levelDisplayName(level: EnglishLevel): String = stringResource(
    when (level) {
        EnglishLevel.BEGINNER -> R.string.onboarding_level_beginner
        EnglishLevel.INTERMEDIATE -> R.string.onboarding_level_intermediate
        EnglishLevel.ADVANCED -> R.string.onboarding_level_advanced
    }
)

@Composable
private fun goalDisplayName(goal: DailyGoal): String = stringResource(
    when (goal) {
        DailyGoal.CASUAL -> R.string.onboarding_goal_casual
        DailyGoal.REGULAR -> R.string.onboarding_goal_regular
        DailyGoal.RECOMMENDED -> R.string.onboarding_goal_recommended
        DailyGoal.INTENSIVE -> R.string.onboarding_goal_intensive
    }
)

@Composable
private fun themeDisplayName(mode: ThemeMode): String = stringResource(
    when (mode) {
        ThemeMode.LIGHT -> R.string.settings_theme_light
        ThemeMode.DARK -> R.string.settings_theme_dark
        ThemeMode.SYSTEM -> R.string.settings_theme_system
    }
)
