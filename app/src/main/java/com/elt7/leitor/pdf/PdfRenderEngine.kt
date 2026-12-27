package com.elt7.leitor.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Single-threaded PdfRenderer wrapper. PdfRenderer is not thread-safe, so every
 * open/render/close happens on one executor. Bitmaps live in an LRU cache.
 */
class PdfRenderEngine private constructor(
    private val descriptor: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
) {
    private val executor = Executors.newSingleThreadExecutor()
    private val closed = AtomicBoolean(false)
    private val cache: LruCache<String, Bitmap>

    val pageCount: Int = renderer.pageCount

    init {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceIn(8 * 1024, 48 * 1024)
        cache = object : LruCache<String, Bitmap>(maxKb) {
            override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
        }
    }

    fun pageAspect(index: Int): Float {
        synchronized(renderer) {
            renderer.openPage(index).use { page ->
                val w = page.width.coerceAtLeast(1)
                val h = page.height.coerceAtLeast(1)
                return h.toFloat() / w.toFloat()
            }
        }
    }

    fun cached(index: Int, width: Int): Bitmap? = cache.get(cacheKey(index, width))

    fun renderAsync(index: Int, width: Int, callback: (Bitmap?) -> Unit) {
        if (closed.get()) {
            callback(null)
            return
        }
        val key = cacheKey(index, width)
        cache.get(key)?.let {
            callback(it)
            return
        }
        executor.execute {
            if (closed.get()) {
                callback(null)
                return@execute
            }
            val bitmap = try {
                renderLocked(index, width)
            } catch (_: Exception) {
                null
            }
            if (bitmap != null) {
                cache.put(key, bitmap)
            }
            callback(bitmap)
        }
    }

    private fun renderLocked(index: Int, targetWidth: Int): Bitmap {
        synchronized(renderer) {
            renderer.openPage(index).use { page ->
                val srcW = page.width.coerceAtLeast(1)
                val srcH = page.height.coerceAtLeast(1)
                val width = targetWidth.coerceAtLeast(1)
                val height = ((width.toLong() * srcH) / srcW).toInt().coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                return bitmap
            }
        }
    }

    fun close() {
        if (!closed.compareAndSet(false, true)) return
        executor.execute {
            cache.evictAll()
            try {
                renderer.close()
            } catch (_: Exception) {
            }
            try {
                descriptor.close()
            } catch (_: Exception) {
            }
        }
        executor.shutdown()
    }

    companion object {
        fun open(descriptor: ParcelFileDescriptor): PdfRenderEngine {
            val renderer = try {
                PdfRenderer(descriptor)
            } catch (security: SecurityException) {
                try {
                    descriptor.close()
                } catch (_: Exception) {
                }
                throw PdfPasswordException(security)
            } catch (error: Exception) {
                try {
                    descriptor.close()
                } catch (_: Exception) {
                }
                throw PdfCorruptException(error)
            }
            if (renderer.pageCount <= 0) {
                try {
                    renderer.close()
                } catch (_: Exception) {
                }
                try {
                    descriptor.close()
                } catch (_: Exception) {
                }
                throw PdfCorruptException()
            }
            return PdfRenderEngine(descriptor, renderer)
        }

        private fun cacheKey(index: Int, width: Int) = "$index@$width"
    }
}
