package com.wordnest.dailyvocabulary.domain.daily

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DailyPickTest {
    private val items = listOf("a", "b", "c")

    @Test fun sameDayGivesSameItem() = assertEquals(DailyPick.pick(items, 20_000), DailyPick.pick(items, 20_000))

    @Test fun consecutiveDaysCoverEveryItemBeforeRepeating() {
        val seen = (0L until 3L).map { DailyPick.pick(items, 20_000 + it) }
        assertEquals(items.toSet(), seen.toSet())
        assertEquals(seen[0], DailyPick.pick(items, 20_003))
    }

    @Test fun emptyListAndNegativeDaysAreSafe() {
        assertNull(DailyPick.pick(emptyList<String>(), 5))
        assertEquals("c", DailyPick.pick(items, -1))
    }

    @Test fun pickNCoversEveryItemBeforeRepeating() {
        val items = (1..365).toList()
        val seen = HashSet<Int>()
        for (day in 0L until 73L) {
            val picks = DailyPick.pickN(items, 20000L + day, 5)
            assertEquals(5, picks.size)
            seen.addAll(picks)
        }
        assertEquals(365, seen.size)
    }

    @Test fun pickNHandlesShortAndEmptyLists() {
        assertEquals(emptyList<Int>(), DailyPick.pickN(emptyList<Int>(), 5L, 5))
        assertEquals(3, DailyPick.pickN(listOf(1, 2, 3), 5L, 5).size)
    }
}
