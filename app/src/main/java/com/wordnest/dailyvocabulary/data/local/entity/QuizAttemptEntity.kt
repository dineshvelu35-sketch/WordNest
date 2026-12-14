package com.wordnest.dailyvocabulary.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val xpEarned: Int,
    val isTimedMode: Boolean,
    val completedAt: Long
)
