package com.wordnest.dailyvocabulary.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.wordnest.dailyvocabulary.MainActivity
import com.wordnest.dailyvocabulary.R
import com.wordnest.dailyvocabulary.WordNestApp
import java.time.LocalDate
import kotlinx.coroutines.flow.first

private val Purple = Color(0xFF635BFF)
private val Teal = Color(0xFF0F766E)
private val SoftText = Color(0xFFE0DEFF)

/**
 * Daily goal widget: words learned today against the goal set in Settings.
 * Reads the same local database as the app; fixed brand colours so it ignores system dark mode.
 */
class GoalWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as WordNestApp).container
        val goal = container.preferencesRepository.settings.first().dailyGoal.wordsPerDay
        val learned = runCatching { container.activityDao.get(LocalDate.now().toString())?.wordsLearned ?: 0 }.getOrDefault(0)
        provideContent {
            val open = actionStartActivity(Intent(context, MainActivity::class.java))
            Column(
                modifier = GlanceModifier.fillMaxSize().background(ColorProvider(Purple)).padding(14.dp).clickable(open)
            ) {
                Text(context.getString(R.string.widget_goal_label), style = TextStyle(color = ColorProvider(SoftText), fontSize = 11.sp))
                Text(
                    "$learned / $goal",
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                )
                Text(
                    context.getString(if (learned >= goal) R.string.widget_goal_done else R.string.widget_goal_keep_going),
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 13.sp)
                )
            }
        }
    }
}

class GoalWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GoalWidget()
}

/** Learning streak widget: current and longest streak in days. */
class StreakWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as WordNestApp).container
        val streak = runCatching { container.gamificationRepository.currentAndLongestStreak() }.getOrNull()
        val current = streak?.current ?: 0
        val longest = streak?.longest ?: 0
        provideContent {
            val open = actionStartActivity(Intent(context, MainActivity::class.java))
            Column(
                modifier = GlanceModifier.fillMaxSize().background(ColorProvider(Teal)).padding(14.dp).clickable(open)
            ) {
                Text(context.getString(R.string.widget_streak_label), style = TextStyle(color = ColorProvider(SoftText), fontSize = 11.sp))
                Text(
                    context.resources.getQuantityString(R.plurals.widget_streak_days, current, current),
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 26.sp, fontWeight = FontWeight.Bold)
                )
                Text(
                    context.getString(R.string.widget_streak_longest, longest),
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 13.sp)
                )
            }
        }
    }
}

class StreakWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StreakWidget()
}
