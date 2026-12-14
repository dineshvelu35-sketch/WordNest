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
}
