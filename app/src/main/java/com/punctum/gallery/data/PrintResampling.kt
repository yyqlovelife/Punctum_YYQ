package com.punctum.gallery.data

import kotlin.math.roundToInt

/** Pixel coverage when reducing, pixel-centre interpolation when enlarging. */
private class SampleAxis(private val source: Int, private val target: Int) {
    val weight = if (source >= target) source.toLong() else 2L * target

    inline fun visit(index: Int, add: (Int, Long) -> Unit) {
        if (source >= target) {
            // In units of 1/target, this pixel covers exactly 'source' units of the input.
            var left = index.toLong() * source
            val end = left + source
            var sample = (left / target).toInt()
            while (left < end) {
                val right = minOf(end, (sample + 1L) * target)
                add(sample++, right - left)
                left = right
            }
        } else {
            val center = ((2L * index + 1) * source - target).coerceIn(0L, (source - 1L) * weight)
            val left = (center / weight).toInt()
            val fraction = center % weight
            add(left, weight - fraction)
            if (fraction > 0) add(left + 1, fraction)
        }
    }
}

/**
 * Read opaque sRGB rows in order, retaining at most two horizontally filtered rows.
 * A source row shared by two output bands must not be decoded twice or clipped at a seam.
 */
internal fun resampledPhotoRows(
    sourceWidth: Int,
    sourceHeight: Int,
    width: Int,
    height: Int,
    read: (Int, IntArray) -> Unit,
): (Int, IntArray) -> Unit {
    if (sourceWidth == width && sourceHeight == height) return read
    val horizontal = SampleAxis(sourceWidth, width)
    val vertical = SampleAxis(sourceHeight, height)
    val total = horizontal.weight.toDouble() * vertical.weight
    val source = IntArray(sourceWidth)
    val cached = Array(2) { LongArray(width * 3) }
    val indices = intArrayOf(-1, -1)
    val sums = DoubleArray(width * 3)

    fun row(y: Int): LongArray {
        val slot = y % 2
        val values = cached[slot]
        if (indices[slot] == y) return values
        read(y, source)
        var i = 0
        for (x in 0 until width) {
            var r = 0L
            var g = 0L
            var b = 0L
            horizontal.visit(x) { sx, weight ->
                val pixel = source[sx]
                r += (pixel ushr 16 and 255) * weight
                g += (pixel ushr 8 and 255) * weight
                b += (pixel and 255) * weight
            }
            values[i++] = r
            values[i++] = g
            values[i++] = b
        }
        indices[slot] = y
        return values
    }

    return { y, pixels ->
        sums.fill(0.0)
        vertical.visit(y) { sy, weight ->
            val values = row(sy)
            for (i in sums.indices) sums[i] += values[i].toDouble() * weight
        }
        var i = 0
        for (x in 0 until width) {
            val r = (sums[i++] / total).roundToInt()
            val g = (sums[i++] / total).roundToInt()
            val b = (sums[i++] / total).roundToInt()
            pixels[x] = (255 shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
}
