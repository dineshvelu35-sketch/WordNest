package com.wordnest.dailyvocabulary.data.local.entity

import androidx.room.Entity

/** One row per unlocked badge. Badge thresholds themselves live in code
 *  (domain/gamification/Badges.kt) so unlocking stays a pure function of the
 *  user's stats rather than duplicated, driftable state. */
@Entity(tableName = "achievements", primaryKeys = ["badgeId"])
data class AchievementEntity(
    val badgeId: String,
    val unlockedAt: Long
)
