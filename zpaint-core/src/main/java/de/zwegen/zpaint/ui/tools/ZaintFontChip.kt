package de.zwegen.zpaint.ui.tools

import android.content.Context
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.Typeface
import android.text.TextPaint
import android.util.AttributeSet
import android.util.TypedValue
import com.google.android.material.chip.Chip
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Size the picker preview by its visible letters, not the font's line spacing. */
internal class ZaintFontChip(context: Context, attrs: AttributeSet) : Chip(context, attrs) {
    private val defaultSize = textSize
    private val ink = Rect()
    private val verticalInset = ceil(6f * resources.displayMetrics.density).toInt()

    fun showPreview(label: String, face: Typeface) {
        val preview = TextPaint(paint).apply {
            typeface = face
            textSize = defaultSize
        }
        val maxHeight = chipMinHeight.toInt() - 2 * verticalInset
        preview.getTextBounds(label, 0, label.length, ink)
        // Recheck the raster-rounded bounds after scaling, including accented letters.
        while (ink.height() > maxHeight && preview.textSize > 1f) {
            preview.textSize *= (maxHeight - 1f) / ink.height()
            preview.getTextBounds(label, 0, label.length, ink)
        }
        text = label
        setTextSize(TypedValue.COMPLEX_UNIT_PX, preview.textSize)
        // Material Chip can reset its text paint when the size changes.
        typeface = face
        val labelWidth = maxOf(preview.measureText(label), ink.width().toFloat())
        val paddedWidth = ceil(labelWidth + chipStartPadding + chipEndPadding).toInt()
        layoutParams = layoutParams.apply { width = maxOf(height, paddedWidth) }
    }

    override fun onDraw(canvas: Canvas) {
        val line = layout
        if (ink.isEmpty || line == null) {
            super.onDraw(canvas)
            return
        }
        // Translate only the label. The background, hit target and search icon stay put.
        val dx = width / 2f - (totalPaddingLeft + line.getLineLeft(0) + ink.exactCenterX() - scrollX)
        val dy = height / 2f - (baseline + ink.exactCenterY() - scrollY)
        val save = canvas.save()
        canvas.translate(dx.roundToInt().toFloat(), dy.roundToInt().toFloat())
        super.onDraw(canvas)
        canvas.restoreToCount(save)
    }
}
