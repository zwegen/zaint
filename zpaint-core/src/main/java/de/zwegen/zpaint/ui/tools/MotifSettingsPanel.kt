package de.zwegen.zpaint.ui.tools

import android.content.Context
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.View
import android.view.ViewTreeObserver
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.findViewTreeOnBackPressedDispatcherOwner
import de.zwegen.zpaint.R
import de.zwegen.zpaint.motif.MotifAdjustments
import de.zwegen.zpaint.motif.MotifSettings
import kotlin.math.roundToInt

class MotifSettingsPanel(context: Context, attrs: AttributeSet) : LinearLayout(context, attrs) {
    private var index = 0
    private var current = MotifAdjustments()
    private var initial = current
    private var preview: ((MotifAdjustments) -> Unit)? = null
    private val title by lazy { findViewById<TextView>(R.id.motif_label) }
    private val number by lazy { findViewById<TextView>(R.id.motif_value) }
    private val outline = Path()
    private val ink = RectF()
    private val dots by lazy { findViewById<LinearLayout>(R.id.motif_position) }
    private val numberInk = RectF()
    private val extraValueSpace = (12f * resources.displayMetrics.density).roundToInt()
    private val followThumb = ViewTreeObserver.OnPreDrawListener {
        // Native key steps can animate the thumb without another progress callback.
        if (isShown) positionNumber()
        true
    }
    private val bar by lazy { findViewById<MotifSeekBar>(R.id.motif_slider) }
    private val back = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            preview?.invoke(initial)
            collapse()
        }
    }

    internal fun toggleShared(onChange: (MotifAdjustments) -> Unit) {
        toggle(MotifSettings.current) { value ->
            MotifSettings.current = value
            onChange(value)
        }
    }

    internal fun toggle(value: MotifAdjustments, onChange: (MotifAdjustments) -> Unit) {
        if (visibility == VISIBLE) return collapse()
        initial = value
        current = value
        preview = onChange
        showSetting(index)
        visibility = VISIBLE
        viewTreeObserver.addOnPreDrawListener(followThumb)
        findViewTreeOnBackPressedDispatcherOwner()?.onBackPressedDispatcher?.addCallback(back)
    }

    internal fun collapse() {
        if (viewTreeObserver.isAlive) viewTreeObserver.removeOnPreDrawListener(followThumb)
        back.remove()
        preview = null
        visibility = GONE
    }

    override fun onDetachedFromWindow() {
        collapse()
        super.onDetachedFromWindow()
    }

    override fun onFinishInflate() {
        super.onFinishInflate()
        findViewById<View>(R.id.motif_previous).setOnClickListener { showSetting(index - 1) }
        findViewById<View>(R.id.motif_next).setOnClickListener { showSetting(index + 1) }
        val size = (8 * resources.displayMetrics.density).roundToInt()
        repeat(motifSettings.size) {
            val dot = View(context)
            dot.background = GradientDrawable().apply { shape = GradientDrawable.OVAL }
            dots.addView(dot, LayoutParams(size, size).apply { setMargins(size / 2, 0, size / 2, 0) })
        }
        // Keep the 44dp touch area and add equal space above and below the moving value.
        val frame = bar.parent as View
        val params = frame.layoutParams as LayoutParams
        val clearance = (params.height - resources.getDimension(R.dimen.motif_tick_height)) / 2f
        number.paint.getTextPath("0", 0, 1, 0f, 0f, outline)
        outline.computeBounds(ink, true)
        // The pressed thumb grows 3dp upwards. Retain at least 1dp on either side of the digits.
        val fontExtra = (ink.height() + 5f * resources.displayMetrics.density - clearance).roundToInt().coerceAtLeast(0)
        params.topMargin = extraValueSpace + fontExtra
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                val setting = motifSettings[index]
                val value = progress + setting.range.first
                current = setting.write(current, value)
                displayMotifValue(value)
                updateNumber()
                preview?.invoke(current)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })
    }

    private fun showSetting(position: Int) {
        index = (position + motifSettings.size) % motifSettings.size
        val setting = motifSettings[index]
        fun name(offset: Int) = context.getString(motifSettings[(index + offset + motifSettings.size) % motifSettings.size].label)
        findViewById<View>(R.id.motif_previous).contentDescription = name(-1)
        findViewById<View>(R.id.motif_next).contentDescription = name(1)
        setting.bind(this, current)
        title.contentDescription = "${context.getString(setting.label)}, ${index + 1}/${motifSettings.size}"
        updateNumber()
        for (i in motifSettings.indices) {
            val dot = dots.getChildAt(i)
            dot.isSelected = i == index
            dot.scaleX = if (dot.isSelected) 1f else 5f / 8f
            dot.scaleY = dot.scaleX
            val color = if (dot.isSelected) R.color.zpaint_colorAccent else R.color.zpaint_disabled_top_bar_icon
            (dot.background as GradientDrawable).setColor(context.getColor(color))
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        val layout = title.layout ?: return
        measureInk(title)
        title.translationX = if (layout.lineCount == 1) {
            width / 2f - (title.parent as View).left - title.left - layout.getLineLeft(0) - ink.centerX()
        } else 0f
        val frame = bar.parent as View
        val dotsBottom = (dots.parent as View).top + dots.bottom - frame.top
        val thumbTop = (bar.height - resources.getDimension(R.dimen.motif_tick_height)) / 2f
        val thumbGap = 4f * resources.displayMetrics.density + extraValueSpace / 2f
        val centerY = minOf((dotsBottom + thumbTop) / 2f, thumbTop - thumbGap - numberInk.height() / 2f)
        number.translationY = (centerY - number.baseline - numberInk.centerY()).roundToInt().toFloat()
        positionNumber()
    }

    private fun updateNumber() {
        measureInk(number)
        numberInk.set(ink)
        positionNumber()
    }

    private fun positionNumber() {
        if (bar.width == 0) return
        val edge = minOf(bar.width / 2f, numberInk.width() / 2f + 2f * resources.displayMetrics.density)
        val center = bar.thumbCenterX.coerceIn(edge, bar.width - edge)
        number.translationX = (center - number.left - numberInk.centerX()).roundToInt().toFloat()
    }

    private fun measureInk(view: TextView) {
        outline.rewind()
        view.paint.getTextPath(view.text.toString(), 0, view.length(), 0f, 0f, outline)
        outline.computeBounds(ink, true)
        if (ink.isEmpty) ink.set(0f, 0f, view.paint.measureText(view.text.toString()), 1f)
    }

    internal fun syncFromDialog() {
        if (visibility != VISIBLE) return
        current = MotifSettings.current
        initial = current
        showSetting(index)
    }
}
