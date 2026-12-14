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
}
