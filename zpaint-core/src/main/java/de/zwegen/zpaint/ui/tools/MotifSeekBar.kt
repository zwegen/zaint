package de.zwegen.zpaint.ui.tools

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import androidx.appcompat.widget.AppCompatSeekBar
import de.zwegen.zpaint.R
import kotlin.math.abs
import kotlin.math.sign

/** Give zero extra touch width without losing the values immediately to either side. */
class MotifSeekBar(context: Context, attrs: AttributeSet) : AppCompatSeekBar(context, attrs) {
    internal var centered = false

    internal val thumbCenterX: Float
        get() = paddingLeft - thumbOffset + thumb.bounds.exactCenterX()

    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 2f * resources.displayMetrics.density
    }

    override fun onDraw(canvas: Canvas) {
        // Only the inline controls opt out of the system track. Keep the native thumb and touch handling.
        if (progressDrawable == null && thumb != null) {
            val left = paddingLeft.toFloat()
            val right = (width - paddingRight).toFloat()
            val y = height / 2f
            val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
            val zero = if (centered) (left + right) / 2f else if (rtl) right else left
            track.color = context.getColor(R.color.zpaint_lighter_gray)
            canvas.drawLine(left, y, right, y, track)
            track.color = context.getColor(R.color.zpaint_colorAccent)
            canvas.drawLine(zero, y, thumbCenterX, y, track)
        }
        super.onDraw(canvas)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val half = (width - paddingLeft - paddingRight) / 2f
        if (!centered || half <= 0f) return super.onTouchEvent(event)
        val center = paddingLeft + half
        val distance = event.x - center
        // The separate MagicTouch dialog keeps its original detent.
        val snapDp = if (progressDrawable == null) 5f else 4f
        val snap = minOf(snapDp * resources.displayMetrics.density, half * 0.06f)
        // Compress the two sides equally; the ends still reach the exact min and max.
        val mapped = (abs(distance) - snap).coerceIn(0f, half - snap) * half / (half - snap)
        val adjusted = MotionEvent.obtain(event)
        return try {
            adjusted.offsetLocation(sign(distance) * mapped - distance, 0f)
            super.onTouchEvent(adjusted)
        } finally {
            adjusted.recycle()
        }
    }
}
