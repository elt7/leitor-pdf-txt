package com.elt7.leitor

import com.elt7.leitor.util.TextSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextSearchTest {

    @Test
    fun findsCaseInsensitiveMatches() {
        val matches = TextSearch.findMatches("Olá olá OLÁ mundo", "olá")
        assertEquals(3, matches.size)
        assertEquals(0, matches[0].start)
        assertEquals(4, matches[1].start)
        assertEquals(8, matches[2].start)
    }

    @Test
    fun emptyQueryYieldsNoMatches() {
        assertTrue(TextSearch.findMatches("texto", "").isEmpty())
        assertTrue(TextSearch.findMatches("", "a").isEmpty())
    }

    @Test
    fun navigationWrapsAround() {
        val search = TextSearch()
        search.search("aba aba aba", "aba")
        assertEquals(3, search.matchCount)
        assertEquals(1, search.displayIndex)
        assertEquals(0, search.currentMatch?.start)

        search.next()
        assertEquals(2, search.displayIndex)
        search.next()
        assertEquals(3, search.displayIndex)
        search.next()
        assertEquals(1, search.displayIndex)

        search.previous()
        assertEquals(3, search.displayIndex)
        search.previous()
        assertEquals(2, search.displayIndex)
    }

    @Test
    fun clearResetsState() {
        val search = TextSearch()
        search.search("um dois um", "um")
        search.clear()
        assertEquals(0, search.matchCount)
        assertEquals(-1, search.currentIndex)
        assertNull(search.currentMatch)
        assertEquals(0, search.displayIndex)
    }

    @Test
    fun overlappingIsNotRequiredNonOverlappingAdvance() {
        val matches = TextSearch.findMatches("aaaa", "aa")
        assertEquals(2, matches.size)
        assertEquals(0, matches[0].start)
        assertEquals(2, matches[1].start)
    }
}
