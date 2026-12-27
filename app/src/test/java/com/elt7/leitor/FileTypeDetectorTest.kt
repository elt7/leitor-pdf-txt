package com.elt7.leitor

import com.elt7.leitor.util.FileKind
import com.elt7.leitor.util.FileTypeDetector
import org.junit.Assert.assertEquals
import org.junit.Test

class FileTypeDetectorTest {

    @Test
    fun detectsPdfByMime() {
        assertEquals(FileKind.PDF, FileTypeDetector.detect("application/pdf", "doc.bin"))
        assertEquals(FileKind.PDF, FileTypeDetector.detect("application/pdf; charset=binary", "x"))
    }

    @Test
    fun detectsPdfByExtensionWhenMimeIsGeneric() {
        assertEquals(
            FileKind.PDF,
            FileTypeDetector.detect("application/octet-stream", "Relatorio.PDF"),
        )
        assertEquals(FileKind.PDF, FileTypeDetector.detect(null, "notes.pdf"))
        assertEquals(FileKind.PDF, FileTypeDetector.detect("*/*", null, "/sdcard/Download/a.pdf"))
    }

    @Test
    fun detectsTxtByMimeAndExtension() {
        assertEquals(FileKind.TXT, FileTypeDetector.detect("text/plain", "readme"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("text/markdown", "notes.md"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("text/csv", "table.csv"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("text/x-log", "app.log"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("application/octet-stream", "LOG.TXT"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect(null, "diario.MD"))
    }

    @Test
    fun unsupportedWhenNeitherMimeNorExtensionMatch() {
        assertEquals(FileKind.UNSUPPORTED, FileTypeDetector.detect("image/png", "foto.png"))
        assertEquals(FileKind.UNSUPPORTED, FileTypeDetector.detect("application/zip", "a.zip"))
        assertEquals(FileKind.UNSUPPORTED, FileTypeDetector.detect(null, "sem-extensao"))
        assertEquals(
            FileKind.UNSUPPORTED,
            FileTypeDetector.detect("application/octet-stream", "arquivo.bin"),
        )
    }

    @Test
    fun extensionParsingIgnoresPath() {
        assertEquals("pdf", FileTypeDetector.extensionOf("/tmp/pasta/arquivo.PDF"))
        assertEquals("txt", FileTypeDetector.extensionOf("C:\\docs\\nota.txt"))
        assertEquals(null, FileTypeDetector.extensionOf("arquivo"))
        assertEquals(null, FileTypeDetector.extensionOf(".gitignore"))
    }
}
