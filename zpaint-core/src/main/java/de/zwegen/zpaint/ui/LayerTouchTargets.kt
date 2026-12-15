package de.zwegen.zpaint.ui

import android.graphics.Rect
import android.view.MotionEvent
import android.view.TouchDelegate
import android.view.View
import android.view.ViewGroup
import kotlin.math.roundToInt

/** Children receive touches first. Only use the surrounding free space for larger targets. */
internal fun ViewGroup.expandLayerTouchTargets(vararg targets: View) {
    val size = (48 * resources.displayMetrics.density).roundToInt()
    val bounds = Rect()
    var active: TouchDelegate? = null
    setOnTouchListener { _, event ->
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            // Resolve current coordinates on press, including RTL and recycled layer rows.
            active = null
            for (target in targets) {
                if (!target.isEnabled || !target.isShown) continue
                target.getDrawingRect(bounds)
                offsetDescendantRectToMyCoords(target, bounds)
                val left = bounds.left - (size - bounds.width()) / 2
                val top = bounds.top - (size - bounds.height()) / 2
                bounds.set(left, top, left + size, top + size)
                if (bounds.contains(event.x.toInt(), event.y.toInt())) {
                    active = TouchDelegate(bounds, target)
                    break
                }
            }
        }
        val handled = active?.onTouchEvent(event) ?: false
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            active = null
        }
        handled
    }
}
