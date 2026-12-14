package com.wordnest.dailyvocabulary.data.local.entity

import androidx.room.Entity

/**
 * One row per calendar day the user did *anything*. Backs the streak
 * calculation, the weekly/monthly progress charts and the consistency
 * calendar heatmap (section 15) — all computed from this table rather than
 * from separate counters, so there is a single source of truth.
 */
@Entity(tableName = "daily_activity", primaryKeys = ["dateIso"])
data class DailyActivityEntity(
    val dateIso: String, // yyyy-MM-dd, device-local
    val wordsLearned: Int = 0,
    val wordsReviewed: Int = 0,
    val quizzesCompleted: Int = 0,
    val xpEarned: Int = 0,
    /** Guards the one-time +50 XP "daily goal complete" bonus (section 14) so
     *  it can't be re-awarded by, say, unmarking and re-marking a word learned. */
    val dailyGoalBonusAwarded: Boolean = false
)
