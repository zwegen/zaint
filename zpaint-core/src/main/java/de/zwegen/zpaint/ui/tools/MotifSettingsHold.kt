package de.zwegen.zpaint.ui.tools

import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration

private const val MOTIF_HOLD_MS = 1_000L

internal fun View.onMotifSettingsHold(open: () -> Unit) {
    // Keep the native long-click action for accessibility and keyboard input.
    setOnLongClickListener {
        if (!isEnabled) return@setOnLongClickListener false
        open()
        true
    }

    // Consume touch from DOWN so View never schedules its shorter system long press.
    setOnTouchListener(object : View.OnTouchListener, View.OnAttachStateChangeListener, Runnable {
        private val slop = ViewConfiguration.get(context).scaledTouchSlop
        private var pointer = MotionEvent.INVALID_POINTER_ID

        private fun eligible() = isEnabled && isShown && isAttachedToWindow

        private fun cancel() {
            if (pointer == MotionEvent.INVALID_POINTER_ID) return
            pointer = MotionEvent.INVALID_POINTER_ID
            removeCallbacks(this)
            removeOnAttachStateChangeListener(this)
            isPressed = false
        }

        override fun run() {
            val held = pointer != MotionEvent.INVALID_POINTER_ID && isPressed && eligible() && hasWindowFocus()
            cancel()
            if (held) performLongClick()
        }

        override fun onTouch(view: View, event: MotionEvent): Boolean {
            val inside = event.x >= -slop && event.x < width + slop &&
                event.y >= -slop && event.y < height + slop
            if (event.actionMasked != MotionEvent.ACTION_DOWN &&
                (event.pointerCount != 1 || event.getPointerId(0) != pointer || !eligible())) {
                cancel()
                return true
            }
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    cancel()
                    if (inside && event.pointerCount == 1 && eligible()) {
                        pointer = event.getPointerId(0)
                        drawableHotspotChanged(event.x, event.y)
                        isPressed = true
                        addOnAttachStateChangeListener(this)
                        postDelayed(this, MOTIF_HOLD_MS)
                    }
                }
                MotionEvent.ACTION_MOVE -> if (!inside) cancel()
                MotionEvent.ACTION_UP -> {
                    val tap = isPressed && inside
                    cancel()
                    if (tap) performClick()
                }
                MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_POINTER_UP -> cancel()
            }
            return true
        }

        override fun onViewDetachedFromWindow(view: View) = cancel()
        override fun onViewAttachedToWindow(view: View) = Unit
    })
}
