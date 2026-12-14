package com.wordnest.dailyvocabulary.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** The five mastery buckets from section 11 of the spec. */
object MasteryStatus {
    const val NEW = "new"
    const val LEARNING = "learning"
    const val NEEDS_REVISION = "needs_revision"
    const val FAMILIAR = "familiar"
    const val MASTERED = "mastered"
}

/**
 * Per-word learning state driving the spaced-repetition engine
 * (domain/srs/SpacedRepetitionEngine.kt). One row per word the user has ever
 * interacted with; words never touched simply have no row here (treated as
 * [MasteryStatus.NEW]).
 */
@Entity(tableName = "word_progress")
data class UserWordProgressEntity(
    @PrimaryKey val wordId: Int,
    val status: String = MasteryStatus.NEW,
    val correctCount: Int = 0,
    val incorrectCount: Int = 0,
    val consecutiveCorrect: Int = 0,
    val intervalIndex: Int = 0,
    val lastReviewedAt: Long? = null,
    val nextReviewAt: Long? = null,
    val isLearned: Boolean = false,
    val learnedAt: Long? = null
)
