package com.wordnest.dailyvocabulary.domain.srs

import com.wordnest.dailyvocabulary.data.local.entity.MasteryStatus
import com.wordnest.dailyvocabulary.data.local.entity.UserWordProgressEntity
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacedRepetitionEngineTest {
    private val now = 1_700_000_000_000L
    private fun days(d: Int) = TimeUnit.DAYS.toMillis(d.toLong())
    private val fresh = UserWordProgressEntity(wordId = 1)

    @Test fun intervalsMatchSpec() {
        assertEquals(listOf(1, 3, 7, 14, 30, 60), SpacedRepetitionEngine.REVISION_INTERVALS_DAYS)
    }

    @Test fun correctAnswersWalkThroughIntervalsAndCapAtSixty() {
        var p = fresh
        val expected = listOf(3, 7, 14, 30, 60, 60)
        expected.forEach { d ->
            p = SpacedRepetitionEngine.onCorrectAnswer(p, now)
            assertEquals(now + days(d), p.nextReviewAt)
        }
        assertEquals(MasteryStatus.MASTERED, p.status)
        assertEquals(6, p.correctCount)
    }

    @Test fun incorrectAnswerResetsToOneDayAndNeedsRevision() {
        val advanced = SpacedRepetitionEngine.onCorrectAnswer(SpacedRepetitionEngine.onCorrectAnswer(fresh, now), now)
        val p = SpacedRepetitionEngine.onIncorrectAnswer(advanced, now)
        assertEquals(MasteryStatus.NEEDS_REVISION, p.status)
        assertEquals(0, p.intervalIndex)
        assertEquals(0, p.consecutiveCorrect)
        assertEquals(1, p.incorrectCount)
        assertEquals(now + days(1), p.nextReviewAt)
    }

    @Test fun hardKeepsIntervalEasyAdvancesTwo() {
        val atTwo = fresh.copy(intervalIndex = 2)
        val hard = SpacedRepetitionEngine.onHardAnswer(atTwo, now)
        assertEquals(2, hard.intervalIndex)
        assertEquals(now + days(7), hard.nextReviewAt)
        val easy = SpacedRepetitionEngine.onEasyAnswer(atTwo, now)
        assertEquals(4, easy.intervalIndex)
        assertEquals(now + days(30), easy.nextReviewAt)
        assertEquals(1, easy.correctCount)
    }

    @Test fun markLearnedStartsCycleOnlyForNewWords() {
        val p = SpacedRepetitionEngine.markLearned(fresh, now)
        assertTrue(p.isLearned)
        assertEquals(MasteryStatus.LEARNING, p.status)
        assertEquals(now, p.learnedAt)
        val q = SpacedRepetitionEngine.markLearned(SpacedRepetitionEngine.onCorrectAnswer(fresh, now), now + 5)
        assertEquals(MasteryStatus.LEARNING, q.status)
        assertEquals(1, q.intervalIndex)
    }

    @Test fun overdueWordReadsAsNeedsRevisionUnlessMastered() {
        val p = SpacedRepetitionEngine.onCorrectAnswer(fresh, now)
        assertEquals(MasteryStatus.LEARNING, SpacedRepetitionEngine.effectiveStatus(p, now))
        assertEquals(MasteryStatus.NEEDS_REVISION, SpacedRepetitionEngine.effectiveStatus(p, now + days(4)))
        val m = p.copy(status = MasteryStatus.MASTERED)
        assertEquals(MasteryStatus.MASTERED, SpacedRepetitionEngine.effectiveStatus(m, now + days(400)))
    }
}
