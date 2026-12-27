package com.elt7.leitor.pdf

import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.elt7.leitor.R

class PdfPageAdapter(
    private val engine: PdfRenderEngine,
    private val pageWidthPx: () -> Int,
    private val invertProvider: () -> Boolean,
) : RecyclerView.Adapter<PdfPageAdapter.PageHolder>() {

    private val invertFilter = ColorMatrixColorFilter(
        ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )

    var renderScale: Float = 1f

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_pdf_page, parent, false)
        return PageHolder(view)
    }

    override fun onBindViewHolder(holder: PageHolder, position: Int) {
        holder.bind(position)
    }

    override fun getItemCount(): Int = engine.pageCount

    inner class PageHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val image: ImageView = itemView.findViewById(R.id.pageImage)

        fun bind(position: Int) {
            image.contentDescription = itemView.context.getString(
                R.string.pdf_page_content_description,
                position + 1,
            )
            val viewWidth = pageWidthPx().coerceAtLeast(1)
            val renderWidth = targetWidth()
            val aspect = try {
                engine.pageAspect(position)
            } catch (_: Exception) {
                1.414f
            }
            val height = (viewWidth * aspect).toInt().coerceAtLeast(1)
            image.layoutParams = image.layoutParams.apply {
                this.width = ViewGroup.LayoutParams.MATCH_PARENT
                this.height = height
            }
            applyInvert()
            val cached = engine.cached(position, renderWidth)
            if (cached != null) {
                image.setImageBitmap(cached)
            } else {
                image.setImageBitmap(null)
                engine.renderAsync(position, renderWidth) { bitmap ->
                    image.post {
                        if (bindingAdapterPosition == position && bitmap != null) {
                            image.setImageBitmap(bitmap)
                            applyInvert()
                        }
                    }
                }
            }
        }

        fun applyInvert() {
            image.colorFilter = if (invertProvider()) invertFilter else null
        }

        private fun targetWidth(): Int {
            val base = pageWidthPx().coerceAtLeast(1)
            val scaled = (base * renderScale.coerceIn(1f, 2.5f)).toInt()
            return scaled.coerceAtMost(base * 3)
        }
    }
}
