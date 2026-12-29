package com.punctum.gallery.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class StreamingJpegTest {
    // The Android compile classpath excludes java.desktop. Decode independently with
    // the host JDK during JVM tests, and with BitmapFactory in OriginalPrintTest.
    private class Decoded(data: ByteArray) {
        private val source = Class.forName("javax.imageio.ImageIO")
            .getMethod("read", InputStream::class.java).invoke(null, ByteArrayInputStream(data))
        private val type = source.javaClass
        val width = type.getMethod("getWidth").invoke(source) as Int
        val height = type.getMethod("getHeight").invoke(source) as Int
        private val int = Int::class.javaPrimitiveType
        private val pixels = type.getMethod("getRGB", int, int, int, int, IntArray::class.java, int, int)
            .invoke(source, 0, 0, width, height, null, 0, width) as IntArray
        fun getRGB(x: Int, y: Int) = pixels[y * width + x]
    }

    private fun encode(width: Int, height: Int, color: (Int, Int) -> Int): ByteArray {
        val bytes = ByteArrayOutputStream()
        var next = 0
        writeStreamingJpeg(bytes, width, height) { y, row ->
            assertEquals(next++, y)
            for (x in row.indices) row[x] = color(x, y)
        }
        assertEquals(height, next)
        return bytes.toByteArray()
    }

    @Test fun baselineJpegUsesUnitQuantizationAndFullChromaSampling() {
        val data = encode(17, 19) { x, y -> if ((x + y) % 2 == 0) 0xff0000 else 0x0000ff }
        val bytes = data.map { it.toInt() and 255 }
        assertEquals(listOf(255, 216), bytes.take(2))
        assertEquals(listOf(255, 217), bytes.takeLast(2))
        var i = 2
        var quantizers = 0
        var frames = 0
        while (bytes[i + 1] != 0xda) {
            assertEquals(255, bytes[i])
            val length = bytes[i + 2] * 256 + bytes[i + 3]
            when (bytes[i + 1]) {
                0xdb -> {
                    quantizers++
                    assertEquals(67, length)
                    assertEquals(0, bytes[i + 4])
                    assertTrue(bytes.subList(i + 5, i + 69).all { it == 1 })
                }
                0xc0 -> {
                    frames++
                    assertEquals(3, bytes[i + 9])
                    for (j in 0..2) {
                        assertEquals(0x11, bytes[i + 11 + 3 * j])
                        assertEquals(0, bytes[i + 12 + 3 * j])
                    }
                }
            }
            i += 2 + length
        }
        assertEquals(1, frames)
        assertEquals(1, quantizers)
        val decoded = Decoded(data)
        assertTrue((decoded.getRGB(0, 0) ushr 16 and 255) >= 252)
        assertTrue((decoded.getRGB(1, 0) and 255) >= 252)
    }

    @Test fun oddSizesAndMultipleBuffersDecodeWithoutSkippingRowsOrDroppingDetails() {
        fun color(x: Int, y: Int) = (x * 73856093 xor y * 19349663) or (255 shl 24)
        val bytes = encode(1079, 534, ::color)
        assertTrue(bytes.size > 65536)
        val image = Decoded(bytes)
        assertEquals(1079, image.width)
        assertEquals(534, image.height)
        var maxError = 0
        var error = 0L
        for (y in 0 until image.height) for (x in 0 until image.width) {
            val expected = color(x, y)
            val pixel = image.getRGB(x, y)
            for (shift in 0..16 step 8) {
                val delta = abs((expected ushr shift and 255) - (pixel ushr shift and 255))
                error += delta
                maxError = maxOf(maxError, delta)
            }
        }
        assertTrue("channel error $maxError", maxError <= 5)
        val mae = error.toDouble() / (image.width * image.height * 3)
        assertTrue("mean channel error $mae", mae < 0.65)
    }

    @Test fun singlePixelsLimitDimensionsAndAlternatingDcExtremesDecode() {
        for ((width, height) in listOf(1 to 1, 65500 to 1, 1 to 65500, 31 to 35)) {
            fun color(x: Int, y: Int) = if ((x / 8 + y / 8) % 2 == 0) -0x1000000 else -1
            val image = Decoded(encode(width, height, ::color))
            assertEquals(width, image.width)
            assertEquals(height, image.height)
            for (y in 0 until height) for (x in 0 until width) {
                assertEquals(color(x, y), image.getRGB(x, y))
            }
        }
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsUnsupportedDimensionsBeforeReading() {
        writeStreamingJpeg(ByteArrayOutputStream(), 65501, 1) { _, _ -> fail() }
    }

    @Test(expected = IOException::class) fun failedReadDoesNotProduceAFalseSuccess() {
        writeStreamingJpeg(ByteArrayOutputStream(), 5, 5) { y, _ -> if (y == 2) throw IOException() }
    }
}
