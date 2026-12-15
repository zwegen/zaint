package de.zwegen.zpaint.motif

import kotlin.math.abs
import kotlin.math.roundToInt

/** Shared for the running app only. Never share image data, masks or the selection target. */
internal object MotifSettings {
    var current = MotifAdjustments()
}

internal data class MotifAdjustments(
    val sensitivity: Int = 0,
    val hardness: Int = 0,
    val border: Int = 0,
    val smoothing: Int = 0,
    val holes: Int = 0,
) {
    fun applyTo(matte: ByteArray, size: Int = MagicTouchInput.EDGE): ByteArray? {
        require(size > 0 && size.toLong() * size == matte.size.toLong())
        val result = matte.copyOf()
        if (sensitivity != 0) {
            // Shift the odds of membership without promoting background or eroding opaque pixels.
            val factor = 1.0 + abs(sensitivity.coerceIn(-100, 100)) * 0.03
            val gain = if (sensitivity > 0) factor else 1.0 / factor
            result.remap { a -> 255 * gain * a / (255 - a + gain * a) }
        }

        val scratch = if (border != 0 || smoothing > 0 || hardness < 0) ByteArray(result.size) else null
        if (scratch != null && border != 0) {
            val radius = abs(border.coerceIn(-10, 10))
            val queue = IntArray(size)
            extrema(result, scratch, size, 1, radius, queue)
            extrema(scratch, result, size, size, radius, queue)
        }
        if (scratch != null && smoothing > 0) {
            // Average out small contour deviations, then restore a narrow edge transition.
            val radius = smoothing.coerceAtMost(10)
            blur(result, scratch, size, radius * 10)
            result.remap { a -> 127.5 + (a - 127.5) * (radius + 1) }
        }
        if (holes > 0) fillHoles(result, size, holes.coerceAtMost(10))
        if (hardness > 0) {
            val width = (100 - hardness).coerceAtLeast(1)
            result.remap { a ->
                if (hardness >= 100) {
                    if (a >= 128) 255.0 else 0.0
                } else 127.5 + (a - 127.5) * 100 / width
            }
        } else if (scratch != null && hardness < 0) {
            blur(result, scratch, size, -hardness.coerceAtLeast(-100))
        }
        // Match MotifObjects: faint residual confidence alone is not safe to invert.
        return result.takeIf { it.any { alpha -> alpha.isForeground() } }
    }

    private fun Byte.isForeground() = (toInt() and 255) >= 128

    private inline fun ByteArray.remap(transform: (Int) -> Double) {
        val table = ByteArray(256) { transform(it).roundToInt().coerceIn(0, 255).toByte() }
        for (i in indices) this[i] = table[this[i].toInt() and 255]
    }

    // Sliding maximum/minimum of grayscale alpha. Each index enters and leaves the deque once.
    private fun extrema(src: ByteArray, dst: ByteArray, size: Int, step: Int, radius: Int, queue: IntArray) {
        for (line in 0 until size) {
            val start = if (step == 1) line * size else line
            var head = 0
            var tail = 0
            var next = 0
            for (p in 0 until size) {
                val i = start + p * step
                if (head < tail && queue[head] < i - radius * step) head++
                while (next < size && next <= p + radius) {
                    val j = start + next++ * step
                    val value = src[j].toInt() and 255
                    while (head < tail) {
                        val last = src[queue[tail - 1]].toInt() and 255
                        if (if (border > 0) last > value else last < value) break
                        tail--
                    }
                    queue[tail++] = j
                }
                dst[i] = src[queue[head]]
            }
        }
    }

    // Separable running sum, with fractional weight on the outer pair for fine feathering.
    private fun blur(data: ByteArray, scratch: ByteArray, size: Int, tenths: Int) {
        val radius = tenths / 10
        val fraction = tenths % 10
        val weight = 10 + 2 * tenths
        fun pass(src: ByteArray, dst: ByteArray) {
            for (row in 0 until size) {
                val start = row * size
                fun sample(x: Int) = src[start + x.coerceIn(0, size - 1)].toInt() and 255
                var sum = 0
                for (x in -radius..radius) sum += sample(x)
                for (x in 0 until size) {
                    val right = sample(x + radius + 1)
                    val total = 10 * sum + fraction * (sample(x - radius - 1) + right)
                    dst[x * size + row] = ((total + weight / 2) / weight).toByte()
                    sum += right - sample(x - radius)
                }
            }
        }
        // Transpose on write so both passes scan contiguous input rows.
        pass(data, scratch)
        pass(scratch, data)
    }

    private fun fillHoles(data: ByteArray, size: Int, strength: Int) {
        val maxArea = 16 * strength * strength
        val seen = BooleanArray(data.size)
        val queue = IntArray(data.size)
        for (seed in data.indices) {
            if (seen[seed] || data[seed].isForeground()) continue
            seen[seed] = true
            queue[0] = seed
            var count = 1
            var head = 0
            var enclosed = true
            while (head < count) {
                val i = queue[head++]
                val x = i % size
                val y = i / size
                if (x == 0 || y == 0 || x == size - 1 || y == size - 1) enclosed = false
                // A diagonal channel to the exterior also keeps a cavity open.
                for (ny in maxOf(0, y - 1)..minOf(size - 1, y + 1)) {
                    for (nx in maxOf(0, x - 1)..minOf(size - 1, x + 1)) {
                        val j = ny * size + nx
                        if (!seen[j] && !data[j].isForeground()) {
                            seen[j] = true
                            queue[count++] = j
                        }
                    }
                }
            }
            if (enclosed && count <= maxArea) {
                for (j in 0 until count) data[queue[j]] = -1
            }
        }
    }
}
