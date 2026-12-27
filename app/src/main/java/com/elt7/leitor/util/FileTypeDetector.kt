package com.elt7.leitor.util

enum class FileKind {
    PDF,
    TXT,
    UNSUPPORTED,
}

object FileTypeDetector {
    private val pdfMimes = setOf(
        "application/pdf",
        "application/x-pdf",
        "application/acrobat",
        "applications/vnd.pdf",
        "text/pdf",
        "text/x-pdf",
    )

    private val txtMimes = setOf(
        "text/plain",
        "text/markdown",
        "text/x-markdown",
        "text/csv",
        "text/x-csv",
        "text/x-log",
        "text/xml",
        "text/html",
        "text/css",
        "text/javascript",
        "text/x-java-source",
        "text/x-kotlin",
        "text/x-python",
        "application/csv",
        "application/json",
        "application/xml",
        "application/xhtml+xml",
        "application/javascript",
        "application/x-javascript",
        "application/yaml",
        "application/x-yaml",
        "application/toml",
    )

    private val txtExtensions = setOf(
        "txt", "log", "md", "markdown", "csv", "text",
        "xml", "html", "htm", "json",
        "java", "kt", "kts", "gradle", "properties",
        "yaml", "yml", "toml", "ini", "cfg", "conf",
        "sh", "py", "js", "ts", "css", "sql",
        "c", "cpp", "h",
    )

    private val monospaceExtensions = setOf(
        "xml", "html", "htm", "json",
        "java", "kt", "kts", "gradle", "properties",
        "yaml", "yml", "toml", "ini", "cfg", "conf",
        "sh", "py", "js", "ts", "css", "csv", "sql",
        "c", "cpp", "h",
        "md", "markdown",
    )

    private val monospaceMimes = setOf(
        "text/xml",
        "text/html",
        "text/css",
        "text/javascript",
        "text/csv",
        "text/markdown",
        "text/x-markdown",
        "text/x-java-source",
        "text/x-kotlin",
        "text/x-python",
        "application/json",
        "application/xml",
        "application/xhtml+xml",
        "application/javascript",
        "application/x-javascript",
        "application/yaml",
        "application/x-yaml",
        "application/toml",
        "application/csv",
    )

    fun detect(mimeType: String?, displayName: String?, uriPath: String? = null): FileKind {
        val mime = normalizeMime(mimeType)
        val extension = extensionOf(displayName) ?: extensionOf(uriPath)

        if (mime in pdfMimes || extension == "pdf") {
            return FileKind.PDF
        }
        if (mime in txtMimes || mime.startsWith("text/") || extension in txtExtensions) {
            return FileKind.TXT
        }
        if (mime == "application/octet-stream" || mime == "*/*" || mime.isEmpty()) {
            return when (extension) {
                "pdf" -> FileKind.PDF
                in txtExtensions -> FileKind.TXT
                else -> FileKind.UNSUPPORTED
            }
        }
        return FileKind.UNSUPPORTED
    }

    fun prefersMonospace(mimeType: String?, displayName: String?, uriPath: String? = null): Boolean {
        val mime = normalizeMime(mimeType)
        val extension = extensionOf(displayName) ?: extensionOf(uriPath)
        if (mime in pdfMimes || extension == "pdf") {
            return false
        }
        return extension in monospaceExtensions || mime in monospaceMimes
    }

    fun extensionOf(name: String?): String? {
        if (name.isNullOrBlank()) return null
        val cleaned = name.substringAfterLast('/').substringAfterLast('\\')
        val dot = cleaned.lastIndexOf('.')
        if (dot <= 0 || dot == cleaned.lastIndex) return null
        return cleaned.substring(dot + 1).lowercase()
    }

    private fun normalizeMime(mimeType: String?): String =
        mimeType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
}
