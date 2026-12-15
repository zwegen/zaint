/*
 * ZPaint: An image manipulation application for Android.
 */
package de.zwegen.zpaint.ui.tools

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.widget.AppCompatSeekBar
import de.zwegen.zpaint.R
import de.zwegen.zpaint.tools.options.BorderToolOptionsView

class DefaultBorderToolOptionsView(rootView: ViewGroup) : BorderToolOptionsView {
    private val amountSeekBar: AppCompatSeekBar
    private var callback: BorderToolOptionsView.Callback? = null
    private val topSlider: ZaintTopNumberSlider

    init {
        val optionsView = LayoutInflater.from(rootView.context)
            .inflate(R.layout.dialog_zpaint_border_tool, rootView)
        amountSeekBar = optionsView.findViewById(R.id.zpaint_border_seek_bar)
        topSlider = ZaintTopNumberSlider(
            seekBar = amountSeekBar,
            onValueChanged = { value -> callback?.onBorderAmountChanged(value) },
            onStartTracking = { callback?.onStartTracking() },
            onStopTracking = { value -> callback?.onStopTracking(value) },
        )
        topSlider.setRange(BORDER_MIN, BORDER_MAX, DEFAULT_AMOUNT)
    }

    override fun setCallback(callback: BorderToolOptionsView.Callback) {
        this.callback = callback
    }

    override fun setBorderAmount(amount: Int) {
        topSlider.show(amount)
    }

    companion object {
        private const val BORDER_MIN = -50
        private const val BORDER_MAX = 50
        private const val DEFAULT_AMOUNT = 0
    }
}
