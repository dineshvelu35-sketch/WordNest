package com.wordnest.dailyvocabulary.domain.daily

/**
 * Deterministic "of the day" selection for the Idiom / Phrasal Verb of the Day cards:
 * the same item all day, advancing by one each day and cycling only after every item
 * has been shown. Pure, so it is unit-tested on the JVM.
 */
object DailyPick {
    fun <T> pick(itemsInStableOrder: List<T>, epochDay: Long): T? {
        if (itemsInStableOrder.isEmpty()) return null
        return itemsInStableOrder[Math.floorMod(epochDay, itemsInStableOrder.size.toLong()).toInt()]
    }

    /**
     * [n] consecutive items starting at a position that advances by [n] each day, so every
     * item appears before any repeats (Daily 5 Words). Returns fewer than [n] only when the list is shorter.
     */
    fun <T> pickN(itemsInStableOrder: List<T>, epochDay: Long, n: Int): List<T> {
        if (itemsInStableOrder.isEmpty()) return emptyList()
        val size = itemsInStableOrder.size
        val count = minOf(n, size)
        val start = Math.floorMod(epochDay * n, size.toLong()).toInt()
        return List(count) { itemsInStableOrder[(start + it) % size] }
    }
}
