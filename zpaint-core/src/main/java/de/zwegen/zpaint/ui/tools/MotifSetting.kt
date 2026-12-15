package de.zwegen.zpaint.ui.tools

import android.view.View
import android.widget.TextView
import androidx.core.view.ViewCompat
import de.zwegen.zpaint.R
import de.zwegen.zpaint.motif.MotifAdjustments

internal class MotifSetting(
    val label: Int,
    val range: IntRange,
    val read: (MotifAdjustments) -> Int,
    val write: MotifAdjustments.(Int) -> MotifAdjustments
)

internal val motifSettings = listOf(
    MotifSetting(R.string.motif_settings_sensitivity, -100..100, MotifAdjustments::sensitivity) { copy(sensitivity = it) },
    MotifSetting(R.string.motif_settings_hardness, -100..100, MotifAdjustments::hardness) { copy(hardness = it) },
    MotifSetting(R.string.motif_settings_border, -10..10, MotifAdjustments::border) { copy(border = it) },
    MotifSetting(R.string.motif_settings_smoothing, 0..10, MotifAdjustments::smoothing) { copy(smoothing = it) },
    MotifSetting(R.string.motif_settings_holes, 0..10, MotifAdjustments::holes) { copy(holes = it) }
)

internal fun MotifSetting.bind(row: View, settings: MotifAdjustments) {
    val slider = row.findViewById<MotifSeekBar>(R.id.motif_slider)
    row.findViewById<TextView>(R.id.motif_label).setText(label)
    slider.contentDescription = row.context.getString(label)
    slider.centered = range.first == -range.last
    row.findViewById<View>(R.id.motif_neutral_tick).visibility = if (slider.centered) View.VISIBLE else View.GONE
    slider.max = range.last - range.first
    slider.keyProgressIncrement = 1
    val value = read(settings)
    slider.progress = value - range.first
    row.displayMotifValue(value)
}

internal fun View.displayMotifValue(value: Int) {
    val text = value.toString()
    findViewById<TextView>(R.id.motif_value).text = text
    ViewCompat.setStateDescription(findViewById(R.id.motif_slider), text)
}
