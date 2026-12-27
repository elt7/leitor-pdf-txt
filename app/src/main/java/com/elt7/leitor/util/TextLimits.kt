package com.elt7.leitor.util

object TextLimits {
    /** Soft cap: load this many bytes and warn. */
    const val WARN_BYTES: Int = 8 * 1024 * 1024

    /** Hard cap: refuse to load beyond this to avoid OOM. */
    const val MAX_BYTES: Int = 20 * 1024 * 1024

    fun formatSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format("%.1f MB", mb)
    }
}
