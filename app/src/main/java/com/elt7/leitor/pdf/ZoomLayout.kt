package com.elt7.leitor.pdf

import android.content.Context
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.widget.FrameLayout
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.min

/**
 * Pinch-to-zoom and double-tap zoom around a single child (the PDF RecyclerView).
 * Gestures are observed in [dispatchTouchEvent] so double-tap still works at 1x,
 * while the RecyclerView keeps vertical scrolling until the page is zoomed.
 */
class ZoomLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {

    var onScaleSettled: ((Float) -> Unit)? = null

    private var scaleFactor = 1f
    private var translateX = 0f
    private var translateY = 0f
    private var lastFocusX = 0f
    private var lastFocusY = 0f

    private val scaleDetector = ScaleGestureDetector(context, ScaleListener())
    private val gestureDetector = GestureDetector(context, GestureListener())

    val currentScale: Float get() = scaleFactor

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(ev)
        gestureDetector.onTouchEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (ev.pointerCount > 1 || scaleDetector.isInProgress || scaleFactor > 1.01f) {
            return true
        }
        return super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastFocusX = event.x
                lastFocusY = event.y
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress && scaleFactor > 1.01f && event.pointerCount == 1) {
                    val dx = event.x - lastFocusX
                    val dy = event.y - lastFocusY
                    panBy(dx, dy)
                    lastFocusX = event.x
                    lastFocusY = event.y
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                onScaleSettled?.invoke(scaleFactor)
            }
        }
        return true
    }

    private fun panBy(dx: Float, dy: Float) {
        translateX += dx
        translateY += dy
        clampTranslation()
        applyTransform()

        val recycler = getChildAt(0) as? RecyclerView
        if (recycler != null && dy != 0f) {
            val atTop = translateY >= -1f
            val atBottom = translateY <= minTranslateY() + 1f
            if ((dy > 0 && atTop) || (dy < 0 && atBottom)) {
                recycler.scrollBy(0, (-dy / scaleFactor).toInt())
            }
        }
    }

    private fun applyTransform() {
        val child = getChildAt(0) ?: return
        child.pivotX = 0f
        child.pivotY = 0f
        child.scaleX = scaleFactor
        child.scaleY = scaleFactor
        child.translationX = translateX
        child.translationY = translateY
    }

    private fun clampTranslation() {
        val child = getChildAt(0) ?: return
        val contentW = child.width * scaleFactor
        val minX = min(0f, width - contentW)
        val minY = minTranslateY()
        translateX = translateX.coerceIn(minX, 0f)
        translateY = translateY.coerceIn(minY, 0f)
        if (scaleFactor <= 1.01f) {
            translateX = 0f
            translateY = 0f
        }
    }

    private fun minTranslateY(): Float {
        val child = getChildAt(0) ?: return 0f
        return min(0f, height - child.height * scaleFactor)
    }

    fun resetZoom() {
        scaleFactor = 1f
        translateX = 0f
        translateY = 0f
        applyTransform()
        onScaleSettled?.invoke(1f)
    }

    private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val previous = scaleFactor
            scaleFactor = (scaleFactor * detector.scaleFactor).coerceIn(MIN_SCALE, MAX_SCALE)
            val factor = if (previous == 0f) 1f else scaleFactor / previous
            val focusX = detector.focusX
            val focusY = detector.focusY
            translateX = focusX - (focusX - translateX) * factor
            translateY = focusY - (focusY - translateY) * factor
            clampTranslation()
            applyTransform()
            return true
        }

        override fun onScaleEnd(detector: ScaleGestureDetector) {
            if (scaleFactor < 1.05f) {
                resetZoom()
            } else {
                onScaleSettled?.invoke(scaleFactor)
            }
        }
    }

    private inner class GestureListener : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTap(e: MotionEvent): Boolean {
            if (scaleFactor > 1.05f) {
                resetZoom()
            } else {
                val target = DOUBLE_TAP_SCALE
                val factor = target / scaleFactor
                scaleFactor = target
                translateX = e.x - (e.x - translateX) * factor
                translateY = e.y - (e.y - translateY) * factor
                clampTranslation()
                applyTransform()
                onScaleSettled?.invoke(scaleFactor)
            }
            return true
        }

        override fun onDown(e: MotionEvent): Boolean = true
    }

    companion object {
        private const val MIN_SCALE = 1f
        private const val MAX_SCALE = 4f
        private const val DOUBLE_TAP_SCALE = 2.5f
    }
}
