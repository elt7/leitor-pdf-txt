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
        "text/x-log",
        "text/x-csv",
        "application/csv",
        "application/json",
    )

    private val txtExtensions = setOf(
        "txt", "log", "md", "markdown", "csv", "text", "json", "xml", "ini", "cfg",
    )

    fun detect(mimeType: String?, displayName: String?, uriPath: String? = null): FileKind {
        val mime = mimeType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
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

    fun extensionOf(name: String?): String? {
        if (name.isNullOrBlank()) return null
        val cleaned = name.substringAfterLast('/').substringAfterLast('\\')
        val dot = cleaned.lastIndexOf('.')
        if (dot <= 0 || dot == cleaned.lastIndex) return null
        return cleaned.substring(dot + 1).lowercase()
    }
}
