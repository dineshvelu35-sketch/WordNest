package com.wordnest.dailyvocabulary.domain.roots

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

class RootMatcherTest {
    @Test fun containsMatch() = assertTrue(RootMatcher.matches("Inspect", "spect"))
    @Test fun alternativesMatch() {
        assertTrue(RootMatcher.matches("describe", "scrib|script"))
        assertTrue(RootMatcher.matches("manuscript", "scrib|script"))
    }
    @Test fun prefixAnchor() {
        assertTrue(RootMatcher.matches("malice", "^mal"))
        assertFalse(RootMatcher.matches("animal", "^mal"))
    }
    @Test fun suffixAnchor() {
        assertTrue(RootMatcher.matches("biology", "logy$"))
        assertFalse(RootMatcher.matches("logyx", "logy$"))
    }
    @Test fun multiWordHeadwordsAreIgnored() = assertFalse(RootMatcher.matches("look after", "look"))
    @Test fun wordsForSortsAndExcludes() {
        val r = RootMatcher.wordsFor("port", listOf("transport", "airport", "portion", "report"), setOf("portion"))
        assertEquals(listOf("airport", "report", "transport"), r)
    }
}
