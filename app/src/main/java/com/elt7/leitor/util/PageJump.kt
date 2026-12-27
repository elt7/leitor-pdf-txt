package com.elt7.leitor.util

object PageJump {
    /**
     * Parses a 1-based page number typed by the user and clamps it into [1, pageCount].
     * Returns null when the input is not an integer or there are no pages.
     */
    fun parseAndClamp(input: String?, pageCount: Int): Int? {
        if (pageCount <= 0) return null
        val raw = input?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val value = raw.toIntOrNull() ?: return null
        return value.coerceIn(1, pageCount)
    }

    fun clampIndex(index: Int, pageCount: Int): Int {
        if (pageCount <= 0) return 0
        return index.coerceIn(0, pageCount - 1)
    }

    fun clampPageNumber(pageNumber: Int, pageCount: Int): Int {
        if (pageCount <= 0) return 0
        return pageNumber.coerceIn(1, pageCount)
    }
}
