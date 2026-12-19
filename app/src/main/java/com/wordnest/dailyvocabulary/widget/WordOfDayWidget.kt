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
import kotlinx.coroutines.flow.first
import com.wordnest.dailyvocabulary.MainActivity
import com.wordnest.dailyvocabulary.WordNestApp

/**
 * Compact Word of the Day widget. Uses fixed brand colors (not system
 * dynamic colors) so it never follows Force Dark / system theme (spec s21).
 * Only this one widget is implemented; the goal and streak widgets listed
 * in the spec are not built yet.
 */
class WordOfDayWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as WordNestApp).container
        val settings = container.preferencesRepository.settings.first()
        val word = runCatching { container.dailyContentRepository.today().wordOfDay }.getOrNull()

        provideContent {
            val open = actionStartActivity(Intent(context, MainActivity::class.java))
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color(0xFF4A17B3)))
                    .padding(14.dp)
                    .clickable(open)
            ) {
                Text(
                    text = context.getString(com.wordnest.dailyvocabulary.R.string.home_word_of_day),
                    style = TextStyle(color = ColorProvider(Color(0xFFE0DEFF)), fontSize = 11.sp)
                )
                Text(
                    text = word?.word ?: context.getString(com.wordnest.dailyvocabulary.R.string.app_name),
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                if (word != null) {
                    Text(
                        text = word.meaningFor(settings.languageCode),
                        maxLines = 3,
                        style = TextStyle(color = ColorProvider(Color.White), fontSize = 13.sp)
                    )
                }
            }
        }
    }
}

class WordOfDayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WordOfDayWidget()
}
