package com.wordnest.dailyvocabulary.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Backs the "Mistake Book" module (section 13): words answered incorrectly anywhere. */
@Entity(tableName = "mistakes")
data class MistakeEntity(
    @PrimaryKey val wordId: Int,
    val missCount: Int = 1,
    val lastMissedAt: Long
)
