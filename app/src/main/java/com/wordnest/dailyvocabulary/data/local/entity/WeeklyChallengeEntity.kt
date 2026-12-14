package com.wordnest.dailyvocabulary.data.local.entity

import androidx.room.Entity

/**
 * One row per ISO week, guarding the one-time +100 XP weekly-challenge bonus
 * (section 14). The challenge itself — "learn at least 7x your daily goal
 * this week" — is evaluated by domain/gamification/GamificationEngine from
 * [DailyActivityEntity] rows; this table only remembers whether the bonus
 * was already paid out for a given week.
 */
@Entity(tableName = "weekly_challenge", primaryKeys = ["weekStartIso"])
data class WeeklyChallengeEntity(
    val weekStartIso: String, // yyyy-MM-dd of the week's Monday
    val bonusAwarded: Boolean = false
)
