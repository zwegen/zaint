package de.zwegen.zpaint.tools.implementation

import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PointF
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Shared drawing geometry for all speech-bubble bodies and tails.
 *
 * Keeping the body shape, tail attachment and tail size here prevents the
 * preview and committed bitmap from drifting apart as the tool evolves.
 */
internal object SpeechBubbleGeometry {
    private const val TAIL_BASE_HALF_WIDTH = 24f
    private const val TAIL_WIDTH_GROWTH = 0.17f

    fun defaultTailFor(type: SpeechBubbleType, width: Float, height: Float): PointF {
        // Measured from the cloud edge, keep two thirds of the original exposed tail.
        val scale = if (type == SpeechBubbleType.CLOUD) 0.797f else 1f
        return PointF(width * 0.28f * scale, height * 0.84f * scale)
    }

    fun bodyPath(type: SpeechBubbleType, width: Float, height: Float): Path = when (type) {
        SpeechBubbleType.OVAL, SpeechBubbleType.THOUGHT -> Path().apply {
            addOval(RectF(-width / 2f, -height / 2f, width / 2f, height / 2f), Path.Direction.CW)
        }
        SpeechBubbleType.ROUNDED_RECTANGLE -> Path().apply {
            val rect = RectF(-width / 2f, -height / 2f, width / 2f, height / 2f)
            val corner = min(width, height) * 0.18f
            addRoundRect(rect, corner, corner, Path.Direction.CW)
        }
        SpeechBubbleType.CLOUD -> cloudBodyPath(width, height)
    }

    fun bubblePath(type: SpeechBubbleType, width: Float, height: Float, tip: PointF): Path {
        val body = bodyPath(type, width, height)
        if (width <= 0f || height <= 0f || (tip.x == 0f && tip.y == 0f)) return body

        val contour = PathMeasure(body, true)
        val perimeter = contour.length
        if (perimeter == 0f) return body
        val point = FloatArray(2)
        val middle = distanceInTipDirection(contour, tip, point)
        contour.getPosTan(middle, point, null)
        val exposedLength = hypot(tip.x, tip.y) - hypot(point[0], point[1])
        if (exposedLength <= 0f) return body

        val startTip = defaultTailFor(type, width, height)
        val startMiddle = distanceInTipDirection(contour, startTip, point)
        contour.getPosTan(startMiddle, point, null)
        val startLength = hypot(startTip.x, startTip.y) - hypot(point[0], point[1])

        // Measure along the actual outline, including the rounded corners and cloud lobes.
        val halfBase = tailBaseHalfWidth(min(width, height), exposedLength - startLength)
        val tail = Path().apply {
            moveTo(0f, 0f)
            contour.getPosTan((middle - halfBase + perimeter) % perimeter, point, null)
            lineTo(point[0], point[1])
            lineTo(tip.x, tip.y)
            contour.getPosTan((middle + halfBase) % perimeter, point, null)
            lineTo(point[0], point[1])
            close()
        }
        // Overlap all the way to the center: no separate base edge is ever stroked.
        body.op(tail, Path.Op.UNION)
        return body
    }

    internal fun tailBaseHalfWidth(shortSide: Float, extraLength: Float): Float {
        val initial = min(TAIL_BASE_HALF_WIDTH, shortSide / 4f)
        // Each side grows by half the total width gain, measured along the outline.
        return min(shortSide / 3f, initial + extraLength.coerceAtLeast(0f) * TAIL_WIDTH_GROWTH / 2f)
    }

    private fun distanceInTipDirection(contour: PathMeasure, tip: PointF, point: FloatArray): Float {
        // All three bodies wind clockwise around their center, crossing each ray once.
        contour.getPosTan(0f, point, null)
        val startAngle = atan2(point[1].toDouble(), point[0].toDouble())
        fun angleFromStart(x: Float, y: Float): Double {
            val angle = atan2(y.toDouble(), x.toDouble()) - startAngle
            return if (angle < 0.0) angle + 2 * PI else angle
        }
        val target = angleFromStart(tip.x, tip.y)
        var lower = 0f
        var upper = contour.length
        repeat(22) {
            val middle = (lower + upper) / 2f
            contour.getPosTan(middle, point, null)
            if (angleFromStart(point[0], point[1]) < target) lower = middle else upper = middle
        }
        return (lower + upper) / 2f
    }

    fun thoughtAttachmentPoint(width: Float, height: Float, tail: PointF): PointF {
        val angle = atan2(tail.y, tail.x)
        val cosine = cos(angle)
        val sine = sin(angle)
        val radiusX = width / 2f
        val radiusY = height / 2f
        val scale = 1f / sqrt((cosine * cosine) / (radiusX * radiusX) + (sine * sine) / (radiusY * radiusY))
        return PointF(cosine * scale, sine * scale)
    }

    private fun cloudBodyPath(width: Float, height: Float): Path {
        val halfWidth = width / 2f
        val halfHeight = height / 2f
        return Path().apply {
            moveTo(-halfWidth * 0.621f, halfHeight * 0.435f)
            cubicTo(-halfWidth * 0.905f, halfHeight * 0.479f, -halfWidth * 0.918f, halfHeight * 0.058f, -halfWidth * 0.689f, -halfHeight * 0.073f)
            cubicTo(-halfWidth * 0.891f, -halfHeight * 0.363f, -halfWidth * 0.608f, -halfHeight * 0.740f, -halfWidth * 0.324f, -halfHeight * 0.609f)
            cubicTo(-halfWidth * 0.122f, -halfHeight * 0.928f, halfWidth * 0.270f, -halfHeight * 0.885f, halfWidth * 0.351f, -halfHeight * 0.580f)
            cubicTo(halfWidth * 0.662f, -halfHeight * 0.725f, halfWidth * 0.918f, -halfHeight * 0.348f, halfWidth * 0.716f, -halfHeight * 0.058f)
            cubicTo(halfWidth * 0.945f, halfHeight * 0.116f, halfWidth * 0.743f, halfHeight * 0.522f, halfWidth * 0.432f, halfHeight * 0.450f)
            cubicTo(halfWidth * 0.203f, halfHeight * 0.812f, -halfWidth * 0.203f, halfHeight * 0.783f, -halfWidth * 0.338f, halfHeight * 0.493f)
            cubicTo(-halfWidth * 0.446f, halfHeight * 0.624f, -halfWidth * 0.675f, halfHeight * 0.595f, -halfWidth * 0.621f, halfHeight * 0.435f)
            close()
        }
    }
}
