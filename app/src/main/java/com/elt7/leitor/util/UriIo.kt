package com.elt7.leitor.util

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream

object UriIo {
    fun displayName(resolver: ContentResolver, uri: Uri, fallback: String): String {
        if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
            var cursor: Cursor? = null
            try {
                cursor = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                if (cursor != null && cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) {
                        val name = cursor.getString(index)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            } catch (_: Exception) {
            } finally {
                cursor?.close()
            }
        }
        val last = uri.lastPathSegment
        if (!last.isNullOrBlank()) {
            return last.substringAfterLast('/').substringAfterLast(':')
        }
        return fallback
    }

    fun sizeBytes(resolver: ContentResolver, uri: Uri): Long? {
        if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
            var cursor: Cursor? = null
            try {
                cursor = resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                if (cursor != null && cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (index >= 0 && !cursor.isNull(index)) {
                        return cursor.getLong(index)
                    }
                }
            } catch (_: Exception) {
            } finally {
                cursor?.close()
            }
        }
        if (uri.scheme == ContentResolver.SCHEME_FILE) {
            val path = uri.path ?: return null
            val file = File(path)
            if (file.exists()) return file.length()
        }
        return null
    }

    fun mimeType(resolver: ContentResolver, uri: Uri, intentType: String?): String? {
        if (!intentType.isNullOrBlank() && intentType != "*/*") return intentType
        return try {
            resolver.getType(uri) ?: intentType
        } catch (_: Exception) {
            intentType
        }
    }

    /**
     * Opens a seekable descriptor for [uri]. Prefers [ContentResolver.openFileDescriptor]
     * and falls back to copying the stream into the app cache when the provider is not seekable.
     */
    fun openDescriptor(context: Context, uri: Uri): ParcelFileDescriptor {
        val directory = context.cacheDir
        PdfCache.removeLegacy(directory)
        val descriptor = try {
            context.contentResolver.openFileDescriptor(uri, "r")
        } catch (_: FileNotFoundException) {
            null // Some providers expose only an asset slice through openInputStream.
        }
        if (descriptor != null) {
            try {
                Os.lseek(descriptor.fileDescriptor, 0L, OsConstants.SEEK_SET)
                return descriptor
            } catch (_: ErrnoException) {
                // A pipe may be single-use. Consume it directly instead of reopening the URI.
                val input = ParcelFileDescriptor.AutoCloseInputStream(descriptor)
                return PdfCache.open(directory, input, openReader = ::openCached)
            }
        }
        return PdfCache.open(directory, openStream(context, uri), openReader = ::openCached)
    }

    private fun openCached(file: File): ParcelFileDescriptor =
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)

    fun openStream(context: Context, uri: Uri): InputStream {
        val stream = context.contentResolver.openInputStream(uri)
        requireNotNull(stream) { "openInputStream returned null" }
        return stream
    }

    fun readCapped(input: InputStream, maxBytes: Int): Pair<ByteArray, Boolean> {
        val buffer = ByteArray(16 * 1024)
        val out = java.io.ByteArrayOutputStream()
        var total = 0
        var truncated = false
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            val remaining = maxBytes - total
            if (read > remaining) {
                if (remaining > 0) {
                    out.write(buffer, 0, remaining)
                    total += remaining
                }
                truncated = true
                break
            }
            out.write(buffer, 0, read)
            total += read
        }
        return out.toByteArray() to truncated
    }
}
