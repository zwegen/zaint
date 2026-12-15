package de.zwegen.zpaint.ui.tools

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.SeekBar
import de.zwegen.zpaint.R

/** The direct size control for the deformation brush. */
class ZaintWarpOptionsPanel(container: ViewGroup) {
    private val sizeSeekBar: SeekBar
    private var callback: Callback? = null
    private val sizeControl: ZaintTopNumberSlider

    init {
        val panel = LayoutInflater.from(container.context).inflate(R.layout.dialog_zpaint_warp_tool, container)
        sizeSeekBar = panel.findViewById(R.id.zpaint_warp_size_seek_bar)
        sizeControl = ZaintTopNumberSlider(
            seekBar = sizeSeekBar,
            onValueChanged = { value -> callback?.onRadiusChanged(value) }
        )
        sizeControl.setRange(MIN_RADIUS, MAX_RADIUS, DEFAULT_RADIUS)
    }

    fun setCallback(callback: Callback) {
        this.callback = callback
    }

    fun showRadius(radius: Int) = sizeControl.show(radius)

    interface Callback {
        fun onRadiusChanged(radius: Int)
    }

    companion object {
        const val MIN_RADIUS = 10
        const val MAX_RADIUS = 100
        const val DEFAULT_RADIUS = 50
    }
}
