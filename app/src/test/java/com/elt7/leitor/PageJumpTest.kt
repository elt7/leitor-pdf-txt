package com.elt7.leitor

import com.elt7.leitor.util.PageJump
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageJumpTest {

    @Test
    fun parsesValidPageAndClamps() {
        assertEquals(1, PageJump.parseAndClamp("1", 10))
        assertEquals(10, PageJump.parseAndClamp("10", 10))
        assertEquals(1, PageJump.parseAndClamp("0", 10))
        assertEquals(1, PageJump.parseAndClamp("-3", 10))
        assertEquals(10, PageJump.parseAndClamp("99", 10))
        assertEquals(5, PageJump.parseAndClamp("  5  ", 10))
    }

    @Test
    fun rejectsInvalidInput() {
        assertNull(PageJump.parseAndClamp(null, 10))
        assertNull(PageJump.parseAndClamp("", 10))
        assertNull(PageJump.parseAndClamp("abc", 10))
        assertNull(PageJump.parseAndClamp("1.5", 10))
        assertNull(PageJump.parseAndClamp("2", 0))
        assertNull(PageJump.parseAndClamp("2", -1))
    }

    @Test
    fun clampsIndexAndPageNumber() {
        assertEquals(0, PageJump.clampIndex(-4, 8))
        assertEquals(7, PageJump.clampIndex(20, 8))
        assertEquals(3, PageJump.clampIndex(3, 8))
        assertEquals(0, PageJump.clampIndex(1, 0))

        assertEquals(1, PageJump.clampPageNumber(0, 8))
        assertEquals(8, PageJump.clampPageNumber(12, 8))
        assertEquals(0, PageJump.clampPageNumber(1, 0))
    }
}
