package com.wordnest.dailyvocabulary.domain.gamification

import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Pure streak math over the set of ISO (yyyy-MM-dd) dates the user did
 * *something* on (see data/local/entity/DailyActivityEntity.kt — any of
 * words learned, words reviewed or a quiz completed counts as "active").
 */
object StreakCalculator {

    private val ISO: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    data class StreakResult(val current: Int, val longest: Int)

    /**
     * @param activeDatesIso every date (any order, duplicates fine) the user was active on.
     * @param todayIso today's date, device-local — passed in rather than read here so this stays pure/testable.
     */
    fun calculate(activeDatesIso: Collection<String>, todayIso: String): StreakResult {
        if (activeDatesIso.isEmpty()) return StreakResult(0, 0)

        val days = activeDatesIso.map { LocalDate.parse(it, ISO) }.toSortedSet()
        val today = LocalDate.parse(todayIso, ISO)

        // Longest streak: scan for the longest run of consecutive days.
        var longest = 1
        var run = 1
        val sortedList = days.toList()
        for (i in 1 until sortedList.size) {
            run = if (sortedList[i] == sortedList[i - 1].plusDays(1)) run + 1 else 1
            if (run > longest) longest = run
        }

        // Current streak: walk backward from today (or yesterday, so a streak
        // isn't broken just because the user hasn't opened the app *yet* today).
        var cursor = if (days.contains(today)) today else today.minusDays(1)
        var current = 0
        while (days.contains(cursor)) {
            current++
            cursor = cursor.minusDays(1)
        }

        return StreakResult(current = current, longest = maxOf(longest, current))
    }
}
