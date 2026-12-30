package com.elt7.leitor

import com.elt7.leitor.util.PdfCache
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InterruptedIOException
import java.io.RandomAccessFile

class PdfCacheTest {
    @get:Rule val tmp = TemporaryFolder()

    private class Source(bytes: ByteArray) : ByteArrayInputStream(bytes) {
        var closed = false
        override fun close() { closed = true }
    }

    @Test fun exactLimitSupportsSeekingAndTwoIndependentReaders() {
        val paths = mutableSetOf<File>()
        fun open(text: String) = PdfCache.open(tmp.root, text.byteInputStream(), 3) {
            assertTrue(paths.add(it))
            RandomAccessFile(it, "r")
        }
        open("abc").use { first ->
            open("xyz").use { second ->
                assertTrue(tmp.root.list()!!.isEmpty())
                first.seek(2)
                assertEquals('c'.code, first.read())
                assertEquals('x'.code, second.read())
                first.seek(0)
                assertEquals('a'.code, first.read())
            }
        }
    }

    @Test fun rejectsOverflowAfterFirstChunkAndClosesBothEnds() {
        val source = Source(ByteArray(65537))
        lateinit var reader: RandomAccessFile
        assertThrows(IOException::class.java) {
            PdfCache.open(tmp.root, source, 65536) {
                RandomAccessFile(it, "r").also { file -> reader = file }
            }
        }
        assertTrue(source.closed)
        assertFalse(reader.fd.valid())
        assertTrue(tmp.root.list()!!.isEmpty())
    }

    @Test fun checksFreeSpaceAgainWhileCopying() {
        var checks = 0
        val source = Source(ByteArray(65537))
        assertThrows(IOException::class.java) {
            PdfCache.open(tmp.root, source, usableSpace = {
                if (++checks == 1) Long.MAX_VALUE else 64L * 1024 * 1024
            }) { it.inputStream() }
        }
        assertEquals(2, checks)
        assertTrue(source.closed)
        assertTrue(tmp.root.list()!!.isEmpty())
    }

    @Test fun readerOpenFailureRemovesTemporaryFile() {
        val source = Source(ByteArray(1))
        assertThrows(IOException::class.java) {
            PdfCache.open(tmp.root, source) { throw IOException("open") }
        }
        assertTrue(source.closed)
        assertTrue(tmp.root.list()!!.isEmpty())
    }

    @Test fun cancellationLeavesNoTemporaryFile() {
        val source = Source(ByteArray(1))
        try {
            Thread.currentThread().interrupt()
            assertThrows(InterruptedIOException::class.java) {
                PdfCache.open(tmp.root, source) { it.inputStream() }
            }
        } finally {
            Thread.interrupted()
        }
        assertTrue(source.closed)
        assertTrue(tmp.root.list()!!.isEmpty())
    }

    @Test fun removesOnlyOldUriCopies() {
        tmp.newFile("incoming--456.bin")
        tmp.newFile("incoming-123.bin")
        tmp.newFile("incoming-keep.bin")
        PdfCache.removeLegacy(tmp.root)
        assertEquals(listOf("incoming-keep.bin"), tmp.root.list()!!.toList())
    }
}
