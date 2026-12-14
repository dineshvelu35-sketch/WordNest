package com.wordnest.dailyvocabulary.domain.roots

/**
 * Finds dictionary words built from a word root. A root pattern is one or more alternatives
 * separated by "|". Each alternative matches anywhere in the word, unless it starts with "^"
 * (must begin the word) or ends with "$" (must end the word). Matching is case-insensitive and
 * only considers single-word headwords.
 */
object RootMatcher {

    fun matches(word: String, pattern: String): Boolean {
        val w = word.trim().lowercase()
        if (w.isEmpty() || w.any { it.isWhitespace() }) return false
        return pattern.split("|").any { alt ->
            val a = alt.trim().lowercase()
            when {
                a.isEmpty() -> false
                a.startsWith("^") -> w.startsWith(a.removePrefix("^"))
                a.endsWith("$") -> w.endsWith(a.removeSuffix("$"))
                else -> w.contains(a)
            }
        }
    }

    fun wordsFor(pattern: String, headwords: List<String>, excludes: Set<String> = emptySet()): List<String> {
        val skip = excludes.map { it.lowercase() }.toSet()
        return headwords.filter { it.lowercase() !in skip && matches(it, pattern) }.sortedBy { it.lowercase() }
    }
}
