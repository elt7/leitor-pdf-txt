package com.elt7.leitor.util

import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.InterruptedIOException
import java.nio.file.Files

internal object PdfCache {
    private const val MAX_BYTES = 256L * 1024 * 1024
    private const val RESERVE_BYTES = 64L * 1024 * 1024

    // Old versions left URI-hash copies behind. Only remove files from that namespace.
    private val legacyName = Regex("""incoming--?\d+\.bin""")

    fun removeLegacy(directory: File) {
        directory.listFiles()?.forEach { file ->
            if (legacyName.matches(file.name) && file.isFile) file.delete()
        }
    }

    // Owns input. The returned reader has its own offset and outlives the directory entry.
    fun <T : Closeable> open(
        directory: File,
        input: InputStream,
        maxBytes: Long = MAX_BYTES,
        usableSpace: () -> Long = { directory.usableSpace },
        openReader: (File) -> T,
    ): T {
        var reader: T? = null
        try {
            return input.use {
                val file = File.createTempFile("pdf-", ".tmp", directory)
                var linked = true
                try {
                    file.outputStream().use { output ->
                        val handle = openReader(file)
                        reader = handle
                        // Unlink before writing. Android reclaims the bytes on last close or process death.
                        Files.delete(file.toPath())
                        linked = false
                        val buffer = ByteArray(64 * 1024)
                        var remaining = maxBytes
                        while (true) {
                            if (Thread.currentThread().isInterrupted) throw InterruptedIOException()
                            val count = input.read(buffer)
                            if (count == -1) break
                            if (count > remaining) throw IOException("PDF excede o limite de cópia")
                            if (count > usableSpace() - RESERVE_BYTES) throw IOException("Espaço insuficiente")
                            output.write(buffer, 0, count)
                            remaining -= count
                        }
                        handle
                    }
                } finally {
                    if (linked) Files.deleteIfExists(file.toPath())
                }
            }
        } catch (failure: Throwable) {
            reader?.let { runCatching { it.close() }.onFailure(failure::addSuppressed) }
            throw failure
        }
    }
}
