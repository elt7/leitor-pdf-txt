package com.elt7.leitor

import com.elt7.leitor.util.FileKind
import com.elt7.leitor.util.FileTypeDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
    fun detectsXmlFromSamsungAndStandardMimes() {
        assertEquals(FileKind.TXT, FileTypeDetector.detect("text/xml", "AndroidManifest.xml"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("application/xml", "AndroidManifest.xml"))
        assertEquals(
            FileKind.TXT,
            FileTypeDetector.detect("text/html", "AndroidManifest.xml"),
        )
        assertEquals(
            FileKind.TXT,
            FileTypeDetector.detect("application/octet-stream", "AndroidManifest.xml"),
        )
        assertEquals(FileKind.TXT, FileTypeDetector.detect(null, "config.XML"))
    }

    @Test
    fun detectsHtmlJsonJavaKotlinAndBuildFiles() {
        assertEquals(FileKind.TXT, FileTypeDetector.detect("text/html", "index.html"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("application/xhtml+xml", "page.htm"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect(null, "offline.HTM"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("application/json", "data.json"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("text/plain", "Main.java"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("text/x-java-source", "Main.java"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("text/x-kotlin", "App.kt"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect(null, "build.gradle.kts"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("text/plain", "settings.gradle"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("application/yaml", "config.yaml"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("application/x-yaml", "config.yml"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("application/toml", "Cargo.toml"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("application/javascript", "app.js"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("text/css", "styles.css"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect(null, "install.sh"))
        assertEquals(FileKind.TXT, FileTypeDetector.detect("text/x-python", "main.py"))
    }

    @Test
    fun detectsOctetStreamFallbacksForCodeAndMarkup() {
        val names = listOf(
            "AndroidManifest.xml",
            "index.html",
            "legacy.htm",
            "payload.json",
            "Main.java",
            "Viewer.kt",
            "build.gradle.kts",
            "app.gradle",
            "local.properties",
            "config.yaml",
            "config.yml",
            "app.toml",
            "setup.sh",
            "notes.md",
            "query.sql",
            "native.cpp",
            "native.h",
        )
        names.forEach { name ->
            assertEquals(
                name,
                FileKind.TXT,
                FileTypeDetector.detect("application/octet-stream", name),
            )
            assertEquals(
                name,
                FileKind.TXT,
                FileTypeDetector.detect("*/*", name),
            )
        }
        assertEquals(
            FileKind.PDF,
            FileTypeDetector.detect("application/octet-stream", "manual.PDF"),
        )
    }

    @Test
    fun prefersMonospaceForCodeAndMarkup() {
        assertTrue(FileTypeDetector.prefersMonospace("text/xml", "AndroidManifest.xml"))
        assertTrue(FileTypeDetector.prefersMonospace("text/html", "AndroidManifest.xml"))
        assertTrue(FileTypeDetector.prefersMonospace("application/json", "data.json"))
        assertTrue(FileTypeDetector.prefersMonospace(null, "Main.java"))
        assertTrue(FileTypeDetector.prefersMonospace(null, "App.kt"))
        assertFalse(FileTypeDetector.prefersMonospace("text/plain", "readme.txt"))
        assertFalse(FileTypeDetector.prefersMonospace("application/pdf", "doc.pdf"))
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
        assertEquals("xml", FileTypeDetector.extensionOf("AndroidManifest.xml"))
        assertEquals("kts", FileTypeDetector.extensionOf("build.gradle.kts"))
        assertEquals(null, FileTypeDetector.extensionOf("arquivo"))
        assertEquals(null, FileTypeDetector.extensionOf(".gitignore"))
    }
}
