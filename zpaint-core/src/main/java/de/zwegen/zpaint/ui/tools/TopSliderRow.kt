package de.zwegen.zpaint.ui.tools

import android.content.Context
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.graphics.drawable.LayerDrawable
import android.util.AttributeSet
import android.view.View
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.view.ViewCompat
import de.zwegen.zpaint.R
import kotlin.math.ceil
import kotlin.math.roundToInt

/** A native slider between a moving, read-only value and a fixed, right-aligned caption. */
class TopSliderRow(context: Context, attrs: AttributeSet) : FrameLayout(context, attrs) {
    internal val value get() = getChildAt(0) as TextView
    private val caption get() = getChildAt(childCount - 1) as TextView
    private val bar get() = getChildAt(childCount - 2) as SeekBar
    private val density = resources.displayMetrics.density
    private val path = Path()
    private val digits = RectF()
    private val label = RectF()
    private var axis = 0
    private val beforeDraw = ViewTreeObserver.OnPreDrawListener {
        // Keyboard and accessibility steps may animate the thumb without another layout.
        if (isShown) followThumb()
        true
    }

    override fun onFinishInflate() {
        super.onFinishInflate()
        // Each row owns its accent, including the purple softness override.
        bar.progressTintList = value.textColors
        bar.thumbTintList = value.textColors
    }

    /** Keep the platform track and thumb; clip only the colored layer for signed ranges. */
    internal fun setTrackRange(minimum: Int, maximum: Int) {
        val layers = bar.progressDrawable as? LayerDrawable ?: return
        val progress = layers.findDrawableByLayerId(android.R.id.progress) ?: return
        val signed = minimum < 0 && maximum > 0
        if (!signed && progress !is ZeroTrack) return
        val track = progress as? ZeroTrack ?: run {
            // Wrapping a drawable resets its level, even for an already positioned thumb.
            val current = progress.level
            ZeroTrack(progress).also {
                layers.setDrawableByLayerId(android.R.id.progress, it)
                progress.callback = it
                it.level = current
            }
        }
        track.setOrigin(if (signed) -minimum.toFloat() / (maximum - minimum) else null)
    }

    private class ZeroTrack(progress: Drawable) : DrawableWrapper(progress) {
        private var origin: Float? = null

        fun setOrigin(fraction: Float?) {
            if (fraction == origin) return
            origin = fraction
            // The wrapped platform drawable supplies the full-width shape and its state tint.
            super.onLevelChange(if (fraction == null) level else 10000)
            invalidateSelf()
        }

        override fun onLevelChange(level: Int): Boolean {
            if (origin == null) return super.onLevelChange(level)
            invalidateSelf()
            return true
        }

        override fun draw(canvas: Canvas) {
            val zero = origin ?: return super.draw(canvas)
            val start = bounds.left + bounds.width() * zero
            val end = bounds.left + bounds.width() * (level / 10000f)
            if (start == end) return
            val save = canvas.save()
            canvas.clipRect(minOf(start, end), bounds.top.toFloat(), maxOf(start, end), bounds.bottom.toFloat())
            super.draw(canvas)
            canvas.restoreToCount(save)
        }
    }

    private fun dp(amount: Int) = (amount * density).roundToInt()

    private fun measureInk(view: TextView, bounds: RectF) {
        val text = view.text.toString()
        path.rewind()
        view.paint.getTextPath(text, 0, text.length, 0f, 0f, path)
        path.computeBounds(bounds, true)
        bounds.offset(view.layout?.getLineLeft(0) ?: 0f, view.baseline.toFloat())
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val labelWidth = (measuredWidth - bar.paddingLeft - bar.paddingRight).coerceAtLeast(0)
        caption.measure(MeasureSpec.makeMeasureSpec(labelWidth, MeasureSpec.AT_MOST),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
        measureInk(caption, label)
        // Reserve the entire pressed thumb, not just its smaller resting circle.
        val radius = bar.thumb.intrinsicHeight / 2f
        val lower = bar.id == R.id.zpaint_stroke_softness_seek_bar
        path.rewind()
        value.paint.getTextPath("0123456789", 0, 10, 0f, 0f, path)
        path.computeBounds(digits, true)
        val numberHeight = digits.height()
        // Preserve the original font-scaled row pitch: first axis +6dp, second axis unchanged.
        val preferred = dp(if (lower) 7 else 16) + value.measuredHeight / 2
        axis = maxOf(preferred, ceil(radius + dp(1) + numberHeight).toInt())
        val captionHeight = if (caption.lineCount > 1) caption.measuredHeight else ceil(label.height()).toInt()
        val height = maxOf(dp(10) + value.measuredHeight + caption.measuredHeight,
            axis + maxOf(bar.measuredHeight / 2, ceil(radius + dp(2)).toInt() + captionHeight))
        setMeasuredDimension(measuredWidth, resolveSize(height, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        bar.offsetTopAndBottom(axis - bar.height / 2 - bar.top)
        findViewById<View>(R.id.zpaint_filter_neutral_tick)?.let {
            it.offsetTopAndBottom(axis - it.height / 2 - it.top)
        }
        measureInk(caption, label)
        val rightEdge = if (caption.lineCount > 1) caption.width.toFloat() else label.right
        caption.translationX = (width - bar.paddingRight - rightEdge - caption.left).roundToInt().toFloat()
        caption.translationY = (axis + bar.thumb.intrinsicHeight / 2f + dp(2) - label.top - caption.top).roundToInt().toFloat()
        measureInk(value, digits)
        value.translationY = (axis - bar.thumb.intrinsicHeight / 2f - dp(1) - digits.bottom - value.top).roundToInt().toFloat()
        if (bar.contentDescription != caption.text) bar.contentDescription = caption.text
        ViewCompat.setStateDescription(bar, value.text)
        followThumb()
    }

    private fun followThumb() {
        val center = bar.left + bar.paddingLeft - bar.thumbOffset + bar.thumb.bounds.exactCenterX()
        val inset = (digits.width() / 2f + dp(2)).coerceAtMost(width / 2f)
        value.translationX = (center.coerceIn(inset, width - inset) - value.left - digits.centerX()).roundToInt().toFloat()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnPreDrawListener(beforeDraw)
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnPreDrawListener(beforeDraw)
        super.onDetachedFromWindow()
    }
}
