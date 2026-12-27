package com.elt7.leitor.util

data class SearchMatch(
    val start: Int,
    val end: Int,
)

class TextSearch {
    var query: String = ""
        private set
    var matches: List<SearchMatch> = emptyList()
        private set
    var currentIndex: Int = -1
        private set

    val matchCount: Int get() = matches.size

    val currentMatch: SearchMatch?
        get() = matches.getOrNull(currentIndex)

    /** 1-based position for UI, or 0 when there is no active match. */
    val displayIndex: Int
        get() = if (currentIndex >= 0) currentIndex + 1 else 0

    fun search(text: String, rawQuery: String): List<SearchMatch> {
        query = rawQuery
        matches = findMatches(text, rawQuery)
        currentIndex = if (matches.isEmpty()) -1 else 0
        return matches
    }

    fun next(): SearchMatch? {
        if (matches.isEmpty()) return null
        currentIndex = (currentIndex + 1) % matches.size
        return currentMatch
    }

    fun previous(): SearchMatch? {
        if (matches.isEmpty()) return null
        currentIndex = if (currentIndex <= 0) matches.lastIndex else currentIndex - 1
        return currentMatch
    }

    fun clear() {
        query = ""
        matches = emptyList()
        currentIndex = -1
    }

    companion object {
        fun findMatches(text: String, rawQuery: String): List<SearchMatch> {
            val needle = rawQuery
            if (needle.isEmpty() || text.isEmpty()) return emptyList()
            val haystack = text.lowercase()
            val lowered = needle.lowercase()
            val result = ArrayList<SearchMatch>()
            var from = 0
            val step = lowered.length.coerceAtLeast(1)
            while (from <= haystack.length - lowered.length) {
                val index = haystack.indexOf(lowered, from)
                if (index < 0) break
                result.add(SearchMatch(index, index + lowered.length))
                from = index + step
            }
            return result
        }
    }
}
