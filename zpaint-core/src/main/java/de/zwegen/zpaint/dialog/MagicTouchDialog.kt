package de.zwegen.zpaint.dialog

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDialogFragment
import de.zwegen.zpaint.R
import de.zwegen.zpaint.motif.MotifAdjustments
import de.zwegen.zpaint.motif.MotifSettings
import de.zwegen.zpaint.ui.tools.bind
import de.zwegen.zpaint.ui.tools.displayMotifValue
import de.zwegen.zpaint.ui.tools.motifSettings

class MagicTouchDialog : AppCompatDialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val content = layoutInflater.inflate(R.layout.dialog_magic_touch, null)
        val rows = content.findViewById<ViewGroup>(R.id.magic_touch_settings)
        motifSettings.forEach { setting ->
            val row = layoutInflater.inflate(R.layout.magic_touch_setting, rows, false)
            rows.addView(row)
            setting.bind(row, MotifSettings.current)
            val slider = row.findViewById<SeekBar>(R.id.motif_slider)
            slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    val value = progress + setting.range.first
                    row.displayMotifValue(value)
                    update(setting.write(MotifSettings.current, value))
                }
                override fun onStartTrackingTouch(bar: SeekBar) = Unit
                override fun onStopTrackingTouch(bar: SeekBar) = Unit
            })
        }
        content.findViewById<View>(R.id.motif_reset).setOnClickListener {
            update(MotifAdjustments())
            motifSettings.forEachIndexed { index, setting ->
                setting.bind(rows.getChildAt(index), MotifSettings.current)
            }
        }
        content.findViewById<View>(R.id.magic_touch_close).setOnClickListener { dismiss() }
        return AlertDialog.Builder(requireContext(), R.style.ZPaintAlertDialog).setView(content).create()
    }

    private fun update(settings: MotifAdjustments) {
        if (settings == MotifSettings.current) return
        MotifSettings.current = settings
        parentFragmentManager.setFragmentResult(TAG, Bundle.EMPTY)
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
    }

    companion object {
        const val TAG = "zaint_magic_touch"
    }
}
