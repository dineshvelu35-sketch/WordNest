package com.wordnest.dailyvocabulary.domain.srs

import com.wordnest.dailyvocabulary.data.local.entity.MasteryStatus
import com.wordnest.dailyvocabulary.data.local.entity.UserWordProgressEntity
import java.util.concurrent.TimeUnit

/**
 * Pure, Android-free spaced-repetition logic (section 11 of the master spec):
 * configurable 1/3/7/14/30/60-day intervals, incorrect answers resurface
 * sooner, correct answers push the word further out, and the five mastery
 * buckets (new/learning/needs_revision/familiar/mastered) fall out of where
 * a word sits in that cycle.
 *
 * Being pure functions of (progress, now) -> progress — no database or
 * Android framework calls — this is the one piece of the app you *can*
 * meaningfully unit-test with plain JUnit even without an emulator; see
 * docs/TESTING_REPORT.md.
 */
object SpacedRepetitionEngine {

    /** Days between reviews at each step, in order — see section 11 of the spec. */
    val REVISION_INTERVALS_DAYS = listOf(1, 3, 7, 14, 30, 60)

    private val LAST_INTERVAL_INDEX = REVISION_INTERVALS_DAYS.lastIndex

    /** A correct answer: push the interval forward and re-classify the word. */
    fun onCorrectAnswer(progress: UserWordProgressEntity, nowMillis: Long): UserWordProgressEntity {
        val nextIntervalIndex = (progress.intervalIndex + 1).coerceAtMost(LAST_INTERVAL_INDEX)
        val consecutiveCorrect = progress.consecutiveCorrect + 1
        val status = when {
            nextIntervalIndex == LAST_INTERVAL_INDEX && consecutiveCorrect >= 2 -> MasteryStatus.MASTERED
            nextIntervalIndex >= 3 -> MasteryStatus.FAMILIAR
            else -> MasteryStatus.LEARNING
        }
        return progress.copy(
            status = status,
            correctCount = progress.correctCount + 1,
            consecutiveCorrect = consecutiveCorrect,
            intervalIndex = nextIntervalIndex,
            lastReviewedAt = nowMillis,
            nextReviewAt = nowMillis + daysToMillis(REVISION_INTERVALS_DAYS[nextIntervalIndex])
        )
    }

    /**
     * Flashcard "Hard" response (section 10): counted as a correct recall —
     * the word was not forgotten — but, unlike [onCorrectAnswer], the review
     * interval does not advance: the same spacing is repeated rather than
     * stretched further, since recall took visible effort.
     */
    fun onHardAnswer(progress: UserWordProgressEntity, nowMillis: Long): UserWordProgressEntity {
        val consecutiveCorrect = progress.consecutiveCorrect + 1
        return progress.copy(
            status = if (progress.intervalIndex >= 3) MasteryStatus.FAMILIAR else MasteryStatus.LEARNING,
            correctCount = progress.correctCount + 1,
            consecutiveCorrect = consecutiveCorrect,
            lastReviewedAt = nowMillis,
            nextReviewAt = nowMillis + daysToMillis(REVISION_INTERVALS_DAYS[progress.intervalIndex])
        )
    }

    /**
     * Flashcard "Easy" response (section 10): recall was immediate, so the
     * interval advances two steps instead of one (capped at the longest
     * interval, same as [onCorrectAnswer]) rather than double-counting
     * [UserWordProgressEntity.correctCount] by calling [onCorrectAnswer] twice.
     */
    fun onEasyAnswer(progress: UserWordProgressEntity, nowMillis: Long): UserWordProgressEntity {
        val nextIntervalIndex = (progress.intervalIndex + 2).coerceAtMost(LAST_INTERVAL_INDEX)
        val consecutiveCorrect = progress.consecutiveCorrect + 1
        val status = when {
            nextIntervalIndex == LAST_INTERVAL_INDEX -> MasteryStatus.MASTERED
            nextIntervalIndex >= 3 -> MasteryStatus.FAMILIAR
            else -> MasteryStatus.LEARNING
        }
        return progress.copy(
            status = status,
            correctCount = progress.correctCount + 1,
            consecutiveCorrect = consecutiveCorrect,
            intervalIndex = nextIntervalIndex,
            lastReviewedAt = nowMillis,
            nextReviewAt = nowMillis + daysToMillis(REVISION_INTERVALS_DAYS[nextIntervalIndex])
        )
    }

    /** An incorrect answer: reset to the shortest interval so it resurfaces soon (section 11). */
    fun onIncorrectAnswer(progress: UserWordProgressEntity, nowMillis: Long): UserWordProgressEntity {
        return progress.copy(
            status = MasteryStatus.NEEDS_REVISION,
            incorrectCount = progress.incorrectCount + 1,
            consecutiveCorrect = 0,
            intervalIndex = 0,
            lastReviewedAt = nowMillis,
            nextReviewAt = nowMillis + daysToMillis(REVISION_INTERVALS_DAYS[0])
        )
    }

    /**
     * The "Mark as learned" button (section 4) is a manual, explicit action,
     * independent of the SRS cycle. If the word has no SRS history yet, this
     * also starts it on the revision cycle; if it's already in progress, it
     * only sets the learned flag/timestamp without disturbing that state.
     */
    fun markLearned(progress: UserWordProgressEntity, nowMillis: Long): UserWordProgressEntity {
        val startingRevisionCycle = progress.status == MasteryStatus.NEW
        return progress.copy(
            status = if (startingRevisionCycle) MasteryStatus.LEARNING else progress.status,
            intervalIndex = if (startingRevisionCycle) 0 else progress.intervalIndex,
            nextReviewAt = progress.nextReviewAt
                ?: (nowMillis + daysToMillis(REVISION_INTERVALS_DAYS[0])),
            isLearned = true,
            learnedAt = progress.learnedAt ?: nowMillis
        )
    }

    /**
     * The status to *display*: a word whose scheduled review has passed reads
     * as "needs revision" even if the last answer that put it there was
     * correct — the stored [UserWordProgressEntity.status] only reflects the
     * last answer's outcome, not the passage of time since.
     */
    fun effectiveStatus(progress: UserWordProgressEntity, nowMillis: Long): String {
        if (progress.status == MasteryStatus.MASTERED) return MasteryStatus.MASTERED
        val dueAt = progress.nextReviewAt ?: return progress.status
        return if (dueAt <= nowMillis) MasteryStatus.NEEDS_REVISION else progress.status
    }

    private fun daysToMillis(days: Int): Long = TimeUnit.DAYS.toMillis(days.toLong())
}
